package local.clipboardsync;

import android.content.ClipboardManager;
import android.content.Context;
import android.os.SystemClock;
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
 * Clipboard Sync of profile N from a new clipboard, and tells that profile's Clip
 * Send, through the desktop's hub (apps of different profiles can't reach
 * each other); Owner's own copies too. Android asks (in Owner) whether to
 * allow the log access when the logcat process starts; it then lasts as long
 * as that process.
 *
 * <p>Android asks only an app on screen: a logcat started from the background
 * (the watch service brought back after Android killed the app: low memory,
 * an update, or after compiling it, "bg-dexopt-completed") is refused without a
 * prompt, and then sees only this app's own lines: it runs, but no copy ever
 * reaches it. So the watcher proves that it reads the log: it reads the
 * clipboard from the background, which makes Android write the same line for
 * Owner ("... for user 0"), and waits for it. Only a watcher that has seen a
 * line counts as watching (the heartbeat to the hub); one that sees none
 * stops, the other profiles show "Copies here aren't sent", and the next
 * unlock of Owner starts it again from the front, where the prompt shows.
 */
final class Watcher {
    private static final Pattern DENIED = Pattern.compile(
            "Denying clipboard access to local\\.clipboardsync\\b.* for user (\\d+)");
    /** Proof attempts: the first once WatchActivity (in front, where the read
     * would be allowed and logged nothing) has gone. */
    private static final long PROBE_FIRST_MS = 3000;
    /** Up to about a minute: a logcat waiting on the prompt gets the probes'
     * lines once Allow is tapped (it reads from its start). */
    private static final long PROBE_EVERY_MS = 5000;
    private static final int PROBES = 11;
    /** A user-0 line this soon after a probe is the probe's, not a copy. */
    private static final long PROBE_LINE_MS = 2000;

    private static volatile Thread thread;
    private static volatile java.lang.Process logcat;
    /** The log reaches this watcher: it has seen a line from Android. */
    private static volatile boolean reading;
    /** When the last probe read the clipboard (elapsedRealtime), 0 if none pending. */
    private static volatile long probedAt;
    /** While the watcher still proves its access (elapsedRealtime), 0 once done. */
    private static volatile long provingUntil;

    private Watcher() {
    }

    static boolean running() {
        Thread current = thread;
        return current != null && current.isAlive();
    }

    /** Running, and the log reaches it: what the heartbeat says. */
    static boolean reading() {
        return running() && reading;
    }

    /** Running and still proving its access: don't start another yet. */
    static boolean proving() {
        return running() && SystemClock.elapsedRealtime() < provingUntil;
    }

    /** Call from the front (WatchActivity): Android asks only an app on screen. */
    static synchronized void start(Context context) {
        if (reading() || proving()) {
            return;
        }
        stop();
        Context app = context.getApplicationContext();
        reading = false;
        probedAt = 0;
        provingUntil = SystemClock.elapsedRealtime() + PROBE_FIRST_MS
                + PROBES * PROBE_EVERY_MS + PROBE_LINE_MS;
        Thread started = new Thread(() -> follow(app), "clipboardsync-watch");
        thread = started;
        started.start();
        new Thread(() -> prove(app, started), "clipboardsync-watch-proof").start();
    }

    /** Ends the logcat, and with it the watcher's thread. */
    private static synchronized void stop() {
        java.lang.Process current = logcat;
        logcat = null;
        if (current != null) {
            current.destroy();
        }
    }

    private static void follow(Context context) {
        String since = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
        java.lang.Process process = null;
        try {
            process = new ProcessBuilder(
                    "logcat", "-v", "brief", "-T", since, "ClipboardService:E", "*:S")
                    .redirectErrorStream(true)
                    .start();
            logcat = process;
            Log.i(ClipService.TAG, "watching the log");
            BufferedReader lines = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8));
            String line;
            boolean debug = Config.debug(context);
            while ((line = lines.readLine()) != null) {
                if (debug) {
                    Log.d(ClipService.TAG, "log: " + line);
                }
                Matcher match = DENIED.matcher(line);
                if (!match.find()) {
                    continue;
                }
                int user = Integer.parseInt(match.group(1));
                boolean first = !reading;
                reading = true;
                long probe = probedAt;
                if (user == 0 && probe != 0
                        && SystemClock.elapsedRealtime() - probe < PROBE_LINE_MS) {
                    // The probe's own line: proof, not a copy.
                    probedAt = 0;
                } else {
                    Hub.copied(context, user);
                }
                if (first) {
                    provingUntil = 0;
                    Log.i(ClipService.TAG, "the log reaches the watcher");
                    Hub.watching(context);
                }
            }
            Log.w(ClipService.TAG, "the log ended");
        } catch (Exception e) {
            Log.w(ClipService.TAG, "watching the log: " + e);
        } finally {
            if (process != null) {
                process.destroy();
            }
            if (thread == Thread.currentThread()) {
                reading = false;
            }
        }
    }

    /**
     * Reads the clipboard from the background until Android's refusal shows
     * in the log; if it never does, the log doesn't reach this watcher: stop.
     */
    private static void prove(Context context, Thread watcher) {
        ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
        try {
            Thread.sleep(PROBE_FIRST_MS);
            for (int i = 0; i < PROBES && !reading && watcher.isAlive(); i++) {
                probedAt = SystemClock.elapsedRealtime();
                clipboard.getPrimaryClip();
                Thread.sleep(PROBE_EVERY_MS);
            }
            Thread.sleep(PROBE_LINE_MS);
        } catch (Exception e) {
            Log.w(ClipService.TAG, "proving the log access: " + e);
        }
        if (thread == watcher && !reading) {
            Log.w(ClipService.TAG, "no log access: the watcher stops until Owner is unlocked");
            stop();
        }
        provingUntil = 0;
    }
}
