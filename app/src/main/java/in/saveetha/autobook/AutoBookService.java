package in.saveetha.autobook;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

/**
 * Runs the actual booking. Started by the alarm ~1 min before the window opens.
 * Loads the booking page in a hidden WebView (cookies shared with PortalActivity), logs in again with the
 * saved credentials if the session expired, reloads the page when the window opens, and lets
 * assets/autobook.js click Book Now / Join Waitlist.
 */
public class AutoBookService extends Service {
    static final String URL = "https://learner.saveetha.in/academicevents/event-booking/";
    static final String CH_RUN = "autobook_run", CH_RES = "booking_times";
    static final long GIVE_UP_AFTER_MS = 3 * 60_000, RELOAD_EVERY_MS = 2500, BUSY_TIMEOUT_MS = 20_000;

    final Handler h = new Handler(Looper.getMainLooper());
    final Map<String, Job> jobs = new HashMap<>();
    PowerManager.WakeLock wl;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        createChannels();
        Notification n = new NotificationCompat.Builder(this, CH_RUN)
            .setSmallIcon(android.R.drawable.ic_popup_sync).setContentTitle("AutoBook running")
            .setContentText("Waiting for the booking window to open…").setOngoing(true).build();
        ServiceCompat.startForeground(this, 1, n, Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0);
        if (i == null) { stopSelf(); return START_NOT_STICKY; }

        if (wl == null) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "autobook:run");
            wl.acquire(10 * 60_000L);
        }
        String id = i.getStringExtra("id");
        if (id == null || jobs.containsKey(id)) return START_NOT_STICKY;
        Job j = new Job(id, i.getStringExtra("title"), i.getStringExtra("hall"), i.getStringExtra("slot"),
            i.getStringExtra("purpose"), i.getLongExtra("openAtMs", System.currentTimeMillis()));
        jobs.put(id, j);
        j.start();
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        for (Job j : new HashMap<>(jobs).values()) j.destroy();
        jobs.clear();
        if (wl != null && wl.isHeld()) wl.release();
        super.onDestroy();
    }

    void createChannels() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH_RUN, "AutoBook running", NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(CH_RES, "Booking results", NotificationManager.IMPORTANCE_HIGH));
    }

    void finish(Job j, String title, String text) {
        if (j.finished) return;
        j.finished = true;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, PortalActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(j.id.hashCode(), new NotificationCompat.Builder(this, CH_RES)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build());
        j.destroy();
        jobs.remove(j.id);
        if (jobs.isEmpty()) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
    }

    class Bridge {
        final Job job; Bridge(Job j) { job = j; }
        @JavascriptInterface public void report(String status, String msg) { h.post(() -> job.onReport(status, msg)); }
    }

    class Job {
        final String id, title, hall, slot, purpose; final long openAtMs, deadline;
        WebView web; boolean finished, busy, afterLogin; long busySince; int loginAttempts; String lastReject = "";
        final Runnable reloader = new Runnable() { @Override public void run() { tick(); } };

        Job(String id, String title, String hall, String slot, String purpose, long openAtMs) {
            this.id = id; this.title = title == null ? "" : title; this.hall = hall == null ? "" : hall;
            this.slot = slot == null ? "" : slot; this.purpose = purpose == null ? "." : purpose; this.openAtMs = openAtMs;
            this.deadline = Math.max(openAtMs, System.currentTimeMillis()) + GIVE_UP_AFTER_MS;
        }

        void start() {
            web = new WebView(getApplicationContext());
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
            web.addJavascriptInterface(new Bridge(this), "AB");
            web.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView v, String url) {
                    if (finished || url == null || !CredStore.isSaveetha(url)) return;   // never run on other sites
                    if (afterLogin && !url.startsWith(URL)) { afterLogin = false; v.loadUrl(URL); return; }   // login lands on home page -> go back to bookings
                    if (url.startsWith(URL)) afterLogin = false;
                    inject();
                }
            });
            web.loadUrl(URL);
            long now = System.currentTimeMillis();
            h.postDelayed(reloader, now < openAtMs ? Math.max(50, openAtMs - now) : RELOAD_EVERY_MS + 500);
        }

        void inject() {
            try {
                JSONObject cfg = new JSONObject().put("title", title).put("hall", hall).put("slot", slot).put("purpose", purpose);
                web.evaluateJavascript("window.__AB=" + cfg + ";" + AssetUtil.read(AutoBookService.this, "autobook.js"), null);
            } catch (Exception ignored) {}
        }

        void tick() {
            if (finished) return;
            long now = System.currentTimeMillis();
            if (now > deadline) {
                finish(this, "Booking not completed", title + " (" + hall + "): no open Book / Waitlist button found within 3 minutes."
                    + (lastReject.isEmpty() ? "" : " Last portal message: " + lastReject));
                return;
            }
            if (busy && now - busySince > BUSY_TIMEOUT_MS) busy = false;
            if (now < openAtMs) { h.postDelayed(reloader, Math.max(50, openAtMs - now)); return; }
            if (!busy) {                              // fresh page at open time, then every few seconds until the button is enabled
                String cur = web.getUrl();
                if (cur != null && cur.startsWith(URL)) web.reload(); else web.loadUrl(URL);
            }
            h.postDelayed(reloader, RELOAD_EVERY_MS);
        }

        void tryLogin() {
            String js = CredStore.loginJs(AutoBookService.this);
            if (js == null) { finish(this, "Login needed", "Your Saveetha session expired. Open the app and log in, or save your login in the app so it can sign in by itself."); return; }
            if (loginAttempts >= 2) { finish(this, "Auto-login failed", "The saved login didn't work (wrong password, captcha or OTP?). Log in manually in the app, then reschedule " + title + "."); return; }
            loginAttempts++; busy = true; busySince = System.currentTimeMillis();
            web.evaluateJavascript(js, null);
        }

        void onReport(String status, String msg) {
            if (finished) return;
            switch (status) {
                case "clicked": busy = true; busySince = System.currentTimeMillis(); break;
                case "login": tryLogin(); break;
                case "loginSubmitted": afterLogin = true; busy = true; busySince = System.currentTimeMillis(); break;
                case "captcha": finish(this, "Login needs a captcha", "The login page asks for a captcha, so it can't sign in by itself. Log in manually in the app and reschedule " + title + "."); break;
                case "rejected": lastReject = msg; busy = false; break;       // portal said no (e.g. not open yet) - keep retrying until the deadline
                case "done": finish(this, "Booked ✔", title + " (" + hall + "): " + msg); break;
                case "unverified": finish(this, "Clicked – please verify", title + ": pressed \"" + msg + "\" but saw no confirmation. Open the portal to check."); break;
                case "error": finish(this, "AutoBook error", title + ": " + msg); break;
            }
        }

        void destroy() {
            h.removeCallbacks(reloader);
            if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        }
    }
}
