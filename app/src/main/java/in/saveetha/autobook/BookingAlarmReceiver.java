package in.saveetha.autobook;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class BookingAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String id = i.getStringExtra("id"), title = i.getStringExtra("title"), hall = i.getStringExtra("hall");

        if (i.getBooleanExtra("auto", true)) {
            // Fully automatic: hand over to a foreground service that runs the booking in a background WebView.
            Intent s = new Intent(c, AutoBookService.class)
                .putExtra("id", id).putExtra("title", title).putExtra("hall", hall)
                .putExtra("purpose", i.getStringExtra("purpose")).putExtra("slot", i.getStringExtra("slot"))
                .putExtra("openAtMs", i.getLongExtra("openAtMs", System.currentTimeMillis()));
            ContextCompat.startForegroundService(c, s);
            return;
        }

        // Reminder-only mode (old behaviour)
        String channel = "booking_times";
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(channel, "Booking reminders", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, PortalActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder n = new NotificationCompat.Builder(c, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Booking window opening")
            .setContentText((title == null ? "Event" : title) + " · Hall " + (hall == null ? "" : hall))
            .setContentIntent(pi).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH);
        nm.notify(id == null ? 0 : id.hashCode(), n.build());
    }
}
