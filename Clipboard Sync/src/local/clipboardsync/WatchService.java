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
 * It doesn't start the watcher: brought back by Android in the background, it
 * would get a logcat without log access (Android asks only an app on screen);
 * WatchActivity starts it, from the front.
 */
public class WatchService extends Service {
    private static final String CHANNEL = "watch";
    /** How often the hub hears that the watcher runs (its WATCHER_EVERY_S). */
    static final long EVERY_MS = 5 * 60 * 1000;
    private static Thread heartbeat;
    private static boolean screenReceiver;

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
        startHeartbeat();
        listenForScreenOn();
        return START_STICKY;
    }

    /**
     * Tells the hub, while the watcher runs and the log reaches it, that it
     * does: the other profiles show a notification when it stops (a restart of
     * Android kills it, a logcat without log access stops it, and only Owner
     * unlocked starts it again).
     */
    private synchronized void startHeartbeat() {
        if (heartbeat != null && heartbeat.isAlive()) {
            return;
        }
        android.content.Context app = getApplicationContext();
        heartbeat = new Thread(() -> {
            while (true) {
                if (Watcher.reading()) {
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

    /**
     * Says it again as soon as the screen comes on: the heartbeat's sleep
     * doesn't count the phone's deep sleep, so after a night it could be
     * minutes late, and the profile on screen would show the notification
     * for nothing. Android sends SCREEN_ON to every running profile.
     */
    private synchronized void listenForScreenOn() {
        if (screenReceiver) {
            return;
        }
        screenReceiver = true;
        android.content.Context app = getApplicationContext();
        app.registerReceiver(new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, Intent intent) {
                if (Watcher.reading()) {
                    new Thread(() -> Hub.watching(app), "clipboardsync-heartbeat-now").start();
                }
            }
        }, new android.content.IntentFilter(Intent.ACTION_SCREEN_ON));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
