package local.clipsend;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * adb shell am broadcast --user N -f 0x20 -n local.clipsend/.ConfigReceiver \
 *     --es hosts 192.168.2.12,100.64.0.1 --ei port 1765 --es key HEX --es pin SHA256HEX \
 *     [--es name NAME] [--ez debug true]
 * Any extra left out keeps its value. NAME defaults to phone-<profile ID>; PIN
 * is the SHA-256 of the hub's certificate.
 */
public class ConfigReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences.Editor edit = Config.prefs(context).edit();
        for (String extra : new String[] {"hosts", "key", "name", "pin"}) {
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
