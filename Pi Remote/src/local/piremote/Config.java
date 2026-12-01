package local.piremote;

import android.content.Context;
import android.content.SharedPreferences;

/** Where the hub is and how to prove who we are, set by {@link ConfigReceiver}. */
final class Config {
    static final String PREFS = "config";

    final String[] hosts;
    final int port;
    /** SHA-256 of the hub's certificate, hex. */
    final String pin;
    /** This device's key and certificate: base64 PKCS#8 and X.509, "key:cert". */
    final String client;

    private Config(String[] hosts, int port, String pin, String client) {
        this.hosts = hosts;
        this.port = port;
        this.pin = pin;
        this.client = client;
    }

    static Config load(Context context) {
        SharedPreferences prefs = prefs(context);
        String hosts = prefs.getString("hosts", "");
        return new Config(
                hosts.isEmpty() ? new String[0] : hosts.split(","),
                prefs.getInt("port", 1766),
                prefs.getString("pin", null),
                prefs.getString("client", null));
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
