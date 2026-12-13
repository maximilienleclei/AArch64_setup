package local.adbtunnel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * adb shell am broadcast --user N -f 0x20 -n local.adbtunnel/.ConfigReceiver \
 *     --es hosts HOST[,HOST...] --ei port 1767 --es pin SHA256HEX --es client KEY:CERT
 * Any extra left out keeps its value; --ez debug true logs each step. PIN is
 * the SHA-256 of the relay's certificate (Clipboard Sync's hub's); CLIENT is
 * this device's key and certificate (base64 PKCS#8 and X.509), the kind
 * Clipboard Sync is given. Then start the service with
 * `am start-foreground-service --user N -n local.adbtunnel/.TunnelService`:
 * from here Android may refuse it (a background start).
 */
public class ConfigReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences.Editor edit = Config.prefs(context).edit();
        for (String extra : new String[] {"hosts", "pin", "client"}) {
            if (intent.hasExtra(extra)) {
                edit.putString(extra, intent.getStringExtra(extra));
            }
        }
        if (intent.hasExtra("port")) {
            edit.putInt("port", intent.getIntExtra("port", Config.PORT));
        }
        if (intent.hasExtra("debug")) {
            edit.putBoolean("debug", intent.getBooleanExtra("debug", false));
        }
        edit.commit();
        Log.i(TunnelService.TAG, "configured");
        StartReceiver.start(context);
    }
}
