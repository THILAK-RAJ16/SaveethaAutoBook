package in.saveetha.autobook;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i) { if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) for(Booking b:BookingStore.all(c)) AlarmUtil.schedule(c,b); }
}
