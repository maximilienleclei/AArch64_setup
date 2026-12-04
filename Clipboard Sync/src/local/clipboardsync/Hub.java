package local.clipboardsync;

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
import android.util.Base64;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.conscrypt.Conscrypt;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The desktop's hub (x86-64_setup, config/clipboard_sync/clipboard_sync_hub.py), over
 * HTTPS with its own certificate, pinned, and this device's certificate,
 * named after the device (phone-<ID>, s9...) and accepted only while that name
 * is listed in the hub's devices file (deleting the line revokes it). The token
 * proves a request comes from Clipboard Sync and not from another app of the
 * profile, which can reach the same port.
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

    /** The host that answered last, as an index into the configured hosts. */
    private static volatile int current;

    /**
     * Connected to the first host that answers, starting with the last one
     * that did: the desktop's public name, reached through Proton VPN at home
     * and away. A tailnet address after it in the configured hosts is only a
     * leftover fallback: no device is on the tailnet any more.
     */
    private static HttpURLConnection open(Context context, String path, int readTimeout,
            Consumer<HttpURLConnection> prepare) throws IOException {
        Config config = Config.load(context);
        String token = config.token();
        if (token == null || config.hosts.length == 0 || config.pin == null || config.client == null) {
            throw new IOException("not configured");
        }
        IOException last = null;
        int start = current;
        for (int i = 0; i < config.hosts.length; i++) {
            int index = (start + i) % config.hosts.length;
            HttpsURLConnection connection = (HttpsURLConnection) new URL(
                    "https", config.hosts[index], config.port, path).openConnection();
            connection.setSSLSocketFactory(tls(config));
            // The certificate is pinned: its name doesn't matter.
            connection.setHostnameVerifier((host, session) -> true);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(readTimeout);
            connection.setRequestProperty("X-Clip-Token", token);
            if (prepare != null) {
                prepare.accept(connection);
            }
            try {
                connection.connect();
                current = index;
                return connection;
            } catch (IOException e) {
                connection.disconnect();
                if (Config.debug(context)) {
                    Log.d(ClipService.TAG, config.hosts[index] + ": " + e);
                }
                last = e;
            }
        }
        throw last;
    }

    private static HttpURLConnection open(Context context, String path, int readTimeout) throws IOException {
        return open(context, path, readTimeout, null);
    }

    /**
     * Trusts the hub's own certificate only (its SHA-256: Config.pin), and
     * shows this device's certificate (Config.client), without which the hub
     * refuses the connection.
     */
    /**
     * The app's own Conscrypt (build.sh bundles it), not Android's: its
     * BoringSSL has ML-KEM on every Android version, with or without Google
     * Play system updates.
     */
    private static final Provider CONSCRYPT = Conscrypt.newProvider();

    private static SSLSocketFactory tls(Config config) throws IOException {
        String pin = config.pin;
        X509TrustManager trust = new X509TrustManager() {
            @Override
            public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
                try {
                    byte[] digest = MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded());
                    if (!MessageDigest.isEqual(digest, Config.fromHex(pin))) {
                        throw new CertificateException("not the hub's certificate");
                    }
                } catch (java.security.NoSuchAlgorithmException e) {
                    throw new CertificateException(e);
                }
            }

            @Override
            public void checkClientTrusted(X509Certificate[] chain, String auth) throws CertificateException {
                throw new CertificateException("no clients");
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
        try {
            String[] parts = config.client.split(":");
            Certificate certificate = CertificateFactory.getInstance("X.509").generateCertificate(
                    new java.io.ByteArrayInputStream(Base64.decode(parts[1], Base64.DEFAULT)));
            // The key's type is the certificate's (RSA now, EC before).
            PrivateKey key = KeyFactory.getInstance(certificate.getPublicKey().getAlgorithm())
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.decode(parts[0], Base64.DEFAULT)));
            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            store.setKeyEntry("device", key, new char[0], new Certificate[] {certificate});
            KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keys.init(store, new char[0]);
            SSLContext tls = SSLContext.getInstance("TLS", CONSCRYPT);
            tls.init(keys.getKeyManagers(), new TrustManager[] {trust}, null);
            SSLSocketFactory factory = tls.getSocketFactory();
            // The post-quantum hybrid only: the hub always offers it, and
            // X25519 alone is likely weakened (256-bit curves, the NSA's
            // post-quantum advisory of December 2026).
            Conscrypt.setNamedGroups(factory, new String[] {"X25519MLKEM768"});
            return factory;
        } catch (java.security.GeneralSecurityException | RuntimeException e) {
            throw new IOException("device certificate: " + e, e);
        }
    }

    /**
     * {"read": true}, a clip's description, or null when nothing came.
     * watcher: the device whose log watcher notices this profile's copies (null:
     * this device's own); the hub says whether it runs, to watcherOn.
     */
    static JSONObject waitFor(Context context, long after, boolean start, String watcher,
            Consumer<Boolean> watcherOn) throws Exception {
        String name = Config.load(context).name;
        HttpURLConnection connection = open(context,
                "/wait/" + name + "?after=" + after + (start ? "&start=1" : "")
                        + (watcher != null ? "&watcher=" + watcher : ""), 70_000);
        try {
            int code = connection.getResponseCode();
            String state = connection.getHeaderField("X-Watcher");
            if (state != null) {
                watcherOn.accept(state.equals("on"));
            }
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

    /** The log watcher: profile N of this device copied (0: this one). */
    static void copied(Context context, int user) {
        try {
            byte[] body = Integer.toString(user).getBytes(StandardCharsets.US_ASCII);
            String name = Config.load(context).name;
            HttpURLConnection connection = open(context, "/copied/" + name, 5000, c -> {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
            });
            try {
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

    /** The log watcher: still running (every {@link WatchService#EVERY_MS}). */
    static void watching(Context context) {
        try {
            String name = Config.load(context).name;
            HttpURLConnection connection = open(context, "/watching/" + name, 5000, c -> {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(0);
            });
            try {
                connection.getOutputStream().close();
                connection.getResponseCode();
            } finally {
                connection.disconnect();
            }
        } catch (IOException e) {
            Log.w(ClipService.TAG, "watching: " + e);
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
        String meta = new JSONObject().put("kind", kind).put("items", items).toString();
        long length = total;
        HttpURLConnection connection = open(context, "/clip/" + name, 60_000, c -> {
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(length);
            c.setRequestProperty("Content-Type", "application/octet-stream");
            c.setRequestProperty("X-Clip-Meta", meta);
        });
        try {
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
