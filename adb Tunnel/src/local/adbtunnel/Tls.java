package local.adbtunnel;

import android.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.IOException;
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
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.conscrypt.Conscrypt;

/** TLS to the relay, as Pi Remote's to its hub: the relay's certificate pinned, ours shown. */
final class Tls {
    /**
     * The app's own Conscrypt (build.sh bundles it), not Android's: its
     * BoringSSL has ML-KEM on every Android version, with or without Google
     * Play system updates.
     */
    private static final Provider CONSCRYPT = Conscrypt.newProvider();

    private Tls() {}

    static SSLSocketFactory factory(Config config) throws IOException {
        String pin = config.pin;
        X509TrustManager trust = new X509TrustManager() {
            @Override
            public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
                try {
                    byte[] digest = MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded());
                    if (!MessageDigest.isEqual(digest, Config.fromHex(pin))) {
                        throw new CertificateException("not the relay's certificate");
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
            // The post-quantum hybrid only, as Clipboard Sync and Pi Remote.
            Conscrypt.setNamedGroups(factory, new String[] {"X25519MLKEM768"});
            return factory;
        } catch (java.security.GeneralSecurityException | RuntimeException e) {
            throw new IOException("device certificate: " + e, e);
        }
    }
}
