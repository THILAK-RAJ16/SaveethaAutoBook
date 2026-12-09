package in.saveetha.autobook;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmUtil {
    /** Start this long BEFORE the window opens so the page is loaded and logged in when it opens. */
    public static final long LEAD_MS = 60_000;
    /** Ignore schedules that are already this far in the past (e.g. after a reboot). */
    public static final long STALE_MS = 3 * 60_000;

    public static long openMillis(Booking b) {
        return java.time.LocalDateTime.parse(b.openAt).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static void schedule(Context c, Booking b) {
        try {
            long open = openMillis(b), now = System.currentTimeMillis();
            if (open + STALE_MS < now) return;
            long when = Math.max(now + 1000, open - LEAD_MS);
            Intent i = new Intent(c, BookingAlarmReceiver.class)
                .putExtra("id", b.id).putExtra("title", b.title).putExtra("hall", b.hall)
                .putExtra("purpose", b.purpose).putExtra("slot", b.slot).putExtra("auto", b.auto).putExtra("openAtMs", open);
            PendingIntent pi = PendingIntent.getBroadcast(c, b.id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (Exception ignored) {}
    }

    /** Run a booking right now (used by the "Test now" button). */
    public static void runNow(Context c, Booking b) {
        Intent s = new Intent(c, AutoBookService.class)
            .putExtra("id", b.id).putExtra("title", b.title).putExtra("hall", b.hall)
            .putExtra("purpose", b.purpose).putExtra("slot", b.slot).putExtra("openAtMs", System.currentTimeMillis());
        androidx.core.content.ContextCompat.startForegroundService(c, s);
    }

    public static void cancel(Context c, Booking b) {
        Intent i = new Intent(c, BookingAlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, b.id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi);
    }
}
