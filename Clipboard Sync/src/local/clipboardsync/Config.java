package local.clipboardsync;

import android.content.Context;
import android.content.SharedPreferences;

/** Where the hub is, the shared key and this device's name, set by {@link ConfigReceiver}. */
final class Config {
    static final String PREFS = "config";

    final String[] hosts;
    final int port;
    final byte[] key;
    /** phone-<profile ID> unless set (another device). */
    final String name;
    /** SHA-256 of the hub's certificate, hex. */
    final String pin;
    /** This device's key and certificate: base64 PKCS#8 and X.509, "key:cert". */
    final String client;

    private Config(String[] hosts, int port, byte[] key, String name, String pin, String client) {
        this.hosts = hosts;
        this.port = port;
        this.key = key;
        this.name = name;
        this.pin = pin;
        this.client = client;
    }

    static Config load(Context context) {
        SharedPreferences prefs = prefs(context);
        String hosts = prefs.getString("hosts", "");
        String key = prefs.getString("key", null);
        return new Config(
                hosts.isEmpty() ? new String[0] : hosts.split(","),
                prefs.getInt("port", 1765),
                key == null ? null : fromHex(key),
                prefs.getString("name", "phone-" + ClipService.userId()),
                prefs.getString("pin", null),
                prefs.getString("client", null));
    }

    /** Shown to the hub with every request. */
    String token() {
        return key == null ? null : Hub.hmac(key, "trigger", new byte[0]);
    }

    /** The newest clip this device has (received or sent). */
    static long lastId(Context context) {
        return prefs(context).getLong("lastId", 0);
    }

    static void setLastId(Context context, long id) {
        if (id > lastId(context)) {
            prefs(context).edit().putLong("lastId", id).apply();
        }
    }

    static boolean debug(Context context) {
        return prefs(context).getBoolean("debug", false);
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static byte[] fromHex(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }
}
