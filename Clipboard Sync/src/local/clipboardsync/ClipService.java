package local.clipboardsync;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import org.json.JSONObject;

/**
 * One clipboard for the desktop and every profile, through the desktop's hub.
 *
 * <p>Android lets only the app in front (or the keyboard) read the clipboard
 * and tells a background app nothing when it changes. It does write one line
 * to the system log for each app it refuses, in every profile. So this service
 * registers a clipboard listener (only for that line: "Denying clipboard access
 * to local.clipboardsync ... for user N"), and Owner's {@link Watcher}, which may
 * read the log, tells the hub. This service waits on the hub, which answers
 * either "read" (this profile copied: a focused 1x1 overlay window reads and
 * sends it, or {@link ReadActivity} from the front when the window gets no
 * focus) or a new clip from elsewhere (downloaded
 * and written to this profile's clipboard; writing is allowed from the
 * background).
 *
 * <p>Being an accessibility service is what keeps it running in the profile on
 * screen and allows it to open the reader from the background; it reads
 * nothing on screen.
 */
public class ClipService extends AccessibilityService {
    static final String TAG = "ClipboardSync";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ClipboardManager.OnPrimaryClipChangedListener listener = () -> { };
    private volatile boolean connected;
    /** When the screen last came on (elapsedRealtime), or this service started. */
    private volatile long screenOnAt;
    private final BroadcastReceiver screenOn = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            screenOnAt = SystemClock.elapsedRealtime();
        }
    };
    /** Owner's watcher says it runs at the latest this long after the screen comes on. */
    private static final long SCREEN_ON_GRACE_MS = 10_000;

    /** The device name of this phone's Owner, whose log watcher notices every profile's copies. */
    static final String OWNER = "phone-0";

    static int userId() {
        return Process.myUid() / 100000;
    }

    /** Owner: each unlock starts the log watcher again if the log doesn't reach it. */
    private final BroadcastReceiver unlocked = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            startWatcher();
        }
    };

    @Override
    protected void onServiceConnected() {
        if (userId() == 0) {
            // Owner: start the log watcher from the front, where the prompt
            // can be shown, and not over the lock screen, which closes it;
            // again at each unlock while it has no log access.
            registerReceiver(unlocked, new IntentFilter(Intent.ACTION_USER_PRESENT));
            if (!getSystemService(KeyguardManager.class).isKeyguardLocked()) {
                startWatcher();
            }
        }
        connected = true;
        screenOnAt = SystemClock.elapsedRealtime();
        registerReceiver(screenOn, new IntentFilter(Intent.ACTION_SCREEN_ON));
        getSystemService(ClipboardManager.class).addPrimaryClipChangedListener(listener);
        new Thread(this::waitOnHub, "clipboardsync-wait").start();
    }

    private void startWatcher() {
        if (Watcher.reading() || Watcher.proving()) {
            return;
        }
        startActivity(new Intent(this, WatchActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_NO_ANIMATION
                        | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
    }

    /** One long request at a time; the hub answers when there is something. */
    private void waitOnHub() {
        // Started: the profile was stopped, and Android emptied its clipboard.
        // The first answer from the hub asks for the current clip again, even
        // one this profile sent.
        boolean start = true;
        while (connected) {
            try {
                long asked = SystemClock.elapsedRealtime();
                JSONObject answer = Hub.waitFor(this, Config.lastId(this), start,
                        userId() == 0 ? null : OWNER, on -> watcherState(on, asked));
                start = false;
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
                // Desktop off, no network yet, VPN reconnecting...
                debug("hub: " + e);
                pause();
            }
        }
    }

    /**
     * Shows or clears the "copies here aren't sent" notification. Off counts
     * only while the screen is on, and only from a wait asked well after it
     * came on: in deep sleep Owner's watcher can't say it runs, and the hub,
     * not hearing from it, says off (and would wake the phone with a
     * notification at night).
     */
    private void watcherState(boolean on, long asked) {
        if (on) {
            WatcherAlert.show(this, false);
        } else if (getSystemService(PowerManager.class).isInteractive()
                && asked - screenOnAt >= SCREEN_ON_GRACE_MS) {
            WatcherAlert.show(this, true);
        }
    }

    /** How long the overlay waits for the focus before the reader comes to the front instead. */
    private static final long OVERLAY_FOCUS_WAIT_MS = 700;

    /**
     * Reads the clipboard through a 1x1 window of this accessibility service:
     * a window with the focus is what Android lets read the clipboard, and
     * unlike an activity it doesn't pause the app in front (Brave turned a
     * full-screen video into picture-in-picture each time the reader came to
     * the front). The reader activity is the fallback when the window gets no
     * focus.
     */
    private void read() {
        WindowManager windows = getSystemService(WindowManager.class);
        boolean[] settled = {false};
        View probe = new View(this) {
            @Override
            public void onWindowFocusChanged(boolean hasFocus) {
                super.onWindowFocusChanged(hasFocus);
                if (!hasFocus || settled[0]) {
                    return;
                }
                settled[0] = true;
                ReadActivity.readClipboard(ClipService.this);
                handler.post(() -> removeQuietly(windows, this));
            }
        };
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                1, 1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        try {
            windows.addView(probe, params);
        } catch (RuntimeException e) {
            debug("no overlay: " + e);
            readThroughActivity();
            return;
        }
        handler.postDelayed(() -> {
            if (!settled[0]) {
                settled[0] = true;
                removeQuietly(windows, probe);
                debug("the overlay got no focus: reading from the front");
                readThroughActivity();
            }
        }, OVERLAY_FOCUS_WAIT_MS);
    }

    private static void removeQuietly(WindowManager windows, View view) {
        try {
            windows.removeViewImmediate(view);
        } catch (RuntimeException ignored) {
            // Already gone
        }
    }

    private void readThroughActivity() {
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
        unregisterReceiver(screenOn);
        if (userId() == 0) {
            unregisterReceiver(unlocked);
        }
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
