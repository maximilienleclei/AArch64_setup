package local.clipboardsync;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * adb shell am broadcast --user N -f 0x20 -n local.clipboardsync/.ConfigReceiver \
 *     --es hosts headscale.maximilien.leclei.net --ei port 1765 --es key HEX \
 *     --es pin SHA256HEX --es client KEY:CERT [--es name NAME] [--ez debug true]
 * Any extra left out keeps its value. NAME defaults to phone-<profile ID>; PIN
 * is the SHA-256 of the hub's certificate; CLIENT is this device's, from
 * x86-64_setup config/clipboard_sync/clipboard_sync_device_cert.sh NAME.
 */
public class ConfigReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences.Editor edit = Config.prefs(context).edit();
        for (String extra : new String[] {"hosts", "key", "name", "pin", "client"}) {
            if (intent.hasExtra(extra)) {
                edit.putString(extra, intent.getStringExtra(extra));
            }
        }
        if (intent.hasExtra("port")) {
            edit.putInt("port", intent.getIntExtra("port", 1765));
        }
        if (intent.hasExtra("debug")) {
            edit.putBoolean("debug", intent.getBooleanExtra("debug", false));
        }
        edit.apply();
        Log.i(ClipService.TAG, "configured");
    }
}
