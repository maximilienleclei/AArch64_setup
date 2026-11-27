package local.clipsend;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * adb shell am broadcast --user N -f 0x20 -n local.clipsend/.ConfigReceiver \
 *     --es hosts 100.64.0.1 --ei port 1765 --es key HEX [--ez debug true]
 * Any extra left out keeps its value.
 */
public class ConfigReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences.Editor edit = Config.prefs(context).edit();
        if (intent.hasExtra("hosts")) {
            edit.putString("hosts", intent.getStringExtra("hosts"));
        }
        if (intent.hasExtra("port")) {
            edit.putInt("port", intent.getIntExtra("port", 1765));
        }
        if (intent.hasExtra("key")) {
            edit.putString("key", intent.getStringExtra("key"));
        }
        if (intent.hasExtra("debug")) {
            edit.putBoolean("debug", intent.getBooleanExtra("debug", false));
        }
        edit.apply();
        Log.i(ClipService.TAG, "configured");
    }
}
