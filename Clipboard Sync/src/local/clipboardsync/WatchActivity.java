package local.clipboardsync;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;

/**
 * Invisible and lets touches through. Android shows the log-access prompt only
 * to an app in front, so the watcher is started from here, and this stays a
 * moment, until logcat has asked.
 */
public class WatchActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        Watcher.start(this);
        startForegroundService(new android.content.Intent(this, WatchService.class));
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            finish();
            overridePendingTransition(0, 0);
        }, 2000);
    }
}
