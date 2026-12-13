package local.adbtunnel;

import android.content.Context;
import android.content.SharedPreferences;

/** Where the desktop's relay is and how to prove who we are, set by {@link ConfigReceiver}. */
final class Config {
    static final String PREFS = "config";
    static final int PORT = 1767;

    final String[] hosts;
    final int port;
    /** SHA-256 of the relay's certificate (Clipboard Sync's hub's), hex. */
    final String pin;
    /** This device's key and certificate: base64 PKCS#8 and X.509, "key:cert". */
    final String client;
    final boolean debug;

    private Config(String[] hosts, int port, String pin, String client, boolean debug) {
        this.hosts = hosts;
        this.port = port;
        this.pin = pin;
        this.client = client;
        this.debug = debug;
    }

    static Config load(Context context) {
        SharedPreferences prefs = prefs(context);
        String hosts = prefs.getString("hosts", "");
        return new Config(
                hosts.isEmpty() ? new String[0] : hosts.split(","),
                prefs.getInt("port", PORT),
                prefs.getString("pin", null),
                prefs.getString("client", null),
                prefs.getBoolean("debug", false));
    }

    boolean complete() {
        return hosts.length > 0 && pin != null && client != null;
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
