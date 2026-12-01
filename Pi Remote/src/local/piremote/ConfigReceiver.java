package local.piremote;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

/**
 * adb shell am broadcast --user N -f 0x20 -n local.piremote/.ConfigReceiver \
 *     --es hosts HOST[,HOST...] --ei port 1766 --es pin SHA256HEX --es client KEY:CERT
 * Any extra left out keeps its value. PIN is the SHA-256 of the hub's
 * certificate; CLIENT is this device's key and certificate (base64 PKCS#8 and
 * X.509), the same kind Clipboard Sync is given.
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
            edit.putInt("port", intent.getIntExtra("port", 1766));
        }
        edit.apply();
        Log.i(Hub.TAG, "configured");
    }
}
