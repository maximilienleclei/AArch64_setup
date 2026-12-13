package local.adbtunnel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** The profile started (and was unlocked), or the app was updated: start the tunnel. */
public class StartReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        start(context);
    }

    static void start(Context context) {
        try {
            context.startForegroundService(new Intent(context, TunnelService.class));
        } catch (RuntimeException e) {
            // ForegroundServiceStartNotAllowedException: not from this broadcast.
            Log.w(TunnelService.TAG, "not started: " + e);
        }
    }
}
