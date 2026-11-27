package local.clipsend;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Android lets only the app in front (or the keyboard) read the clipboard and
 * tells a background app nothing when it changes. It does write one line to the
 * system log for each app it refuses, in every profile. So:
 *
 * <ul>
 *   <li>In Owner, where Android's log-access prompt can be answered, {@link
 *       Watcher} reads the log and tells the desktop "profile N copied".
 *   <li>In each other profile, this service registers a clipboard listener
 *       (only for that log line: "Denying clipboard access to local.clipsend
 *       ... for user N") and waits on the desktop for the notice. It then
 *       brings {@link ReadActivity} to the front for a moment to read the
 *       clipboard and send it. The desktop drops the notice when the copy is
 *       one it just sent (KDE Connect writing it here).
 * </ul>
 *
 * The notice goes through the desktop because apps of different profiles
 * can't reach each other. Being an accessibility service is what keeps this
 * running and allows it to open the reader from the background; it reads
 * nothing on screen.
 */
public class ClipService extends AccessibilityService {
    static final String TAG = "ClipSend";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ClipboardManager.OnPrimaryClipChangedListener listener = () -> { };
    private volatile boolean connected;

    static int userId() {
        return Process.myUid() / 100000;
    }

    @Override
    protected void onServiceConnected() {
        if (userId() == 0) {
            // Owner: start the log watcher from the front, where the prompt
            // can be shown, and not over the lock screen, which closes it.
            if (getSystemService(KeyguardManager.class).isKeyguardLocked()) {
                registerReceiver(new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        unregisterReceiver(this);
                        startWatcher();
                    }
                }, new IntentFilter(Intent.ACTION_USER_PRESENT));
            } else {
                startWatcher();
            }
            return;
        }
        connected = true;
        getSystemService(ClipboardManager.class).addPrimaryClipChangedListener(listener);
        new Thread(this::waitForCopies, "clipsend-wait").start();
    }

    private void startWatcher() {
        if (Watcher.running()) {
            return;
        }
        startActivity(new Intent(this, WatchActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_NO_ANIMATION
                        | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
    }

    /** One long request at a time to the desktop: 200 = this profile copied. */
    private void waitForCopies() {
        while (connected) {
            Config config = Config.load(this);
            String token = config.triggerToken();
            if (token == null || config.hosts.length == 0) {
                Log.w(TAG, "not configured");
                return;
            }
            boolean copied = false;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(
                        "http", config.hosts[0], config.port, "/wait/" + userId()).openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(70_000);
                connection.setRequestProperty("X-Clip-Token", token);
                int code = connection.getResponseCode();
                copied = code == 200;
                if (code != 200 && code != 204) {
                    Log.w(TAG, "wait: " + code);
                    pause();
                }
            } catch (Exception e) {
                // Desktop off, no network yet, Tailscale reconnecting...
                if (Config.debug(this)) {
                    Log.d(TAG, "wait: " + e);
                }
                pause();
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            if (copied) {
                if (Config.debug(this)) {
                    Log.d(TAG, "copy: reading");
                }
                handler.post(this::read);
            }
        }
    }

    private void read() {
        try {
            startActivity(new Intent(this, ReadActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_NO_ANIMATION
                            | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
        } catch (RuntimeException e) {
            Log.w(TAG, "could not open the reader", e);
        }
    }

    private static void pause() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean onUnbind(Intent intent) {
        connected = false;
        if (userId() != 0) {
            getSystemService(ClipboardManager.class).removePrimaryClipChangedListener(listener);
        }
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
