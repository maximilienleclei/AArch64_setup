package local.clipsend;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The desktop's hub (x86-64_setup, config/clipsend/clipsend_hub.py), on the
 * tailnet, so WireGuard encrypts everything. The token proves a request comes
 * from Clip Send and not from another app of the profile, which can reach the
 * same port.
 */
final class Hub {
    static final long MAX_BYTES = 1L << 30;

    private Hub() {
    }

    /** One part of a clip, in a local file. */
    static final class Part {
        final String name;
        final String type;
        final File file;

        Part(String name, String type, File file) {
            this.name = name;
            this.type = type;
            this.file = file;
        }
    }

    private static HttpURLConnection open(Context context, String path, int readTimeout) throws IOException {
        Config config = Config.load(context);
        String token = config.token();
        if (token == null || config.hosts.length == 0) {
            throw new IOException("not configured");
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(
                "http", config.hosts[0], config.port, path).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(readTimeout);
        connection.setRequestProperty("X-Clip-Token", token);
        return connection;
    }

    /** {"read": true}, a clip's description, or null when nothing came. */
    static JSONObject waitFor(Context context, long after) throws Exception {
        String name = Config.load(context).name;
        HttpURLConnection connection = open(context, "/wait/" + name + "?after=" + after, 70_000);
        try {
            int code = connection.getResponseCode();
            if (code == 204) {
                return null;
            }
            if (code != 200) {
                throw new IOException("wait: " + code);
            }
            try (InputStream in = connection.getInputStream()) {
                return new JSONObject(new String(readAll(in), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }

    static void download(Context context, long id, int index, File target) throws IOException {
        HttpURLConnection connection = open(context, "/item/" + id + "/" + index, 30_000);
        try {
            if (connection.getResponseCode() != 200) {
                throw new IOException("item: " + connection.getResponseCode());
            }
            try (InputStream in = connection.getInputStream();
                    OutputStream out = new FileOutputStream(target)) {
                copy(in, out);
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Owner's watcher: profile N copied. */
    static void copied(Context context, int user) {
        try {
            HttpURLConnection connection = open(context, "/copied", 5000);
            try {
                byte[] body = Integer.toString(user).getBytes(StandardCharsets.US_ASCII);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(body.length);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body);
                }
                connection.getResponseCode();
            } finally {
                connection.disconnect();
            }
        } catch (IOException e) {
            Log.w(ClipService.TAG, "copied: " + e);
        }
    }

    /** Makes the parts the clip of every device; returns its id. */
    static long upload(Context context, String kind, List<Part> parts) throws Exception {
        long total = 0;
        JSONArray items = new JSONArray();
        for (Part part : parts) {
            total += part.file.length();
            items.put(new JSONObject()
                    .put("name", part.name)
                    .put("type", part.type)
                    .put("size", part.file.length()));
        }
        if (total > MAX_BYTES) {
            throw new IOException("over 1 GB");
        }
        String name = Config.load(context).name;
        HttpURLConnection connection = open(context, "/clip/" + name, 60_000);
        try {
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(total);
            connection.setRequestProperty("Content-Type", "application/octet-stream");
            connection.setRequestProperty(
                    "X-Clip-Meta", new JSONObject().put("kind", kind).put("items", items).toString());
            try (OutputStream out = connection.getOutputStream()) {
                for (Part part : parts) {
                    try (InputStream in = new FileInputStream(part.file)) {
                        copy(in, out);
                    }
                }
            }
            if (connection.getResponseCode() != 200) {
                throw new IOException("clip: " + connection.getResponseCode());
            }
            try (InputStream in = connection.getInputStream()) {
                return new JSONObject(new String(readAll(in), StandardCharsets.UTF_8)).getLong("id");
            }
        } finally {
            connection.disconnect();
        }
    }

    static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[1 << 16];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
            total += read;
            if (total > MAX_BYTES) {
                throw new IOException("over 1 GB");
            }
        }
        return total;
    }

    static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        copy(in, out);
        return out.toByteArray();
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
