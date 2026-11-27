package local.clipsend;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Owner only: follows the system log for the line Android writes when it keeps
 * Clip Send of profile N from a new clipboard, and tells that profile's Clip
 * Send, through the desktop (apps of different profiles can't reach each
 * other). Android asks (in Owner) whether to allow the log access when the
 * logcat process starts; it then lasts as long as that process.
 */
final class Watcher {
    private static final Pattern DENIED = Pattern.compile(
            "Denying clipboard access to local\\.clipsend\\b.* for user (\\d+)");

    private static volatile Thread thread;

    private Watcher() {
    }

    static boolean running() {
        Thread current = thread;
        return current != null && current.isAlive();
    }

    static synchronized void start(Context context) {
        if (running()) {
            return;
        }
        Context app = context.getApplicationContext();
        thread = new Thread(() -> follow(app), "clipsend-watch");
        thread.start();
    }

    private static void follow(Context context) {
        String since = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
        java.lang.Process logcat = null;
        try {
            logcat = new ProcessBuilder(
                    "logcat", "-v", "brief", "-T", since, "ClipboardService:E", "*:S")
                    .redirectErrorStream(true)
                    .start();
            Log.i(ClipService.TAG, "watching the log");
            BufferedReader lines = new BufferedReader(new InputStreamReader(
                    logcat.getInputStream(), StandardCharsets.UTF_8));
            String line;
            boolean debug = Config.debug(context);
            while ((line = lines.readLine()) != null) {
                if (debug) {
                    Log.d(ClipService.TAG, "log: " + line);
                }
                Matcher match = DENIED.matcher(line);
                if (match.find()) {
                    int user = Integer.parseInt(match.group(1));
                    if (user != 0) {
                        tell(context, user);
                    }
                }
            }
            Log.w(ClipService.TAG, "the log ended");
        } catch (Exception e) {
            Log.w(ClipService.TAG, "watching the log: " + e);
        } finally {
            if (logcat != null) {
                logcat.destroy();
            }
        }
    }

    private static void tell(Context context, int user) {
        Sender.copied(context, user);
    }
}
