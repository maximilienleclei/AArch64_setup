# Quest 2: setup map

Snapshot taken 2026-11-29 over adb (USB). Meta Quest 2 (`hollywood`), Meta Horizon OS v210 on Android 14, build `UP1A.231005.007.A1` (`52371960014500150`), security patch 2026-10-06. 64-bit ARM (`arm64-v8a`). Storage: 47 of 53 GB used.

Use it to put the headset back after a factory reset. Steps that need the headset on or the phone are marked **(Max)**.

Sideloaded apps are not listed here.

## 0. Get adb access

**Read first what adb gives away: [`README.md`](README.md#adb).**

1. **(Max)** Developer mode: in the Meta Horizon app on the phone (profile 29 Meta), Devices → the Quest → *Developer Mode* on. The Meta account needs to be a (free) developer account.
2. Plug the headset into the desktop by USB. **(Max)** In the headset, accept *Allow USB debugging?* with *Always allow from this computer* ticked; if the prompt doesn't show, unplug and replug while wearing it.
3. `adb devices` lists it by its serial, model `Quest_2`. Wireless adb is off (`adb_wifi_enabled=0`); the headset has no network anyway (section 2).

## 1. Apps

Only Meta's own apps, which come with the system or which the system installs itself (installer `com.oculus.ocms`):

| App | Package |
|---|---|
| Theater home environment | `com.meta.environment.prod.theaterhome` |
| Haven 2025 environment | `com.meta.shell.env.footprint.haven2025` |
| Vista Calming environment | `com.meta.shell.env.vista.calming` |
| Accounts Center | `com.oculus.accountscenter` (disabled, section 2) |
| Privacy Checkup | `com.oculus.vrprivacycheckup` |

## 2. System settings

### Account and network

- **Signed in** to a Meta account (accounts of type `com.meta`, `com.oculus`, `com.horizonworldsplatform`). Needed for Developer mode.
- **Offline:** Wi-Fi off with no saved network, Bluetooth off, airplane mode off. Updates, the Store and casting therefore don't run; turn Wi-Fi on for a system update and back off afterwards.

### Region

- Language English (United Kingdom) (`system_locales=en-GB`), time zone `America/Toronto`, set automatically (`auto_time=1`, `auto_time_zone=1`).

### Display and power

- Brightness manual (`screen_brightness=108`, `screen_brightness_mode=0`).
- **Auto sleep 15 seconds** after the headset comes off (`dumpsys vrpowermanager`: `AutoSleepTime: 15000 ms`, proximity sensor on). Android's own screen timeout is 24 hours (`screen_off_timeout=86400000`), so only the proximity sensor puts it to sleep.
- No lock screen (`lockscreen.disabled=1`).

### Sound

Volumes (Android's steps): built-in speakers 11, headphones 7 (media and calls), alarms 6, notifications and ring 5, system 7. UI sounds on (`sound_effects_enabled=1`).

### Privacy

- Location off (`location_mode=0`).
- Backup off (`backup_enabled=0`; its transport app is also disabled, below).
- No assistant or voice commands (`assistant` empty, Assistant app disabled).

### Input

- Keyboard: Meta's own (`com.oculus.vrshell/...KeyboardInputMethodService`), the only one enabled.
- Unknown sources allowed (`install_non_market_apps=1`), for sideloading.
- Quest Link over USB available (`persist.ovr.usb.xrsp_enabled=1`).
- **Hand tracking off** (Settings → Movement tracking → Hand and body tracking): controllers only. The setting itself is readable only with root (`oculuspreferences`), but `adb shell dumpsys oculus.internal.tracking.IHandTrackingService/default` shows `Left Hand Enabled: no` and `Right Hand Enabled: no`.

### Disabled system apps (bloat)

27 Meta system apps are disabled for the user (`pm disable-user`, state `enabled=3`); none are uninstalled. To redo after a reset:

```
for p in \
  com.oculus.ovrmonitormetricsservice com.oculus.browser com.meta.credentialsmanager \
  com.oculus.bugreportservice com.meta.horizonadidservice com.oculus.tv \
  com.oculus.magicislandcastingservice com.meta.AccountsCenter.pwa com.oculus.accountscenter \
  com.oculus.guidebook com.meta.federatedcomputing.oculus com.oculus.nux.ota \
  com.oculus.websafety com.oculus.bugreportuploader com.oculus.panelapp.calendar \
  com.oculus.panelapp.kiosk com.oculus.notification_proxy com.meta.automation.pauldron.vr \
  com.oculus.backuptransportservice com.oculus.assistant com.oculus.quickpromotionservice \
  com.oculus.metacam com.oculus.appautomation com.oculus.remotedesktop \
  com.microsoft.rdc.androidx com.oculus.avatareditor com.oculus.presence
do adb shell pm disable-user --user 0 $p; done
```

What they are, roughly: the Browser, TV, Guidebook (Guardian tutorial), Assistant (voice commands), Meta Camera, Avatar editor, Calendar panel, Store kiosk and promotions panels, presence (friends' online status), notification proxy, casting service, Remote Desktop with its Microsoft RDP client, Accounts Center (also its web version), credentials manager, backup transport, ad ID service, web safety filter, out-of-box update screen (`nux.ota`), metrics, bug reports and their uploader, federated learning, and Meta's test automation (`appautomation`, `pauldron`). Undo one with `adb shell pm enable <package>`.

## 3. Not captured here

- Refresh rate, Guardian boundary and controller settings (Meta's own preferences store, `oculuspreferences`, root only), and the locomotion comfort settings (`horizonos:world_movement_*`, all at their values on 2026-11-29): redo in the headset.
- The library and home layout (not readable over adb).
