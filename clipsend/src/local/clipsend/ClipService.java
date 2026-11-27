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
import org.json.JSONObject;

/**
 * One clipboard for the desktop and every profile, through the desktop's hub.
 *
 * <p>Android lets only the app in front (or the keyboard) read the clipboard
 * and tells a background app nothing when it changes. It does write one line
 * to the system log for each app it refuses, in every profile. So this service
 * registers a clipboard listener (only for that line: "Denying clipboard access
 * to local.clipsend ... for user N"), and Owner's {@link Watcher}, which may
 * read the log, tells the hub. This service waits on the hub, which answers
 * either "read" (this profile copied: {@link ReadActivity} comes to the front
 * for a moment to read and send it) or a new clip from elsewhere (downloaded
 * and written to this profile's clipboard; writing is allowed from the
 * background).
 *
 * <p>Being an accessibility service is what keeps it running in the profile on
 * screen and allows it to open the reader from the background; it reads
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
        }
        connected = true;
        getSystemService(ClipboardManager.class).addPrimaryClipChangedListener(listener);
        new Thread(this::waitOnHub, "clipsend-wait").start();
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

    /** One long request at a time; the hub answers when there is something. */
    private void waitOnHub() {
        while (connected) {
            try {
                JSONObject answer = Hub.waitFor(this, Config.lastId(this));
                if (answer == null) {
                    continue;
                }
                if (answer.optBoolean("read")) {
                    debug("copied here: reading");
                    handler.post(this::read);
                } else {
                    debug("clip " + answer.optLong("id") + " (" + answer.optString("kind") + ") from "
                            + answer.optString("origin"));
                    Clips.apply(this, answer);
                }
            } catch (Exception e) {
                // Desktop off, no network yet, Tailscale reconnecting...
                debug("hub: " + e);
                pause();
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

    private void debug(String message) {
        if (Config.debug(this)) {
            Log.d(TAG, message);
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
        getSystemService(ClipboardManager.class).removePrimaryClipChangedListener(listener);
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
