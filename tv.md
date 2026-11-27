# TV: setup map

Snapshot taken 2026-11-25 over adb; VPN switched from WireGuard to the Proton VPN app on 2026-11-26. Sony BRAVIA XR-65X90L (model `BRAVIA_VH22`), Google TV on Android 12, build `STT2.230505.001.S136`, security patch 2026-05-01. 32-bit ARM (`armeabi-v7a`).

Use it to put the TV back after a factory reset. An agent with adb access to the TV can do almost everything below; steps that need the remote or a secret are marked **(Max)**.

Secrets are not in this file (this repository is public):
- the Proton account password: Max signs in by QR code (section 5);
- the IP control pre-shared key: Max knows it; written `<PSK>` below.

## 0. Get adb access

1. **(Max)** Settings → System → About → press *Build* 7 times to unlock Developer options. Then in Developer options, turn on *USB debugging* and *Network debugging* (adb over TCP port 5555).
2. From the desktop: `adb connect <TV IP>:5555`. **(Max)** On the TV, accept *Allow USB debugging?* with *Always allow from this computer* ticked.
3. Leave Developer options on: the RetroArch automation (section 6) relies on adb-granted permissions.

## 1. Apps

Install Obtainium first (manual APK from its GitHub releases). Then import `tv-obtainium.json` (next to this file, exported from the TV's Obtainium on 2026-11-26): Obtainium → Settings → Import. That re-adds every Obtainium app below with its exact source; install each from Obtainium. Pick the `armeabi-v7a` APK whenever a release offers several.

| App | Package | Version (2026-11-25) | Source |
|---|---|---|---|
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | https://github.com/ImranR98/Obtainium (manual APK the first time, then tracks itself) |
| Aurora Store | `com.aurora.store` | 4.8.4 | Obtainium: https://auroraoss.com/api/files. Kept to update **Android System WebView** (`com.google.android.webview`): the TV has no Google Play, and Aurora installed and updates it (158.0.8127.92 on 2026-11-26) |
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

Obtainium refuses Android backups, so the export file is the only copy of its list: after adding or removing an Obtainium app on the TV, export again (Obtainium → Settings → Export, saved to `Download/Obtainium/`) and replace `tv-obtainium.json`.

## 2. System settings

### Home screen and accessibility

- **Default home app:** ltvL (`com.leanbitlab.ltvL/.MainActivity`). Set it when Android asks after pressing Home, or in Settings → Apps → Default apps.
- **Accessibility services on** (Settings → System → Accessibility): ltvL (*LauncherAccessibilityService*), Key Mapper, Clip Send. Via adb:
  ```
  adb shell settings put secure enabled_accessibility_services com.leanbitlab.ltvL/com.leanbitlab.ltvL.LauncherAccessibilityService:io.github.sds100.keymapper/io.github.sds100.keymapper.system.accessibility.MyAccessibilityService:local.clipsend/local.clipsend.ClipService
  adb shell settings put secure accessibility_enabled 1
  ```
- **Exempt from battery optimisation:** Termux, Key Mapper, Syncthing-Fork:
  ```
  adb shell dumpsys deviceidle whitelist +com.termux
  adb shell dumpsys deviceidle whitelist +io.github.sds100.keymapper
  adb shell dumpsys deviceidle whitelist +com.github.catfriend1.syncthingfork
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

Note: this removes Google entirely (Play Store, Play services, Google TV launcher, YouTube, Assistant). Apps come from Obtainium and Aurora Store instead, and the home screen is ltvL. Do this after setting ltvL as home, or the TV has no launcher.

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
| Pass through mode | Off | |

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
| Custom | **Factory default** (reset 2026-11-25). The everyday mode. |
| Game | Factory default except **Adv. color adjustment → Adv. color temperature: Basic → B-Gain = Min** (blue removed; reach Min by pressing Left until it stops). Used for RetroArch (section 6). |
| Cinema, Standard, Vivid, Graphics, Photo | Factory default, unused. |
| Dolby Vision Dark / Bright / Vivid | Factory default; the TV switches to these by itself for Dolby Vision content. |

Other picture settings: Auto picture mode Off, HDR mode Auto. On this model, white balance is per picture mode, not per colour-temperature preset.

Max's earlier Custom settings (before the reset) are kept on the desktop in `/home/max/app/tv/tv_custom_picture_before_reset.json`: brightness 10, contrast 90, gamma 0, local dimming High, peak luminance High, sharpness 60, Reality Creation Auto, smooth gradation Off, Motionflow Off, CineMotion Off, colour temperature Expert 1.

## 5. Network: Proton VPN

The TV runs the **Proton VPN app** as its **always-on VPN** (lockdown/"block connections without VPN" **off**). Proton has one app for phones and TVs; on a TV it shows the TV interface.

1. Install it from Obtainium (section 1). If GitHub rate-limits the TV (*Too many requests*, common while the TV has no VPN), download the same APK on the desktop and `adb install` it; Obtainium still tracks it.
2. **(Max)** Open Proton VPN on the TV and sign in by scanning its QR code with a phone signed in to Proton (or *Trouble signing in?* for a code to enter on the website). The password is never typed on the TV.
3. In the app: **LAN** → *Allow LAN connections* **on** (otherwise the TV can't reach the desktop: Jellyfin, Syncthing). Connect (a Canadian server).
4. Always-on:
   ```
   adb shell settings put secure always_on_vpn_app ch.protonvpn.android
   adb shell settings put secure always_on_vpn_lockdown 0
   ```
5. Check from the TV: `adb shell ping -c2 <desktop IP>` and `adb shell ping -c2 github.com` both answer; Jellyfin answers: `adb shell '(printf "GET /System/Info/Public HTTP/1.0\r\n\r\n"; sleep 3) | toybox nc <desktop IP> 8096 | head -1'` shows `HTTP/1.1 200 OK`.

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

- Server: the desktop, `http://<desktop IP>:8096`, user `max` **(Max: password)**.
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
| Prefer FFmpeg for audio playback | Off |

Why the bitstream settings are forced: Android on this TV only learns what the soundbar accepts from the old ARC handshake, where Sony's firmware asks about Dolby Digital Plus alone. eARC capabilities never reach apps. On *Auto*, Jellyfin therefore refuses TrueHD/DTS/DD at the start of playback. The server then transcodes, re-encodes 4K video to H.264, burns image subtitles in and loses Dolby Vision. The AX5140Q decodes all four formats, so *Enable* is correct. If the sound system ever changes (TV speakers, Bluetooth headphones), set these back to *Auto*.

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
3. `input.conf`: not recorded (Advanced → Edit input.conf, not checked on 2026-11-25).

### Syncthing-Fork (four folders)

The desktop side is in the `x86-64_setup` repository (`config/syncthing/syncthing_configure.py`; device IDs in its git-ignored `secrets/syncthing_devices.json`). **(Max)** In Syncthing-Fork, add the desktop as a device (or accept it), then accept its four folders with these local paths (read from the app on 2026-11-26, all *Up to Date*):

| Folder ID | Local path on the TV | Type here |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/0/consume#play#digital#content` (~9.3 GB: games for RetroArch) | receive only |
| `consume#play#digital#self#RetroArch#saves` | `/storage/emulated/0/Android/media/com.retroarch/RetroArch/saves` | send & receive |
| `consume#play#digital#self#RetroArch#states` | `/storage/emulated/0/Android/media/com.retroarch/RetroArch/states` | send & receive |
| `Syncthing` | `/storage/emulated/0/Syncthing` | send & receive |

The `Syncthing` folder moves files between all devices (the desktop's end is `~/cloud/Proton Drive/Syncthing`; the computers get it through Proton Drive). Added 2026-11-26 with *Add folder* (ID and label `Syncthing`, shared with desktop).

Saves and states sit in the 32-bit RetroArch's own media folder (`Android/media/com.retroarch/…`), not in `/storage/emulated/0/RetroArch` like on the phones and the tablet.

Settings → Behaviour → **Autostart: on** (start at boot). It was off until 2026-11-26, so after a TV restart Syncthing stayed stopped until opened by hand. Keep Syncthing-Fork exempt from battery optimisation (section 2). If the desktop was reinstalled, its device ID is new.

### Tailscale and Clip Send (2026-11-27)

The TV is on the desktop's tailnet as **`tv`** (`100.64.0.17`, `tag:limited`): Tailscale (the same APK as the phones, from the Pixel) is the always-on VPN with *Block connections without VPN*, the desktop as exit node, so its internet leaves through the desktop's Proton VPN. Set over adb (`settings put secure always_on_vpn_app com.tailscale.ipn`, `always_on_vpn_lockdown 1`, `appops set com.tailscale.ipn ACTIVATE_VPN allow`, then a restart); the login (Settings → Accounts → ⋮ → *Use an alternate server* → `https://headscale.maximilien.leclei.net:8443`) shows a QR code, whose link is in `adb logcat` (`/register/hskey-authreq-…`) for `sudo headscale auth register`. Tailscale reaches the desktop directly over the home Wi-Fi.

The lockdown blocks the home network, so everything reaches the desktop at its tailnet address: Jellyfin's server is `http://100.64.0.1:8096` (picked from *Discovered servers*, which kept the login), and the desktop dials the TV's Syncthing at `tcp://100.64.0.17:22000` (`TAILNET` in x86-64_setup's `config/syncthing/syncthing_configure.py`).

**Clip Send** (`clipsend/`) shares the clipboard (text, images, files) with the desktop and every other device, as on the S9 (`s9.md`), device name `tv`. Android 12 has no log-access prompt: the `READ_LOGS` grant is enough, nothing to tap after a restart.

### KDE Connect (removed)

KDE Connect was removed on 2026-11-27: Clip Send (above) replaces its clipboard sharing.

### Not captured here

- **Key Mapper** remappings: export them from Key Mapper (Backup) and keep the file next to this one.
- **TiviMate:** playlists and EPG sources.
- **Logins:** Jellyfin, Brave, TizenTube and the others.

## 8. Related settings outside the TV

- The desktop runs the Jellyfin server and keeps its Wi-Fi power saving off. Power saving added up to 100 ms per packet and made the Jellyfin home screen slow on the TV. Both are in the `x86-64_setup` repository.
- Jellyfin on the desktop must list the Wi-Fi address among its interfaces (it does once it starts after Wi-Fi is up).
