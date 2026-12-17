# TV: setup map

Snapshot over adb on 2026-11-25, kept up to date since. Sony BRAVIA XR-65X90L (model `BRAVIA_VH22`), Google TV on Android 12, build `STT2.230505.001.S136`, security patch 2026-05-01. 32-bit ARM (`armeabi-v7a`).

Use it to put the TV back after a factory reset. An agent with adb access to the TV can do almost everything below; steps that need the remote or a secret are marked **(Max)**.

Secrets are not in this file (this repository is public):
- the Proton account password: Max signs in by QR code (section 5);
- the IP control pre-shared key: Max knows it; written `<PSK>` below;
- the home Wi-Fi password: in the desktop's NetworkManager connection for it (`nmcli -s -g 802-11-wireless-security.psk connection show <Wi-Fi name>`); written `<Wi-Fi password>` below.

## 0. Get adb access

**Read first what adb gives away: [`README.md`](README.md#adb).**

1. **(Max)** Settings → System → About → press *Build* 7 times to unlock Developer options. Then in Developer options, turn on *USB debugging* and *Network debugging* (adb over TCP port 5555).
2. From the desktop, on the home Wi-Fi: `adb connect 192.168.2.26:5555`. **(Max)** On the TV, accept *Allow USB debugging?* with *Always allow from this computer* ticked.
3. Leave Developer options on: the RetroArch automation (section 6) relies on adb-granted permissions.

## 1. Apps

Install Obtainium first (manual APK from its GitHub releases). Then import `tv-obtainium.json` (next to this file, exported from the TV's Obtainium): Obtainium → Settings → Import. That re-adds every Obtainium app below with its exact source; install each from Obtainium. Pick the `armeabi-v7a` APK whenever a release offers several.

| App | Package | Version (2026-11-25) | Source |
|---|---|---|---|
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | https://github.com/ImranR98/Obtainium (manual APK the first time, then tracks itself) |
| Aurora Store | `com.aurora.store` | 4.8.5 | Obtainium: https://auroraoss.com/api/files. Kept to update **Android System WebView** (`com.google.android.webview`): the TV has no Google Play, and Aurora installed and updates it |
| Brave | `com.brave.browser` | 1.100.58 | Obtainium: https://github.com/brave/brave-browser (APK `BraveMonoarm.apk`) |
| Jellyfin (Android TV) | `org.jellyfin.androidtv` | 0.20.0 | Obtainium: https://github.com/jellyfin/jellyfin-androidtv |
| Key Mapper | `io.github.sds100.keymapper` | 4.7.2-foss | Obtainium: https://github.com/keymapperorg/KeyMapper (FOSS build) |
| Material Files | `me.zhanghai.android.files` | 1.7.5 | Obtainium: https://github.com/zhanghai/MaterialFiles |
| mpv | `is.xyz.mpv` | 2026-09-17-release | Obtainium: https://github.com/mpv-android/mpv-android (CRT shader: section 7) |
| RetroArch | `com.retroarch` | 1.22.2_GIT | Obtainium: https://buildbot.libretro.com/stable/ |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium: https://github.com/researchxxl/syncthing-android |
| Termux | `com.termux` | 0.118.3 | Obtainium: https://github.com/termux/termux-app |
| Termux:Boot | `com.termux.boot` | 0.8.1 | Obtainium: https://github.com/termux/termux-boot |
| TizenTube (Cobalt) | `io.gh.reisxd.tizentube.cobalt` | 2.0.3 | Obtainium: https://github.com/reisxd/TizenTubeCobalt |
| TV Remote | `com.porter.tvremote` | 1.7 | Obtainium: https://github.com/Legvan/tv-remote |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium: https://github.com/ProtonVPN/android-app (APK `production-vanilla-direct-release`; it holds `armeabi-v7a`) |
| TiviMate | `ar.tvplayer.tv` | 5.3.3 | manual APK |
| 爱壹帆 (iyf) | `tv.ifvod.classic` | 2.4.5 | manual APK |
| ltvL launcher | `com.leanbitlab.ltvL` | 2026.08.10 | manual APK |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`), `adb install`; section 7, *Clipboard Sync* |

Obtainium refuses Android backups, so the export file is the only copy of its list: after adding or removing an Obtainium app on the TV, export again (Obtainium → Settings → Export, saved to `Download/Obtainium/`) and replace `tv-obtainium.json`.

## 2. System settings

### Home screen and accessibility

- **Default home app:** ltvL (`com.leanbitlab.ltvL/.MainActivity`). Set it when Android asks after pressing Home, or in Settings → Apps → Default apps.
- **Accessibility services on** (Settings → System → Accessibility): ltvL (*LauncherAccessibilityService*), Key Mapper, Clipboard Sync. Via adb:
  ```
  adb shell settings put secure enabled_accessibility_services com.leanbitlab.ltvL/com.leanbitlab.ltvL.LauncherAccessibilityService:io.github.sds100.keymapper/io.github.sds100.keymapper.system.accessibility.MyAccessibilityService:local.clipboardsync/local.clipboardsync.ClipService
  adb shell settings put secure accessibility_enabled 1
  ```
- **Permissions granted over adb:**
  ```
  adb shell pm grant io.github.sds100.keymapper android.permission.WRITE_SECURE_SETTINGS
  adb shell pm grant local.clipboardsync android.permission.READ_LOGS
  adb shell appops set com.leanbitlab.ltvL GET_USAGE_STATS allow
  for p in com.retroarch me.zhanghai.android.files com.aurora.store com.github.catfriend1.syncthingfork; do adb shell appops set $p MANAGE_EXTERNAL_STORAGE allow; done
  ```
  (Termux's `READ_LOGS`: section 6.)
- **Screensaver:** Jellyfin's (`settings put secure screensaver_components org.jellyfin.androidtv/org.jellyfin.androidtv.integration.dream.LibraryDreamService`, `screensaver_enabled 1`, `screensaver_activate_on_sleep 1`). ltvL's back button opens it (section 7).
- **Timeouts:** screen off after 10 min (`system screen_off_timeout 600000`); sleep and attentive timeouts 24 h (`secure sleep_timeout 86400000`, `secure attentive_timeout 86400000`).
- **Names and inputs:** device and Bluetooth name `tv`; HDMI 4 labelled **PC** (Settings → Channels & Inputs → External inputs); locale `en-CA`, time zone `America/Toronto`; backup off.
- **Exempt from battery optimisation:** Termux, Key Mapper, Syncthing-Fork, Obtainium (its update checks):
  ```
  adb shell dumpsys deviceidle whitelist +com.termux
  adb shell dumpsys deviceidle whitelist +io.github.sds100.keymapper
  adb shell dumpsys deviceidle whitelist +com.github.catfriend1.syncthingfork
  adb shell dumpsys deviceidle whitelist +dev.imranr.obtainium
  ```

### Removed and disabled system apps (bloat)

Removed for the user with `pm uninstall --user 0` (65 packages). The packages stay in the system image, so a factory reset brings them back; re-run this. A package missing on a newer firmware just prints an error; ignore it.

```sh
for p in \
  com.amazon.amazonvideo.livingroom \
  com.android.dreams.basic \
  com.android.dynsystem \
  com.android.htmlviewer \
  com.android.printspooler \
  com.android.vending \
  com.apple.atve.sony.appletv \
  com.disney.disneyplus \
  com.google.android.apps.mediashell \
  com.google.android.apps.tv.dreamx \
  com.google.android.apps.tv.launcherx \
  com.google.android.feedback \
  com.google.android.gms \
  com.google.android.gsf \
  com.google.android.katniss \
  com.google.android.marvin.talkback \
  com.google.android.onetimeinitializer \
  com.google.android.partnersetup \
  com.google.android.play.games \
  com.google.android.syncadapters.calendar \
  com.google.android.tts \
  com.google.android.videos \
  com.google.android.youtube.tv \
  com.google.android.youtube.tvmusic \
  com.mediatek.dmagent \
  com.netflix.ninja \
  com.netflix.partner.ncm \
  com.qterics.da.product \
  com.sony.dtv.accessibility.tutorial \
  com.sony.dtv.airplayapp \
  com.sony.dtv.assistantadapter \
  com.sony.dtv.customersupport \
  com.sony.dtv.da.service \
  com.sony.dtv.demosupport \
  com.sony.dtv.demosystemsupport \
  com.sony.dtv.distancealert \
  com.sony.dtv.ecodashboard \
  com.sony.dtv.eulaviewer \
  com.sony.dtv.frame \
  com.sony.dtv.gestureapp \
  com.sony.dtv.helpguidecontents \
  com.sony.dtv.homekit \
  com.sony.dtv.lastaccess \
  com.sony.dtv.livingfit \
  com.sony.dtv.multiscreendemo \
  com.sony.dtv.osat.music \
  com.sony.dtv.privacypolicy \
  com.sony.dtv.promos \
  com.sony.dtv.seeds.auth \
  com.sony.dtv.seeds.iot \
  com.sony.dtv.seeds.iot.remotestart \
  com.sony.dtv.sensingcamera.fwupdate \
  com.sony.dtv.sensingcamera.settings \
  com.sony.dtv.sensingfusionservice \
  com.sony.dtv.smarthelp \
  com.sony.dtv.sonybugreportsys \
  com.sony.dtv.sonyselect \
  com.sony.dtv.usercontext \
  com.sony.dtv.voicerecognitionconfirmation \
  com.sony.dtv.voicesearch \
  com.sonyericsson.idd.agent \
  com.sonypicturescore \
  com.vewd.core.service \
  tv.samba.ssm \
  tv.samba.ssm.ui \
; do adb shell pm uninstall --user 0 "$p"; done
```

Disabled with `pm disable-user --user 0` (5 packages):

```sh
for p in \
  com.google.android.tungsten.setupwraith \
  com.sony.dtv.b2b.softap \
  com.sony.dtv.b2b.vendorprotocol \
  com.sony.dtv.smartmediaapp \
  com.sony.dtv.sonytab \
; do adb shell pm disable-user --user 0 "$p"; done
```

To bring one back: `adb shell cmd package install-existing <package>` (or `pm enable <package>` for a disabled one).

Note: this removes almost all of Google (Play Store, Play services, Google TV launcher, YouTube, Assistant). Kept: Gboard (`com.google.android.inputmethod.latin`, the only keyboard), Android System WebView (updated through Aurora), the Android TV remote service (`com.google.android.tv.remote.service`, used by phone remote apps), the package installer and permission controller. Apps come from Obtainium and Aurora Store instead, and the home screen is ltvL. Do this after setting ltvL as home, or the TV has no launcher.

### Sound (Settings → Display & Sound → Audio output)

The sound system is a Hisense AX5140Q soundbar (5.1.4, Dolby Atmos/TrueHD/DTS:X) on **HDMI 3 (eARC)**.

| Setting | Value | Why |
|---|---|---|
| Speakers | Audio system | |
| **eARC mode** | **Auto** | Factory default is Off. With Off, the soundbar runs as plain ARC, so TrueHD is refused, DD+ can be silent and multichannel audio is squeezed to stereo. |
| **TV center speaker mode** | **Off** | Meant for Sony soundbars; the Hisense has its own center channel. |
| Audio system prioritization | On | |
| Sound mode sync | On | |
| A/V sync | Auto | |
| Digital audio out | Auto 1 | |
| Dolby Digital Plus output | Dolby Digital Plus | |
| **Pass through mode** | **Auto** | With Off, a Dolby Digital Plus Atmos stream an app hands over untouched (Jellyfin, music included) plays as silence. |

### Power

- **Power saving: Off** (factory default is High). High caps brightness and cripples HDR and Dolby Vision. Via IP control once section 3 is done:
  ```
  curl -H 'X-Auth-PSK: <PSK>' -X POST http://<TV IP>/sony/system -d '{"method":"setPowerSavingMode","id":1,"params":[{"mode":"off"}],"version":"1.0"}'
  ```

## 3. IP control (needed by section 6)

**(Max)** Settings → Network & Internet → Home network → IP control:
- *Authentication*: **Normal and Pre-Shared Key**
- *Pre-Shared Key*: `<PSK>`
- *Simple IP control*: off

Test from the desktop; `{"result":[],"id":1}` means writes work:
```
curl -H 'X-Auth-PSK: <PSK>' -X POST http://<TV IP>/sony/video -d '{"method":"setPictureQualitySettings","id":1,"params":[{"settings":[{"target":"colorTemperature","value":"expert1"}]}],"version":"1.0"}'
```

## 4. Picture

Picture settings are stored per input; everything below is for the **Apps** input (all apps share it).

| Mode | State |
|---|---|
| Custom | **Factory default**. The everyday mode. |
| Game | Factory default except **Adv. color adjustment → Adv. color temperature: Basic → B-Gain = Min** (blue removed; reach Min by pressing Left until it stops). Used for RetroArch (section 6). |
| Cinema, Standard, Vivid, Graphics, Photo | Factory default, unused. |
| Dolby Vision Dark / Bright / Vivid | Factory default; the TV switches to these by itself for Dolby Vision content. |

Other picture settings: Auto picture mode Off, HDR mode Auto. On this model, white balance is per picture mode, not per colour-temperature preset.

Max's earlier Custom settings (before the reset) are kept on the desktop in `/home/max/app/tv/tv_custom_picture_before_reset.json`: brightness 10, contrast 90, gamma 0, local dimming High, peak luminance High, sharpness 60, Reality Creation Auto, smooth gradation Off, Motionflow Off, CineMotion Off, colour temperature Expert 1.

## 5. Network: Wi-Fi and Proton VPN

### Wi-Fi: the router's 5 GHz radio only

The router broadcasts its network on 2.4, 5 and 6 GHz under one name. The TV sees the 2.4 and 5 GHz radios only (no 6 GHz), and Android 12 neither prefers a band nor leaves a working connection for a faster one: left free, it settles on 2.4 GHz (130 Mbit/s link, short of a 4K remux's ~90 Mbit/s) and Jellyfin pauses to buffer. The saved network is therefore tied to the router's 5 GHz radio, BSSID `<5 GHz BSSID>` (channel 100, 5500 MHz; link about 780 Mbit/s). The TV doesn't move, so that radio is always in range.

1. From the desktop, which has the password in its NetworkManager connection (`<Wi-Fi password>` below; never typed out):
   ```
   adb shell "cmd wifi connect-network <Wi-Fi name> wpa2 '<Wi-Fi password>' -b <5 GHz BSSID> -r none"
   ```
   It updates the saved entry rather than adding one. `-r none` keeps the TV's own MAC address (`28:2e:89:ef:23:ff`), which the router reserves 192.168.2.26 for. Wi-Fi reconnects, so adb drops for a few seconds: `adb connect 192.168.2.26:5555` again.
2. Check: `adb shell cmd wifi status` shows `BSSID: <5 GHz BSSID>` and `Frequency: 5500MHz`; `adb shell dumpsys wifi | grep 'SSID: "<Wi-Fi name>"'` shows the saved entry with `BSSID: <5 GHz BSSID>`.

If the router is replaced, its radios get new BSSIDs and the TV no longer connects. **(Max)** Forget the network and join it again with the remote (Settings → Network & Internet), then pick the new 5 GHz BSSID from `adb shell cmd wifi list-scan-results` and run step 1 with it.

### Proton VPN

The TV runs the **Proton VPN app** as its **always-on VPN**, with lockdown ("block connections without VPN") **on**. Proton has one app for phones and TVs; on a TV it shows the TV interface.

1. Install it from Obtainium (section 1). If GitHub rate-limits the TV (*Too many requests*, common while the TV has no VPN), download the same APK on the desktop and `adb install` it; Obtainium still tracks it.
2. **(Max)** Open Proton VPN on the TV and sign in by scanning its QR code with a phone signed in to Proton (or *Trouble signing in?* for a code to enter on the website). The password is never typed on the TV.
3. In the app: **LAN** → *Allow LAN connections* **on** (it leaves 192.168.2.0/24 out of the tunnel). Connect (a Canadian server).
4. Always-on:
   ```
   adb shell settings put secure always_on_vpn_app ch.protonvpn.android
   adb shell settings put secure always_on_vpn_lockdown 1
   adb shell settings put secure always_on_vpn_lockdown_whitelist org.jellyfin.androidtv
   ```
   Then restart the TV (`adb reboot`, a few seconds after the last command so the setting is saved first; Android reads the list only at startup). On Android 12 the lock blocks every app's traffic outside the tunnel, the LAN included, even with *Allow LAN connections* on: apps on the TV get `Permission denied` connecting to the desktop. The list exempts Jellyfin alone, so it streams from the desktop over the home Wi-Fi rather than out through the internet upload and back through Proton, which can't keep up with 4K remuxes (about 90 Mbit/s on average, more in busy scenes). Jellyfin only talks to the desktop. Every other app stays locked.
5. Check: `adb shell settings get secure always_on_vpn_lockdown_whitelist` still shows `org.jellyfin.androidtv` after the restart; `adb shell ping -c2 github.com` answers; while Jellyfin is open, the desktop's `ss -tn state established '( sport = :8096 )'` lists connections from the TV's address (192.168.2.26).

## 6. RetroArch switches the picture mode (Termux)

While RetroArch has focus, the TV is in **Game**; when another app or the home screen takes focus, it goes back to **Custom**. TV menus, the system UI and the keyboard don't count. A shell script in Termux listens to Android's `input_focus` events and calls the TV's own IP control API on 127.0.0.1. Termux:Boot starts it at every boot.

1. Install Termux and Termux:Boot (section 1), open Termux once and wait for it to finish installing, and open Termux:Boot once.
2. Grant permissions:
   ```
   adb shell pm grant com.termux android.permission.READ_LOGS
   adb shell dumpsys deviceidle whitelist +com.termux
   ```
3. Put the two files below into Termux's home. The GitHub Termux builds are debuggable, so `run-as` works: push each file to `/data/local/tmp/`, then `adb shell run-as com.termux sh -c 'mkdir -p files/home/.termux/boot && cp /data/local/tmp/<file> files/home/<path> && chmod 700 files/home/<path>'`.

   `files/home/retroarch-game-mode.sh` (replace `<PSK>`):
   ```sh
   #!/system/bin/sh
   # Picture mode follows RetroArch: Game while RetroArch has focus, Custom once
   # another app or the home screen takes it. TV menus, the system UI and the
   # on-screen keyboard don't count, so opening them mid-game keeps Game.
   # Uses the TV's own IP control API on 127.0.0.1.

   set_mode() {
     body="{\"method\":\"setPictureQualitySettings\",\"id\":1,\"params\":[{\"settings\":[{\"target\":\"pictureMode\",\"value\":\"$1\"}]}],\"version\":\"1.0\"}"
     (printf 'POST /sony/video HTTP/1.0\r\nHost: 127.0.0.1\r\nX-Auth-PSK: <PSK>\r\nContent-Type: application/json\r\nContent-Length: %d\r\n\r\n%s' "${#body}" "$body"; sleep 1) \
       | /system/bin/toybox nc 127.0.0.1 80 >/dev/null 2>&1
   }

   in_game=0
   since=$(date +'%m-%d %H:%M:%S.000')
   /system/bin/logcat -b events -T "$since" -s input_focus | while read -r line; do
     case "$line" in
       *"Focus entering "*" com.retroarch/"*)
         [ "$in_game" = 0 ] && { set_mode game; in_game=1; } ;;
       *"Focus entering "*" com.sony.dtv."*|*"Focus entering "*" com.android.systemui"*|*"Focus entering "*" com.android.tv.settings"*|*"Focus entering "*"inputmethod"*)
         ;;
       *"Focus entering "*/*)
         [ "$in_game" = 1 ] && { set_mode custom; in_game=0; } ;;
     esac
   done
   ```

   `files/home/.termux/boot/start-retroarch-game-mode`:
   ```sh
   #!/data/data/com.termux/files/usr/bin/sh
   # Started by Termux:Boot at TV startup. Keeps Termux awake, then runs the watcher.
   termux-wake-lock
   exec sh "$HOME/retroarch-game-mode.sh"
   ```
4. Reboot the TV (`adb reboot`) and check: `adb shell ps -A -o PID,USER,ARGS | grep retroarch-game-mode` shows it running as the Termux user. Opening RetroArch should switch to Game, and Home back to Custom. Read the mode with:
   ```
   curl -X POST http://<TV IP>/sony/video -d '{"method":"getPictureQualitySettings","id":1,"params":[{"target":"pictureMode"}],"version":"1.0"}'
   ```

Pitfall: `pkill -f retroarch-game-mode` inside `adb shell '…'` kills the adb shell itself, because the pattern matches its own command line. Kill by PID instead.

## 7. App settings

### Jellyfin (Android TV)

- Server: `http://192.168.2.28:8096/<secret path>`, the desktop over the LAN (section 5: the lock exempts Jellyfin), typed as in section 7, *Clipboard Sync*; user `max` **(Max: password)**.
- Settings → Playback → Advanced playback preferences:

| Setting | Value |
|---|---|
| Max streaming bitrate | 200 Mbit/s |
| Refresh rate switching | Disabled |
| Playback buffer size | Extra large |
| Skip forward length | 10 s |
| HDR formats (HDR10, HDR10+, Dolby Vision 5/7/8) | Auto (device detection) |
| H.264 / H.265 level | Auto |
| **Bitstream Dolby Digital** | **Enable** |
| **Bitstream Dolby Digital Plus** | **Enable** |
| **Bitstream DTS** | **Enable** |
| **Bitstream Dolby TrueHD** | **Enable** |
| Use software codecs | On |
| Direct play PGS subtitles | On |
| Direct play ASS subtitles | Off |
| Burn in subtitles when transcoding | Off |
| Direct stream live TV | On |
| Audio output | Direct |
| Audio night mode | Off |
| **Prefer FFmpeg for audio playback** | **Off** |

Why the bitstream settings are forced: Android on this TV only learns what the soundbar accepts from the old ARC handshake, where Sony's firmware asks about Dolby Digital Plus alone. eARC capabilities never reach apps. On *Auto*, Jellyfin therefore refuses TrueHD/DTS/DD at the start of playback. The server then transcodes, re-encodes 4K video to H.264, burns image subtitles in and loses Dolby Vision. The AX5140Q decodes all four formats, so *Enable* is correct. If the sound system ever changes (TV speakers, Bluetooth headphones), set these back to *Auto*.

Why *Prefer FFmpeg* is off: with it on, the app decodes every Dolby track itself and sends the soundbar 2-channel PCM, so no Atmos and not even 5.1. With it off, Dolby Digital Plus Atmos (E-AC-3 JOC, the Atmos music in `listen#content`) leaves the TV untouched. Check over adb while a track plays: `adb shell dumpsys media.metrics | grep 'event#=create' | tail -1` shows `encoding=AUDIO_FORMAT_E_AC3_JOC` with `flags=AUDIO_OUTPUT_FLAG_DIRECT`. A setting changed during playback takes effect only after the app is restarted (`adb shell am force-stop org.jellyfin.androidtv`).

### mpv (CRT shader)

mpv shows video through a CRT shader: **Philips 27PS55** by Syboxez, based on CRT Guest Advanced HD. It was converted from libretro/slang-shaders (revision `3685eda`) for mpv on OpenGL ES, with curvature lowered (warpX 0.03, warpY 0.04, corner size 0.03). The file is kept next to this one as `tv-mpv-crt.glsl` (1.1 MB, sha256 `20f8abb5…ae5bf5c`, GPL-2.0-or-later; see its header).

1. Open mpv once, so Android creates its media folder, then copy the shader into it:
   ```
   adb push tv-mpv-crt.glsl /sdcard/Android/media/is.xyz.mpv/crt.glsl
   ```
   mpv reads its own `Android/media` folder without any storage permission.
2. mpv → Settings → Advanced → **Edit mpv.conf**, set exactly:
   ```
   vo=gpu
   gpu-context=android
   gpu-api=opengl
   glsl-shader="/storage/emulated/0/Android/media/is.xyz.mpv/crt.glsl"
   ```
   *Use gpu-next* is switched on in the same screen, but `vo=gpu` above takes precedence; the shader was made for `vo=gpu`.
3. `input.conf`: not recorded (Advanced → Edit input.conf, not checked).

### Syncthing-Fork (two folders)


The desktop side is in the `x86-64_setup` repository (`config/app/Syncthing/syncthing_configure.py`; device IDs in its git-ignored `private/secrets/syncthing_devices.json`). **(Max)** In Syncthing-Fork, add the desktop as a device (or accept it), then accept its two folders with these local paths:

| Folder ID | Local path on the TV | Type here |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/0/consume#play#digital#content` (~9.3 GB: games for RetroArch) | receive only |
| `consume#play#digital#app#RetroArch` | `/storage/emulated/0/Android/media/com.retroarch/RetroArch` (RetroArch's whole folder: saves, config, shaders, system) | send & receive |

**Changing a folder's ID** (when the desktop's path moves): over Syncthing-Fork's REST API (adb forward to its `127.0.0.1:8384`; the API key from `config.xml` with `adb root` where there is root, otherwise from an *Export Configuration* deleted right after reading it), re-add the folder's whole configuration (path, type, Trash Can versioning) under the new ID and label, then remove the old one; the files, `.stignore` files and `.stfolder` markers stay where they are. Syncthing-Fork keeps its own copy of the configuration and can write it back over changes made through the API while it runs: restart it afterwards (`am force-stop com.github.catfriend1.syncthingfork`, then open it), or stop it first and edit `config.xml` (root). Removing a folder renames its `.stfolder` marker to `.stfolder.removed-<date>`, which then syncs to every device as an ordinary folder: delete those on the desktop (they hold only a `DO_NOT_DELETE` note).


**Which games come here**: the desktop sends every game it keeps of the library; the content folder's device-local ignore file, `/storage/emulated/0/consume#play#digital#content/.stignore` (Syncthing doesn't sync it; its copy is this repository's `library/tv.stignore`, pushed from there), is an include list of the platforms this device plays at full speed, by their folder names (`!/19711101 Arcade` and so on, then `*`): Arcade, Family Computer, Sega Mark III, Mega Drive, Game Boy, Super Famicom, PC Engine Super CD-ROM², Game Boy Color, Game Boy Advance (not DS (melonDS has no fast mode on 32-bit ARM, and the TV no touchscreen), nor PS2), and, above them, `/19830715 Family Computer/*.fds`: the Famicom Disk System's games, which Mesen's disk emulation holds at 57 fps here whatever the shader (the first matching line wins), and lines that leave arcade games out, each `/19711101 Arcade/<name>`: the computer games on MAME, `spacewar`, `icss` and `oregon` (folders, PC-only: Android's MAME is the arcade-only build); `pong.zip` and `breakout.zip` (MAME draws them from their circuits, and neither holds full speed here); `kinst.zip` (Killer Instinct needs its hard disk, a CHD the library lacks); and those that miss full speed here (*RetroArch*): `starwars.zip` (Star Wars), `tekken.zip` (Tekken) and the 3D boards `vf.zip` (Virtua Fighter), `daytona.zip` (Daytona USA), `ridgerac.zip` (Ridge Racer). The arcade games come from the desktop's own folder (it keeps them, Proton Drive doesn't). A platform added means a line added here, before its games are kept on the desktop.

**Shared RetroArch settings**: the `config` folder is RetroArch's config directory (core options `<Core>/<Core>.opt`, core and game overrides, controller remaps, each platform's shader preset), the same on every device: what was chosen for each platform (native resolution, the shader presets, the no-save-states overrides) is x86-64_setup's `config/app/RetroArch/shared/`, which the desktop writes into this folder at each login. The shader presets (`global.slangp`, the CRT one every home console and arcade uses, and each platform's `<Core>/*.slangp`) are each device's own and not synced (x86-64_setup's `RetroArch.stignore`): the GPUs differ, so each device keeps, platform by platform, the best preset it holds full speed with, measured on it (one game per platform, full speed with no dips: `retroarch.md` §5), and a platform that misses full speed even without a shader doesn't come to it. The ladders, best first: CRT, the Philips 27PS55 settings (`warpX = "0.030000"`, `warpY = "0.040000"`: the curved tube, kept on every rung) on crt-guest-advanced, then its fast and fastest versions, then `crt/zfast-crt-curvature`; Mark III and Mega Drive, `crt/crt-guest-advanced-ntsc` (composite), then the device's CRT one (`#reference "../global.slangp"`); Game Boy `handheld/gameboy` then `handheld/zfast-lcd`; Game Boy Color `handheld/authentic_gbc` then `authentic_gbc_fast`; Game Gear x86-64_setup's (its LCD's slow response and grid) then `handheld/zfast-lcd`. The PCs' are x86-64_setup's `config/app/RetroArch/shared/`; a new device starts from them and steps down where it misses. To measure: `./retroarch-fps.sh <adb serial> <core> "<platform folder>/<game>"` (this repository) starts the game with the presets in place and prints its frame rate from SurfaceFlinger; change a preset over adb (`adb push` into `config/`), measure again. On the TV, RetroArch's own counter instead (tv.md, *RetroArch*). `shaders` holds libretro's slang shaders (from `https://buildbot.libretro.com/assets/frontend/shaders_slang.zip`, unzipped into `shaders/shaders_slang`), which the presets load by a relative path (`../shaders/shaders_slang/...`), so one file works on every device; `system` is the BIOS directory. The main settings file (`retroarch.cfg`: drivers, menu, paths) stays per device. **No save states**: every game is played with its own saves (save points, battery saves, passwords, memory cards). Every core's override, `config/<Core>/<Core>.cfg`, is x86-64_setup's `config/app/RetroArch/no-save-states.cfg`: none is made or loaded, by hand or on its own, rewind is off, and their buttons and menu entries are gone. A core used for the first time gets its copy too (the folder is the core's name, as in `saves/`). This device's `retroarch.cfg` has the same settings (written over adb), so a core without its override has none either.

`/storage/emulated/0/Android/media/com.retroarch/RetroArch/.stignore` (device-local: Syncthing doesn't sync it) is x86-64_setup's `config/app/Syncthing/RetroArch.stignore`, the same on every device: it leaves out what each device has of its own (`playlists`, which name its cores; `logs`, `temp`, `downloads`, `thumbnails`, `screenshots`), the `.nomedia` files, Proton Drive's downloads in progress on the desktop, and any `.stignore`, `.stfolder` or `.stversions` below the top. Put it there before accepting the folder, so that its first scan already leaves those out: `adb push <x86-64_setup>/config/app/Syncthing/RetroArch.stignore /storage/emulated/0/Android/media/com.retroarch/RetroArch/.stignore`. Versioning keeps old copies in the folder's `.stversions`.

RetroArch's folder here is the 32-bit RetroArch's own media folder (`Android/media/com.retroarch/RetroArch`), not `/storage/emulated/0/RetroArch` like on the phones and the tablet.

Settings → Behaviour → **Autostart: on** (start at boot). Without it, Syncthing stays stopped after a TV restart until opened by hand. Keep Syncthing-Fork exempt from battery optimisation (section 2). The desktop's device ID stays the same through a reinstall: x86-64_setup keeps its Syncthing key (`machine_state` in its `config/host/desktop/desktop.toml`).

### Clipboard Sync

The TV runs **Proton VPN** as its always-on VPN with *Block connections without VPN* (no Tailscale), so its internet doesn't depend on the desktop. It reaches the desktop through the internet, except Jellyfin: Jellyfin at `http://192.168.2.28:8096/<secret path>` over the LAN (x86-64_setup's `private/secrets/jellyfin_path`; typed over adb with `input text` into the app's address field; section 5 for why), Syncthing with `tcp://headscale.maximilien.leclei.net:22000` first in the desktop's addresses (set in Syncthing-Fork's Edit Device screen; at home the desktop opens the connection to the TV over the LAN, 192.168.2.26: the lock only blocks connections the TV's apps open), Clipboard Sync at `headscale.maximilien.leclei.net:1765`.

**Clipboard Sync** (`Clipboard Sync/`) shares the clipboard (text, images, files) with the desktop and every other device, as on the S9 (`s9.md`), device name `tv`. Android 12 has no log-access prompt: the `READ_LOGS` grant is enough, nothing to tap after a restart. Set up as on the S9, from this folder (`X=../x86-64_setup`):
```sh
adb install -r "Clipboard Sync/clipboardsync.apk"
adb shell pm grant local.clipboardsync android.permission.READ_LOGS
adb shell am broadcast -f 0x20 -n local.clipboardsync/.ConfigReceiver --es name tv \
    --es hosts headscale.maximilien.leclei.net --ei port 1765 --es key "$(cat $X/secrets/clipboard_push_key)" \
    --es pin "$(openssl x509 -in $X/secrets/clipboard_sync_tls.crt -outform der | sha256sum | cut -d' ' -f1)" \
    --es client "$(cd $X && bash config/clipboard_sync/clipboard_sync_device_cert.sh tv)"
```
Its accessibility service is in the list of section 2.

### ltvL launcher (home screen)

Settings as of 2026-11-28, saved next to this file as `tv-ltvl-backup.json` (ltvL → gear → System → Backup & Restore → *Export Backup*, which writes to `/sdcard/Android/data/com.leanbitlab.ltvL/files/downloads/`). To restore: `adb push tv-ltvl-backup.json /sdcard/Android/data/com.leanbitlab.ltvL/files/downloads/`, then *Import Backup*.

- **Home row** (one section, *TV Apps*, 5 columns): Jellyfin, RetroArch, TiviMate, TizenTube, 爱壹帆. No favourites.
- **Hidden** (Applications → hidden tab): Aurora Store, BRAVIA notifications, Brave, Key Mapper, LTvLauncher, Material Files, Obtainium, Proton VPN, Settings, Sony Tab, Syncthing-Fork, TV, TV Remote, Termux, Termux:Boot, Timers & Clock, mpv. They open from Key Mapper's buttons (below) or Applications.
- **Interface:** theme *Premium*, accent *Purple* (`7C4DFF`), wallpaper *Gradient* (time-based off). Status bar: date and time only (format `MMM d, y`, `hh:mm a`), not hidden automatically. Miscellaneous: app card highlight animation on, click sound on key press on, category titles off, app names below icons off, highlight outline on the home screen kept, app selector transition animation on, *Continue Watching* on the home screen on.
- **System:** *Back button action*: screensaver.
- **Accessibility:** ltvL is the default launcher; *Home Button Fix (Google TV)* off (not needed: Google TV's launcher is removed).

### Key Mapper (remote buttons)

Mappings as of 2026-11-28, saved next to this file as `tv-keymapper.zip` (Key Mapper → ⋮ → *Export all*, which writes to `/sdcard/Download/`). To restore: `adb push tv-keymapper.zip /sdcard/Download/`, then Key Mapper → ⋮ → *Import*. All short presses, any input device, no constraints. Several buttons send the same Android key code (196, "Button 9"); Key Mapper tells them apart by scan code.

| Trigger (Key Mapper's name) | Key code / scan code | Action |
|---|---|---|
| TV Input | 178 / 563 | Toggle Bluetooth |
| Button 11 | 198 / 543 | Open Obtainium |
| Notification | 83 / 646 | Open Android settings |
| Guide | 172 / 362 | Open Proton VPN |
| Button 9 | 196 / 496 | Open TiviMate |
| Button 4 | 191 / 583 | Open Jellyfin |
| Scan code 491 | 196 / 491 | nothing (the button is blocked) |
| Scan code 490 | 196 / 490 | nothing (the button is blocked) |
| Fn+Right Shift | 196 / 485 | Open TizenTube |
| Button Mode | 110 / 317 | Open RetroArch |

### RetroArch

The TV's is the 32-bit `com.retroarch`; `retroarch.md` gives the steps every device's RetroArch goes through, this device's are below.

Its own presets (measured 2026-12-09), the PCs' but one. SurfaceFlinger gives no frame times here, so `retroarch-fps.sh` doesn't work: with RetroArch stopped, set `fps_show = "true"` in its `retroarch.cfg` (`sed -i` over adb), start the game (the `am start` below), wait 35 s, `adb exec-out screencap -p` and read *FPS* in the top right corner (58.5 or more is full speed); set it back to `"false"` after.

| Platform | Preset | fps |
|---|---|---|
| Home consoles, arcade (`global.slangp`) | the Philips 27PS55 CRT, full crt-guest-advanced | 60 |
| Mark III, Mega Drive | `crt/crt-guest-advanced-ntsc` | 60 |
| Game Boy, Game Boy Color, Game Boy Advance | `handheld/gameboy`, `handheld/authentic_gbc`, `handheld/ags001` | 60 |
| Game Gear | `handheld/zfast-lcd`: x86-64_setup's and its `lcd-grid` (and `console-border/gg`) show a black game here after the first second (again on 2026-12-10, running at 60) | 60 |

The Famicom Disk System game (Akumajō Dracula) holds 57 fps whatever the shader (58.75 with none): Mesen's disk emulation, not the GPU; cartridge games hold 60. So the Disk System's games don't come here (*Which games come here*).

The spare power, measured 2026-12-10 (`retroarch.md` §5): uncapped runs don't work here (its Vulkan driver keeps waiting for vsync: stuck at 60), so unlimited fast-forward instead, which measures the emulation, not the shader (a shader costs the same every frame, and the TV holds every look above at 60). The chip is a MediaTek MT5895 (4 cores, Mali-G52), on a 32-bit Android; RetroArch draws at 1920x1080. Full speed with no dips is 25% above the game's own rate (75 fps for a 60 Hz game):

| Platform | fps fast-forwarded |
|---|---|
| Mark III, Mega Drive, Game Gear, Game Boy Advance | 214–682 |
| Super Famicom | 160–392 |
| Game Boy, Game Boy Color | 132–147 |
| Famicom | 71–75: about 20% spare, accepted |
| Arcade | mostly 83–426; Star Wars 45 (needs 51: MAME runs it at 41.0 Hz), Tekken 57, Soul Calibur 25 |

The heavy arcade boards, capped for 5 min: Virtua Fighter never gave a reading, Daytona USA 14, Ridge Racer 25, Pong 33, Breakout 12. Those that miss stay off the TV (*Which games come here*); Soul Calibur, measured from the earlier arcade list, isn't among the games the desktop keeps.

A game starts over adb with `am start -n com.retroarch/com.retroarch.browser.retroactivity.RetroActivityFuture -e ROM <game> -e LIBRETRO /data/user/0/com.retroarch/cores/<core>_libretro_android.so` (no `CONFIGFILE`); the first 20 s or so are black while it loads.

Config: `/sdcard/Android/data/com.retroarch/files/retroarch.cfg`. Set in it (Settings menus): video driver `vulkan`, menu `ozone`, *Swap OK/Cancel* on, Down + Select opens the menu and Start + Select quits, at once (`input_menu_toggle_gamepad_combo = 9`, `input_quit_gamepad_combo = 4`, `quit_press_twice = false`: `retroarch.md` §4), no save states (*Shared RetroArch settings*), saves sorted into per-core folders, `aspect_ratio_index = 22`, audio `aaudio`, shaders on; core updater on the nightly `armeabi-v7a` buildbot. Shader directory `video_shader_dir = "/storage/emulated/0/Android/media/com.retroarch/RetroArch/shaders"` (the synced folder, set 2026-11-29). Global shader preset `config/global.slangp` (synced, section *Syncthing-Fork*): *crt-guest-philips-27ps55-syboxez*, warpX 0.03, warpY 0.04, the same look as mpv. Core options for MAME and Mesen are in the synced `config` folder too.

Cores (Online Updater → Core Downloader; over adb its menu takes taps, not key presses, and the downloader's *Search* takes `input text`): one per platform this TV takes: Mesen (Family Computer), Gearsystem (Mark III, Game Gear), Genesis Plus GX (Mega Drive), Snes9x (Super Famicom), SameBoy (Game Boy, Game Boy Color), mGBA (Game Boy Advance), Beetle PCE Fast (PC Engine CD; its BIOS, `syscard3.pce`, put in `system/` over adb), SwanStation (PlayStation), MAME (Arcade), and no other. The TV's Android is 32-bit only (no `arm64-v8a`, a 32-bit zygote), so its cores are the buildbot's `armeabi-v7a` builds: there is no Azahar (3DS) for it, and its Dolphin is the last 32-bit build (2026-08-18), older than the other devices'. The other cores are built from the same commits as the 64-bit devices' and the computers' (x86-64_setup downloads its cores from the same buildbot, `step/hd_retroarch_cores.py`), so save states load across them; Online Updater → *Update Installed Cores* after the computers rebuild keeps them on the same night's builds.

### KDE Connect (removed)

No KDE Connect: Clipboard Sync (above) replaces its clipboard sharing.

### Not captured here

- **TiviMate:** playlists and EPG sources.
- **Logins:** Jellyfin, Brave, TizenTube and the others.

## 8. Related settings outside the TV

- The desktop runs the Jellyfin server and keeps its Wi-Fi power saving off. Power saving added up to 100 ms per packet and made the Jellyfin home screen slow on the TV. Both are in the `x86-64_setup` repository.
- Jellyfin on the desktop must list the Wi-Fi address among its interfaces (it does once it starts after Wi-Fi is up).

**PC Engine CD (2026-12-10)**: Dracula X runs at 60.3–60.5 with the full Philips CRT (Beetle PCE Fast). A CD game starts on the System Card's screen: Start when it shows *PUSH RUN BUTTON*, about a minute in. Its track names are mapped in its `.cue` by the desktop's Syncthing view (x86-64_setup's `colon_view.py`): before that, the System Card found no game on the disc and opened its CD player.

**PlayStation (2026-12-10)**: not played here. SwanStation runs it, but no CRT look a TV-sized screen deserves holds: the full Philips CRT halves R4's intro movie to 29, the fastest one crackles, and zfast (which holds, 60.3) is a small-screen look only. Beetle PSX, the core once tried, was too heavy for its four 1.8 GHz cores.

**Nintendo 64 (2026-12-10)**: not played here. Mupen64Plus-Next (GLES3 build) runs it in RetroArch's OpenGL driver
(the core needs OpenGL; RetroArch for Android has no glcore, so the look must be a GLSL one, `retroarch/shaders_glsl/`):
Donkey Kong 64 crackles with the Philips look's GLSL versions (the full one 15 fps, the fastest one 28.7, below the
game's own 30), and holds only with zfast, a small-screen look. The Dreamcast, heavier, stays off too (Flycast holds
Skies of Arcadia's 30 only with zfast, and in Vulkan the TV shows its picture black).
**Only faithful looks (2026-12-10)**: a platform is played here only with its real look or that look's fast version
(the Philips CRT's fastest, `authentic_gbc_fast`), never with a generic stand-in (the zfast family). The Game Gear
held only with `handheld/zfast-lcd` here (its own LCD look shows a black game): it left this device, its games deleted.

**Game Boy Advance (2026-12-11)**: `handheld/ags001` shows the game on the screen (Mario Kart: Super Circuit, checked by eye), at full speed.
