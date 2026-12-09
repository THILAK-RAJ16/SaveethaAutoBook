package in.saveetha.autobook;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Saves the portal username/password encrypted with a key that never leaves the Android Keystore. */
public class CredStore {
    private static final String ALIAS = "autobook_cred", PREF = "autobook_cred", KEY = "blob";

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        if (!ks.containsAlias(ALIAS)) {
            KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
            kg.generateKey();
        }
        return (SecretKey) ks.getKey(ALIAS, null);
    }

    public static boolean save(Context c, String user, String pass) {
        try {
            Cipher ci = Cipher.getInstance("AES/GCM/NoPadding"); ci.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = ci.getIV();
            byte[] ct = ci.doFinal(new JSONObject().put("u", user).put("p", pass).toString().getBytes(StandardCharsets.UTF_8));
            byte[] all = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, all, 0, iv.length); System.arraycopy(ct, 0, all, iv.length, ct.length);
            c.getSharedPreferences(PREF, 0).edit().putString(KEY, Base64.encodeToString(all, Base64.NO_WRAP)).apply();
            return true;
        } catch (Exception e) { return false; }
    }

    /** @return {username, password} or null if nothing saved */
    public static String[] load(Context c) {
        try {
            String s = c.getSharedPreferences(PREF, 0).getString(KEY, null);
            if (s == null) return null;
            byte[] all = Base64.decode(s, Base64.NO_WRAP);
            Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 0, 12));
            JSONObject o = new JSONObject(new String(ci.doFinal(all, 12, all.length - 12), StandardCharsets.UTF_8));
            return new String[]{o.getString("u"), o.getString("p")};
        } catch (Exception e) { return null; }
    }

    public static boolean has(Context c) { return load(c) != null; }
    public static void clear(Context c) { c.getSharedPreferences(PREF, 0).edit().clear().apply(); }

    /** JS snippet that defines the login config, or null if no login is saved. */
    public static String loginJs(Context c) {
        String[] cr = load(c);
        if (cr == null) return null;
        try { return "window.__ABL=" + new JSONObject().put("u", cr[0]).put("p", cr[1]) + ";" + AssetUtil.read(c, "login.js"); }
        catch (Exception e) { return null; }
    }

    /** Only ever send credentials to the Saveetha domain. */
    public static boolean isSaveetha(String url) {
        try { String h = android.net.Uri.parse(url).getHost(); return h != null && (h.equals("saveetha.in") || h.endsWith(".saveetha.in")); }
        catch (Exception e) { return false; }
    }
}
