package local.clipboardsync;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/**
 * Owner only. Keeps {@link Watcher} running while another profile is on screen:
 * Android runs accessibility services only in the profile on screen, and froze
 * Owner's Clipboard Sync (and its logcat) as soon as the phone switched away.
 */
public class WatchService extends Service {
    private static final String CHANNEL = "watch";
    /** How often the hub hears that the watcher runs (its WATCHER_EVERY_S). */
    static final long EVERY_MS = 5 * 60 * 1000;
    private static Thread heartbeat;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Watching for copies", NotificationManager.IMPORTANCE_MIN));
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_share)
                .setContentTitle("Sending the other profiles' copies")
                .build();
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notification);
        }
        Watcher.start(this);
        startHeartbeat();
        return START_STICKY;
    }

    /**
     * Tells the hub, while the watcher runs, that it does: the other profiles
     * show a notification when it stops (a restart of Android kills it, and
     * only Owner on screen starts it again).
     */
    private synchronized void startHeartbeat() {
        if (heartbeat != null && heartbeat.isAlive()) {
            return;
        }
        android.content.Context app = getApplicationContext();
        heartbeat = new Thread(() -> {
            while (true) {
                if (Watcher.running()) {
                    Hub.watching(app);
                }
                try {
                    Thread.sleep(EVERY_MS);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "clipboardsync-heartbeat");
        heartbeat.start();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
