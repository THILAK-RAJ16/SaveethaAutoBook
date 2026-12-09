package in.saveetha.autobook;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

public class BookingStore {
    private static final String PREF="autobook", KEY="queue";
    public static List<Booking> all(Context c) {
        List<Booking> out=new ArrayList<>();
        try { JSONArray a=c.getSharedPreferences(PREF,0).getString(KEY,"[]").equals("")?new JSONArray():new JSONArray(c.getSharedPreferences(PREF,0).getString(KEY,"[]"));
            for(int i=0;i<a.length();i++) out.add(Booking.fromJson(a.getJSONObject(i)));
        } catch(Exception ignored) {} return out;
    }
    public static void save(Context c,List<Booking> items) {
        JSONArray a=new JSONArray(); try { for(Booking b:items) a.put(b.toJson()); } catch(JSONException ignored) {}
        c.getSharedPreferences(PREF,0).edit().putString(KEY,a.toString()).apply();
    }
}
