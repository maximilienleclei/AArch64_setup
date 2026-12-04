package local.clipboardsync;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

/**
 * A profile's notification while Owner's log watcher is not running: its
 * copies are then not noticed, so not sent (received ones still arrive). A
 * restart of Android kills the watcher, and only Owner on screen starts it
 * again, behind its log-access prompt.
 */
final class WatcherAlert {
    private static final String CHANNEL = "watcher";
    private static final int ID = 2;
    private static volatile Boolean shown;

    private WatcherAlert() {
    }

    static void show(Context context, boolean show) {
        if (Boolean.valueOf(show).equals(shown)) {
            return;
        }
        shown = show;
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (!show) {
            notifications.cancel(ID);
            return;
        }
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Copies not sent", NotificationManager.IMPORTANCE_DEFAULT));
        notifications.notify(ID, new Notification.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_share)
                .setContentTitle("Copies here aren't sent")
                .setContentText("Open the Owner profile and tap Allow")
                .setStyle(new Notification.BigTextStyle().bigText(
                        "Clipboard Sync stopped noticing copies (Android restarted). Switch to the Owner"
                                + " profile, unlock it and tap Allow on the log-access prompt."))
                .setOnlyAlertOnce(true)
                .build());
    }
}
