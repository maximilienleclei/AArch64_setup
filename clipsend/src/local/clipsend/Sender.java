package local.clipsend;

import android.content.Context;
import android.util.Log;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Posts the text to the desktop's receiver (x86-64_setup,
 * config/kdeconnect/clipboard_receive.py). It travels inside the tailnet, so
 * WireGuard encrypts it; the HMAC proves it comes from this app and not from
 * another app of the profile, which can reach the same port.
 */
final class Sender {
    private Sender() {
    }

    /** The copied text. */
    static void send(Context context, String text) {
        new Thread(() -> post(context, "/clipboard", text)).start();
    }

    /** Owner: "profile N copied", for that profile's Clip Send, which waits on the desktop. */
    static void copied(Context context, int user) {
        post(context, "/copied", Integer.toString(user));
    }

    private static void post(Context context, String path, String text) {
        Config config = Config.load(context);
        if (config.key == null || config.hosts.length == 0) {
            Log.w(ClipService.TAG, "not configured");
            return;
        }
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        String stamp = Long.toString(System.currentTimeMillis());
        String mac = hmac(config.key, stamp, body);
        for (String host : config.hosts) {
            if (post(host, config.port, path, body, stamp, mac)) {
                return;
            }
        }
    }

    private static boolean post(String host, int port, String path, byte[] body, String stamp, String mac) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL("http", host, port, path).openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(5000);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(body.length);
            connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
            connection.setRequestProperty("X-Clip-Time", stamp);
            connection.setRequestProperty("X-Clip-Mac", mac);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int code = connection.getResponseCode();
            if (code / 100 == 2) {
                return true;
            }
            Log.w(ClipService.TAG, host + " answered " + code);
        } catch (Exception e) {
            Log.w(ClipService.TAG, host + ": " + e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return false;
    }

    static String hmac(byte[] key, String stamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(stamp.getBytes(StandardCharsets.US_ASCII));
            mac.update((byte) '\n');
            byte[] digest = mac.doFinal(body);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
