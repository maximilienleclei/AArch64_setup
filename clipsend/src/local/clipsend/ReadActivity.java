package local.clipsend;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.util.Log;

/** Invisible; reads the clipboard once it has the focus, then closes; sends after. */
public class ReadActivity extends Activity {
    private boolean done;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || done) {
            return;
        }
        done = true;
        try {
            ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                // The clipboard's permission to read its files lasts until
                // the next copy, not just while this is open.
                Runnable send = Clips.fromClipboard(getApplicationContext(), clip);
                if (send != null) {
                    new Thread(send, "clipsend-send").start();
                }
            }
        } catch (RuntimeException e) {
            Log.w(ClipService.TAG, "could not read the clipboard", e);
        }
        finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!isFinishing()) {
            finish();
        }
    }
}
