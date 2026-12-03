package local.piremote;

import android.content.Context;
import android.util.Base64;
import android.util.Log;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.conscrypt.Conscrypt;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The desktop's Pi hub, over HTTPS with its own certificate, pinned, and this
 * device's certificate, without which the hub refuses the connection. That is
 * all the authentication there is. Blocking calls: never on the main thread.
 */
final class Hub {
    static final String TAG = "PiRemote";

    private Hub() {
    }

    /** The hub answered, with a refusal: 400, 403, 404, 503... and its reason. */
    static final class Refused extends IOException {
        final int code;

        Refused(int code, String reason) {
            super(reason);
            this.code = code;
        }
    }

    /** Hosts, pin or certificate missing: nothing to connect with. */
    static final class NotConfigured extends IOException {
        NotConfigured() {
            super("not configured");
        }
    }

    /** The host that answered last, as an index into the configured hosts. */
    private static volatile int current;

    /** Connected to the first host that answers, starting with the last one that did. */
    private static HttpURLConnection open(Context context, String method, String path,
            int readTimeout, byte[] body) throws IOException {
        Config config = Config.load(context);
        if (!config.complete()) {
            throw new NotConfigured();
        }
        SSLSocketFactory tls = tls(config);
        IOException last = null;
        int start = current;
        for (int i = 0; i < config.hosts.length; i++) {
            int index = (start + i) % config.hosts.length;
            HttpsURLConnection connection = (HttpsURLConnection) new URL(
                    "https", config.hosts[index].trim(), config.port, path).openConnection();
            connection.setSSLSocketFactory(tls);
            // The certificate is pinned: its name doesn't matter.
            connection.setHostnameVerifier((host, session) -> true);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(readTimeout);
            connection.setRequestMethod(method);
            if (body != null) {
                // Before connect(): too late after it ("Already connected").
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setFixedLengthStreamingMode(body.length);
            }
            try {
                connection.connect();
                current = index;
                return connection;
            } catch (IOException e) {
                connection.disconnect();
                Log.d(TAG, config.hosts[index] + ": " + e);
                last = e;
            }
        }
        throw last;
    }

    /**
     * Trusts the hub's own certificate only (its SHA-256: Config.pin), and
     * shows this device's certificate (Config.client).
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
                    new ByteArrayInputStream(Base64.decode(parts[1], Base64.DEFAULT)));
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
     * One request; BODY (may be null) is sent as JSON. Returns the answer's
     * JSON object, or null for 204. Throws {@link Refused} for any other code.
     */
    static JSONObject call(Context context, String method, String path, JSONObject body,
            int readTimeout) throws IOException {
        byte[] bytes = "POST".equals(method)
                ? (body == null ? "{}" : body.toString()).getBytes(StandardCharsets.UTF_8) : null;
        HttpURLConnection connection = open(context, method, path, readTimeout, bytes);
        try {
            if (bytes != null) {
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(bytes);
                }
            }
            int code = connection.getResponseCode();
            if (code == 204) {
                return null;
            }
            if (code < 200 || code > 299) {
                InputStream error = connection.getErrorStream();
                String reason = error == null ? "" : read(error).trim();
                throw new Refused(code, reason.isEmpty() ? "hub answered " + code : reason);
            }
            try {
                return new JSONObject(read(connection.getInputStream()));
            } catch (JSONException e) {
                throw new IOException("unreadable answer: " + e.getMessage(), e);
            }
        } finally {
            connection.disconnect();
        }
    }

    static JSONObject get(Context context, String path) throws IOException {
        return call(context, "GET", path, null, 15_000);
    }

    /** For the user: what went wrong, in a sentence. */
    static String describe(Exception e) {
        if (e instanceof NotConfigured) {
            return "Not configured: send the hub's address and certificates over adb"
                    + " (see ConfigReceiver).";
        }
        if (e instanceof Refused) {
            return e.getMessage();
        }
        return "Hub unreachable: " + e.getMessage();
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1 << 14];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
