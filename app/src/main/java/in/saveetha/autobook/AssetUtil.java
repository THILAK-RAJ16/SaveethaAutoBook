package in.saveetha.autobook;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class AssetUtil {
    public static String read(Context c, String name) {
        try (InputStream is = c.getAssets().open(name)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int r;
            while ((r = is.read(buf)) > 0) bo.write(buf, 0, r);
            return bo.toString("UTF-8");
        } catch (Exception e) { return ""; }
    }
}
