package in.saveetha.autobook;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PortalActivity extends Activity {
    static final String START_URL = "https://learner.saveetha.in/academics/people_schedule/";
    WebView web;
    final Handler h = new Handler(Looper.getMainLooper());
    int loginTries = 0;
    String[] pending;                       // credentials typed by the user, saved only once the login turns out to work

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    class Bridge {
        @JavascriptInterface public void report(String status, String msg) {
            runOnUiThread(() -> {
                if ("loginSubmitted".equals(status)) loginTries++;
                if ("captcha".equals(status)) Toast.makeText(PortalActivity.this, "Login has a captcha - please finish logging in yourself.", Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void saveLogin(String u, String p) {
            runOnUiThread(() -> {
                if (web == null || !CredStore.isSaveetha(web.getUrl())) return;   // only ever from the Saveetha site
                pending = new String[]{u, p};
                h.postDelayed(PortalActivity.this::checkPending, 6000);            // fallback for logins that don't reload the page
            });
        }
    }

    /** If the page no longer shows a password box, the login worked -> keep the credentials. */
    void checkPending() {
        if (pending == null || web == null) return;
        web.evaluateJavascript("(function(){var p=document.querySelector('input[type=password]');if(!p)return false;var r=p.getBoundingClientRect();return r.width>0&&r.height>0;})()", v -> {
            if (pending == null) return;
            if ("false".equals(v)) {
                boolean ok = CredStore.save(this, pending[0], pending[1]);
                pending = null;
                if (ok) Toast.makeText(this, "Login saved - I'll sign in automatically next time.", Toast.LENGTH_SHORT).show();
                String cur = web.getUrl();
                if (cur != null && cur.contains("accounts.saveetha.in")) web.loadUrl(START_URL);   // still on the login site -> go to the schedule page
            } else if ("true".equals(v)) {
                pending = null;                                                    // still on the login form: wrong password, don't save
            }
        });
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        askPermissions();

        FrameLayout frame = new FrameLayout(this);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setSupportMultipleWindows(false);
        s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));   // look like normal Chrome so the portal's layout/menu behaves the same
        WebView.setWebContentsDebuggingEnabled(true);                        // lets you inspect the page from a PC (chrome://inspect)
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(), "AB");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                if (!CredStore.isSaveetha(url)) return;                          // never touch passwords on other sites
                v.evaluateJavascript(AssetUtil.read(PortalActivity.this, "capture.js"), null);   // notices a manual login
                if (pending != null) checkPending();
                if (loginTries < 2) {
                    String js = CredStore.loginJs(PortalActivity.this);
                    if (js != null) v.evaluateJavascript(js, null);              // signs in automatically if a login form is showing
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.loadUrl(START_URL);

        // Drag from the top of the screen down to the middle to reload (no wrapper view, so the portal's menus are untouched)
        web.setOnTouchListener(new View.OnTouchListener() {
            float startY; boolean armed;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: armed = web.getScrollY() == 0 && e.getY() < v.getHeight() * 0.25f; startY = e.getY(); break;
                    case MotionEvent.ACTION_MOVE:
                        if (armed && e.getY() - startY > v.getHeight() * 0.30f) { armed = false; Toast.makeText(PortalActivity.this, "Reloading…", Toast.LENGTH_SHORT).show(); web.reload(); }
                        break;
                    case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: armed = false; break;
                }
                return false;   // never swallow the touch - the page scrolls and taps normally
            }
        });
        frame.addView(web, new FrameLayout.LayoutParams(-1, -1));

        // Floating round buttons, bottom right
        TextView list = round("📋", 0xff5f6b7a, 46, 18);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(46), dp(46), Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, dp(24), dp(96)); frame.addView(list, lp);
        list.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));

        TextView fab = round("⏰", 0xff1677ed, 58, 24);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(58), dp(58), Gravity.BOTTOM | Gravity.END);
        p.setMargins(0, 0, dp(18), dp(28)); frame.addView(fab, p);
        fab.setOnClickListener(v -> openPicker());
        setContentView(frame);
    }

    TextView round(String icon, int color, int sizeDp, int textSize) {
        TextView t = new TextView(this);
        t.setText(icon); t.setTextSize(textSize); t.setGravity(Gravity.CENTER);
        GradientDrawable gd = new GradientDrawable(); gd.setShape(GradientDrawable.OVAL); gd.setColor(color);
        t.setBackground(gd); t.setElevation(dp(8));
        return t;
    }

    void askPermissions() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
        if (Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms())
                startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + getPackageName())));
        }
    }

    void openPicker() {
        String cur = web.getUrl();
        if (cur == null || !cur.contains("/event-booking")) {
            Toast.makeText(this, "Opening the Bookings page - tap ⏰ again once it has loaded.", Toast.LENGTH_LONG).show();
            web.loadUrl(AutoBookService.URL);
            return;
        }
        web.evaluateJavascript(AssetUtil.read(this, "scrape.js"), value -> {
            List<JSONObject> cards = new ArrayList<>();
            try {
                Object o = new JSONTokener(value).nextValue();
                JSONArray a = new JSONArray(o instanceof String ? (String) o : "[]");
                for (int i = 0; i < a.length(); i++) {
                    JSONObject c = a.getJSONObject(i);
                    String act = c.optString("action").toLowerCase();
                    if (!c.optString("opens").isEmpty() && !c.optString("title").isEmpty() && !act.startsWith("cancel") && !act.startsWith("leave")) cards.add(c);
                }
            } catch (Exception ignored) {}
            if (cards.isEmpty()) {
                Toast.makeText(this, "No bookable events found on this page. Wait for it to load (or adjust the dates / Apply) and try again.", Toast.LENGTH_LONG).show();
                return;
            }
            showPicker(cards);
        });
    }

    void showPicker(List<JSONObject> cards) {
        final Map<String, List<JSONObject>> byTitle = new LinkedHashMap<>();
        for (JSONObject c : cards) { String t = c.optString("title"); if (!byTitle.containsKey(t)) byTitle.put(t, new ArrayList<>()); byTitle.get(t).add(c); }
        final List<String> titles = new ArrayList<>(byTitle.keySet());
        final List<JSONObject> shown = new ArrayList<>();

        LinearLayout form = new LinearLayout(this); form.setOrientation(1); form.setPadding(dp(20), dp(8), dp(20), 0);
        TextView l1 = new TextView(this); l1.setText("Event name"); form.addView(l1);
        Spinner sp1 = new Spinner(this); sp1.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, titles)); form.addView(sp1);
        TextView l2 = new TextView(this); l2.setText("Hall / venue"); l2.setPadding(0, dp(12), 0, 0); form.addView(l2);
        Spinner sp2 = new Spinner(this); form.addView(sp2);
        TextView l3 = new TextView(this); l3.setText("Purpose (used for the waitlist)"); l3.setPadding(0, dp(12), 0, 0); form.addView(l3);
        EditText purpose = new EditText(this); purpose.setText("."); form.addView(purpose);

        sp1.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                shown.clear(); shown.addAll(byTitle.get(titles.get(pos)));
                List<String> labels = new ArrayList<>();
                long now = System.currentTimeMillis();
                for (JSONObject c : shown) {
                    String opensTxt;
                    try { opensTxt = AlarmUtil.openMillis(toBooking(c, ".")) <= now ? "open now" : "opens " + c.optString("opensText"); } catch (Exception e) { opensTxt = ""; }
                    labels.add(c.optString("venue") + "  ·  " + c.optString("when") + "  ·  " + opensTxt);
                }
                sp2.setAdapter(new ArrayAdapter<>(PortalActivity.this, android.R.layout.simple_spinner_dropdown_item, labels));
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        new AlertDialog.Builder(this).setTitle("Auto-book an event").setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Schedule", (d, w) -> {
                int pos = sp2.getSelectedItemPosition();
                if (pos < 0 || pos >= shown.size()) return;
                schedule(shown.get(pos), purpose.getText().toString().trim().isEmpty() ? "." : purpose.getText().toString().trim());
            }).show();
    }

    Booking toBooking(JSONObject c, String purpose) {
        Booking b = new Booking(UUID.randomUUID().toString(), c.optString("title"), c.optString("venue"), c.optString("opens"), purpose);
        b.slot = c.optString("when"); b.auto = true;
        return b;
    }

    void schedule(JSONObject c, String purpose) {
        try {
            Booking b = toBooking(c, purpose);
            LocalDateTime.parse(b.openAt);
            List<Booking> items = BookingStore.all(this);
            items.add(b); BookingStore.save(this, items);
            if (AlarmUtil.openMillis(b) <= System.currentTimeMillis()) {
                AlarmUtil.runNow(this, b);
                Toast.makeText(this, "Window is already open - booking now. You'll get a notification with the result.", Toast.LENGTH_LONG).show();
            } else {
                AlarmUtil.schedule(this, b);
                Toast.makeText(this, "Scheduled: " + b.title + " (" + b.hall + ") - will book automatically when it opens " + b.openAt.replace('T', ' '), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't read this event's booking time.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }   // persist login for the background service
    @Override public void onBackPressed() { if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
