package local.clipboardsync;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.util.Log;

/** Invisible; reads the clipboard once it has the focus, then closes; sends after. The fallback when the overlay of
 * {@link ClipService} gets no focus: coming to the front, it pauses the app in front (a full-screen video goes to
 * picture-in-picture). */
public class ReadActivity extends Activity {
    private boolean done;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || done) {
            return;
        }
        done = true;
        readClipboard(this);
        finish();
        overridePendingTransition(0, 0);
    }

    /** Reads the clipboard (only while a window of this app has the focus) and sends it. */
    static void readClipboard(Context context) {
        try {
            ClipData clip = context.getSystemService(ClipboardManager.class).getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                // The clipboard's permission to read its files lasts until
                // the next copy, not just while this is open.
                Runnable send = Clips.fromClipboard(context.getApplicationContext(), clip);
                if (send != null) {
                    new Thread(send, "clipboardsync-send").start();
                }
            }
        } catch (RuntimeException e) {
            Log.w(ClipService.TAG, "could not read the clipboard", e);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!isFinishing()) {
            finish();
        }
    }
}
