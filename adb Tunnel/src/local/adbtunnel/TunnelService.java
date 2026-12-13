package local.adbtunnel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Keeps one connection to the desktop's relay waiting (a standby). The relay
 * sends it a keepalive byte now and then; when the desktop's adb connects to
 * the relay, it sends GO: this service opens the next standby at once and joins
 * that connection to adbd, on this phone's loopback, until either end closes.
 * The relay is x86-64_setup's config/app/adb Tunnel/adb_tunnel.py.
 */
public class TunnelService extends Service {
    static final String TAG = "AdbTunnel";
    private static final String CHANNEL = "tunnel";
    private static final int GO = 'g';
    private static final int KEEPALIVE = 'k';
    /** Three of the relay's keepalives (its KEEPALIVE_S, 60 s) missed: the standby is dead. */
    private static final int SILENT_MS = 180_000;
    private static final int CONNECT_MS = 15_000;
    private static final int MAX_BACKOFF_MS = 60_000;
    private static final InetSocketAddress ADBD = new InetSocketAddress("127.0.0.1", 5555);

    private Thread loop;
    private String status = "";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Tunnel", NotificationManager.IMPORTANCE_MIN));
        show("Starting");
        if (loop == null) {
            loop = new Thread(this::standByForever, "standby");
            loop.start();
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private synchronized void show(String text) {
        if (text.equals(status)) {
            return;
        }
        status = text;
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_upload)
                .setContentTitle("adb to the desktop")
                .setContentText(text)
                .build();
        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
    }

    private void debug(Config config, String message) {
        if (config.debug) {
            Log.d(TAG, message);
        }
    }

    private void standByForever() {
        int backoff = 1000;
        while (true) {
            Config config = Config.load(this);
            if (!config.complete()) {
                Log.w(TAG, "not configured: stopping");
                show("Not configured");
                stopSelf();
                return;
            }
            try {
                SSLSocket standby = connect(config);
                show("Ready");
                backoff = 1000;
                waitForGo(standby);
                debug(config, "go");
                new Thread(() -> join(config, standby), "relay").start();
            } catch (IOException e) {
                debug(config, "standby: " + e);
                show("Waiting for the desktop");
                try {
                    Thread.sleep(backoff);
                } catch (InterruptedException stop) {
                    return;
                }
                backoff = Math.min(backoff * 2, MAX_BACKOFF_MS);
            }
        }
    }

    /** The first host that answers, its certificate the pinned one. */
    private SSLSocket connect(Config config) throws IOException {
        SSLSocketFactory factory = Tls.factory(config);
        IOException last = new IOException("no hosts");
        for (String host : config.hosts) {
            Socket raw = new Socket();
            try {
                raw.setKeepAlive(true);
                raw.connect(new InetSocketAddress(host, config.port), CONNECT_MS);
                SSLSocket tls = (SSLSocket) factory.createSocket(raw, host, config.port, true);
                tls.setSoTimeout(CONNECT_MS);
                tls.startHandshake();
                debug(config, "standby at " + host);
                return tls;
            } catch (IOException e) {
                close(raw);
                last = e;
            }
        }
        throw last;
    }

    /** Returns at GO; throws when the relay closes or goes silent. */
    private static void waitForGo(SSLSocket standby) throws IOException {
        try {
            standby.setSoTimeout(SILENT_MS);
            InputStream in = standby.getInputStream();
            while (true) {
                int b = in.read();
                if (b == GO) {
                    standby.setSoTimeout(0);
                    return;
                }
                if (b != KEEPALIVE) {
                    throw new IOException(b < 0 ? "closed by the relay" : "unexpected byte " + b);
                }
            }
        } catch (SocketTimeoutException e) {
            close(standby);
            throw new IOException("the relay went silent", e);
        } catch (IOException e) {
            close(standby);
            throw e;
        }
    }

    private void join(Config config, SSLSocket relay) {
        Socket adbd = new Socket();
        try {
            adbd.connect(ADBD, CONNECT_MS);
        } catch (IOException e) {
            Log.w(TAG, "adbd: " + e + " (adb tcpip 5555 not on since the last restart?)");
            close(adbd);
            close(relay);
            return;
        }
        Thread back = new Thread(() -> copy(adbd, relay), "to-desktop");
        back.start();
        copy(relay, adbd);
        try {
            back.join();
        } catch (InterruptedException ignored) {
            // Both are closed already
        }
        debug(config, "relayed connection closed");
    }

    /** Copies until either end closes, then closes both. */
    private static void copy(Socket from, Socket to) {
        byte[] buffer = new byte[65536];
        try {
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            int n;
            while ((n = in.read(buffer)) >= 0) {
                out.write(buffer, 0, n);
                out.flush();
            }
        } catch (IOException ignored) {
            // Closed, from either end
        }
        close(from);
        close(to);
    }

    private static void close(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // Already closed
        }
    }
}
