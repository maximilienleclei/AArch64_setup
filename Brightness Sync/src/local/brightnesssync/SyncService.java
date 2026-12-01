package local.brightnesssync;

import android.accessibilityservice.AccessibilityService;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

/**
 * One screen brightness for every profile of the phone.
 *
 * <p>Android keeps a brightness per profile (Settings.System, per user). This
 * service, in every profile, writes each change of its profile's brightness
 * to two global settings, which all profiles share; when a profile comes on
 * screen, its own copy of the service is bound (Android binds accessibility
 * services in the profile on screen only) and sets the profile's brightness
 * to the global one. No network and no other running profile are involved.
 *
 * <p>Being an accessibility service is only that signal; it reads nothing on
 * screen.
 */
public class SyncService extends AccessibilityService {
    static final String TAG = "BrightnessSync";
    static final String LEVEL = "brightness_sync_level";
    static final String MODE = "brightness_sync_mode";

    /**
     * After coming on screen, how long a change to another value than the
     * shared one is taken for Android loading the profile's own brightness,
     * and undone, rather than for the user moving the slider.
     */
    private static final long SETTLE_MS = 2000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ContentObserver observer = new ContentObserver(handler) {
        @Override
        public void onChange(boolean selfChange) {
            changed();
        }
    };
    private long settleUntil;
    private int targetLevel = -1;
    private int targetMode = -1;

    @Override
    protected void onServiceConnected() {
        ContentResolver resolver = getContentResolver();
        targetLevel = Settings.Global.getInt(resolver, LEVEL, -1);
        targetMode = Settings.Global.getInt(resolver, MODE, -1);
        if (targetLevel < 0) {
            // First profile ever: its brightness becomes the shared one.
            publish();
        } else {
            apply();
            settleUntil = SystemClock.uptimeMillis() + SETTLE_MS;
        }
        resolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, observer);
        resolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE), false, observer);
    }

    private void changed() {
        if (SystemClock.uptimeMillis() < settleUntil) {
            if (level() != targetLevel || (targetMode >= 0 && mode() != targetMode)) {
                apply();
            }
            return;
        }
        publish();
    }

    /** This profile's brightness becomes the shared one. */
    private void publish() {
        int level = level();
        int mode = mode();
        if (level < 0) {
            return;
        }
        ContentResolver resolver = getContentResolver();
        try {
            if (Settings.Global.getInt(resolver, LEVEL, -1) != level) {
                Settings.Global.putInt(resolver, LEVEL, level);
            }
            if (mode >= 0 && Settings.Global.getInt(resolver, MODE, -1) != mode) {
                Settings.Global.putInt(resolver, MODE, mode);
            }
        } catch (SecurityException e) {
            Log.w(TAG, "can't share the brightness (WRITE_SECURE_SETTINGS not granted): " + e);
        }
    }

    /** The shared brightness becomes this profile's. */
    private void apply() {
        ContentResolver resolver = getContentResolver();
        try {
            if (targetMode >= 0 && mode() != targetMode) {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, targetMode);
            }
            if (level() != targetLevel) {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, targetLevel);
            }
        } catch (SecurityException | IllegalArgumentException e) {
            Log.w(TAG, "can't set the brightness (WRITE_SETTINGS not allowed): " + e);
        }
    }

    private int level() {
        return Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, -1);
    }

    private int mode() {
        return Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, -1);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        getContentResolver().unregisterContentObserver(observer);
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
