package local.clipsend;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * Share → "Copy everywhere": any file, photo or text from any app becomes the
 * clipboard of every device. Android file managers don't put files on the
 * clipboard, so this is how a file is copied from the phone. Invisible; stays
 * only while the files are read (the sharing app's permission ends with it).
 */
public class ShareActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        Intent intent = getIntent();
        List<Uri> uris = new ArrayList<>();
        if (Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction())) {
            ArrayList<Uri> list = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri.class);
            if (list != null) {
                uris.addAll(list);
            }
        } else {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
            if (uri != null) {
                uris.add(uri);
            }
        }
        CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String html = intent.getStringExtra(Intent.EXTRA_HTML_TEXT);
        android.content.Context app = getApplicationContext();
        Toast.makeText(app, "Copying to your devices", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String result = "Copied to your devices";
            try {
                if (!uris.isEmpty()) {
                    List<Hub.Part> parts = Clips.copyUris(app, uris);
                    main.post(this::close);
                    Clips.sendParts(app, parts);
                } else if (text != null) {
                    main.post(this::close);
                    Clips.sendText(app, text.toString(), html);
                } else {
                    result = "Nothing to copy";
                }
            } catch (Exception e) {
                Log.w(ClipService.TAG, "share: " + e);
                result = "Not copied: " + e.getMessage();
            }
            String message = result;
            main.post(() -> {
                close();
                Toast.makeText(app, message, Toast.LENGTH_SHORT).show();
            });
        }, "clipsend-share").start();
    }

    private void close() {
        if (!isFinishing()) {
            finish();
            overridePendingTransition(0, 0);
        }
    }
}
