package local.clipsend;

import android.content.Context;
import android.content.SharedPreferences;

/** Where to send and with which key, set by {@link ConfigReceiver}. */
final class Config {
    static final String PREFS = "config";

    final String[] hosts;
    final int port;
    final byte[] key;

    private Config(String[] hosts, int port, byte[] key) {
        this.hosts = hosts;
        this.port = port;
        this.key = key;
    }

    static Config load(Context context) {
        SharedPreferences prefs = prefs(context);
        String hosts = prefs.getString("hosts", "");
        String key = prefs.getString("key", null);
        return new Config(
                hosts.isEmpty() ? new String[0] : hosts.split(","),
                prefs.getInt("port", 1765),
                key == null ? null : fromHex(key));
    }

    /** Proves to a profile's Clip Send that the copy notice comes from Owner's. */
    String triggerToken() {
        return key == null ? null : Sender.hmac(key, "trigger", new byte[0]);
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
