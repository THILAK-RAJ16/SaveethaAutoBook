package in.saveetha.autobook;

import org.json.JSONException;
import org.json.JSONObject;

public class Booking {
    public String id, title, hall, openAt, purpose;
    public String slot = "";      // event date/time line, to tell apart cards with the same title + venue
    public boolean auto = true;   // true = submit the booking automatically, false = reminder only
    public Booking(String id, String title, String hall, String openAt, String purpose) {
        this.id=id; this.title=title; this.hall=hall; this.openAt=openAt; this.purpose=purpose;
    }
    public JSONObject toJson() throws JSONException {
        JSONObject o=new JSONObject(); o.put("id",id); o.put("title",title); o.put("hall",hall); o.put("openAt",openAt); o.put("purpose",purpose); o.put("auto",auto); o.put("slot",slot); return o;
    }
    public static Booking fromJson(JSONObject o) throws JSONException {
        Booking b=new Booking(o.getString("id"),o.getString("title"),o.getString("hall"),o.getString("openAt"),o.optString("purpose","."));
        b.auto=o.optBoolean("auto",true); b.slot=o.optString("slot",""); return b;
    }
}
