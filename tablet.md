# Galaxy Tab S9+: setup map

Snapshot taken 2026-11-26 over adb (USB). Samsung Galaxy Tab S9+ Wi-Fi (SM-X810, `gts9pwifi`, region EUX) on **stock One UI 8.5** (Android 16, build `X810XXS6EZI2`), security patch 2026-09-05. Bootloader locked, verified boot green, Knox intact (warranty bit 0). Single user, no root. Google is removed entirely (Play Store, Play services, Google apps; see section 2). 64-bit ARM (`arm64-v8a`).

Use it to put the tablet back after a factory reset. Steps that need the screen are marked **(Max)**.

## 0. Get adb access

**(Max)** Settings → About tablet → Software information → tap *Build number* 7 times. In Developer options turn on *USB debugging*, plug into the desktop and accept *Allow USB debugging?* with *Always allow* ticked.

## 1. Apps

Install Obtainium first (manual APK from https://github.com/ImranR98/Obtainium), then import `android-nolock-portable-obtainium.json` (next to this file; one list shared by the S9, S10 and tablet, which run the same 11 Obtainium apps with the same settings; TiviMate is not in it): Obtainium → Settings → Import/export → *Obtainium import*, and install each app from Obtainium. Jellyfin asks which APK: pick `libre-release`; Proton VPN: `production-vanilla-direct-release`. Pick the `arm64-v8a` APK when a release offers several.

| App | Package | Version (2026-11-26) | Source |
|---|---|---|---|
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK the first time (https://github.com/ImranR98/Obtainium), then tracks itself |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium: https://github.com/ProtonVPN/android-app |
| Brave | `com.brave.browser` | 1.100.58 (1.100.59 offered) | Obtainium: https://github.com/brave/brave-browser |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium: https://github.com/heliborg/heliboard (APK `HeliBoard_<version>-release.apk`); the only keyboard |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium: https://github.com/tailscale/tailscale-android |
| Jellyfin (mobile) | `org.jellyfin.mobile` | 2.7.3 | Obtainium: https://github.com/jellyfin/jellyfin-android |
| mpv | `is.xyz.mpv` | 2026-09-17-release | Obtainium: https://github.com/mpv-android/mpv-android |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | Obtainium: https://f-droid.org/en/packages/org.kde.kdeconnect_tp |
| RetroArch (AArch64) | `com.retroarch.aarch64` | 1.22.2_GIT | Obtainium: https://buildbot.libretro.com/stable/ |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium: https://github.com/researchxxl/syncthing-android |
| PipePipe (YouTube without ads, SponsorBlock built in) | `InfinityLoop1309.NewPipeEnhanced` | 5.6.0 | Obtainium: https://github.com/InfinityLoop1308/PipePipe (APK filter `arm64-v8a`; betas are GitHub pre-releases, which Obtainium skips) |
| TiviMate | `ar.tvplayer.tv` | 5.3.3 | manual APK; enabled again on 2026-11-26 (Settings → Apps → TiviMate → Enable: adb may not change Samsung's *disabled until used* state) |

On 2026-11-26 the tablet was aligned with the S9 and S10: Proton Mail, Calendar, Drive, Pass and Meet, Signal, Aurora Store and Rain were removed (HeliBoard was reinstalled, with default settings). Its WebView is Samsung's own (`com.google.android.webview`, no installer) and updates with One UI, not through Aurora.

Samsung also installed three language packs itself (Bixby on-device English and French, English↔French translation); nothing to do for them.

After adding, removing or changing an Obtainium app, do it on all three (S9, S10, tablet) — or change it on one, export, and import the export on the other two — then replace `android-nolock-portable-obtainium.json` with the export (Obtainium → Settings → Import/export → *Obtainium export*).

Artemis was removed on 2026-11-26 (it could control the desktop through Apollo, and this device has no screen lock); the Headscale rules no longer let this device reach Apollo.

## 2. Removed and disabled system apps (bloat)

Removed with `pm uninstall --user 0` (84 packages): all of Google (Play Store, Play services, Chrome, Gmail, Maps, YouTube, Gemini, Assistant, Messages, Meet…), Microsoft (OneDrive, Link to Windows), Samsung Cloud/Account/Pass, Bixby, Secure Folder, Smart Switch, AR Emoji, Routines, Kids and Parental care, and others. They stay in the system image, so a reset or a One UI update can bring them back; re-run this.

```sh
for p in \
  com.android.bips \
  com.android.chrome \
  com.android.dreams.basic \
  com.android.dreams.phototable \
  com.android.egg \
  com.android.hotwordenrollment.okgoogle \
  com.android.hotwordenrollment.xgoogle \
  com.android.htmlviewer \
  com.android.printspooler \
  com.android.traceur \
  com.android.vending \
  com.google.android.apps.accessibility.voiceaccess \
  com.google.android.apps.aiwallpapers \
  com.google.android.apps.bard \
  com.google.android.apps.carrier.carrierwifi \
  com.google.android.apps.maps \
  com.google.android.apps.messaging \
  com.google.android.apps.restore \
  com.google.android.apps.setupwizard.searchselector \
  com.google.android.apps.tachyon \
  com.google.android.apps.turbo \
  com.google.android.as \
  com.google.android.as.oss \
  com.google.android.configupdater \
  com.google.android.feedback \
  com.google.android.gm \
  com.google.android.gms \
  com.google.android.gms.location.history \
  com.google.android.gms.supervision \
  com.google.android.googlequicksearchbox \
  com.google.android.gsf \
  com.google.android.onetimeinitializer \
  com.google.android.partnersetup \
  com.google.android.printservice.recommendation \
  com.google.android.setupwizard \
  com.google.android.syncadapters.calendar \
  com.google.android.tts \
  com.google.android.verifier \
  com.google.android.youtube \
  com.google.ar.core \
  com.google.audio.hearing.visualization.accessibility.scribe \
  com.google.mainline.telemetry \
  com.hiya.star \
  com.microsoft.appmanager \
  com.microsoft.skydrive \
  com.mygalaxy.service \
  com.samsung.android.app.dressroom \
  com.samsung.android.app.parentalcare \
  com.samsung.android.app.routines \
  com.samsung.android.app.sharelive \
  com.samsung.android.app.watchmanagerstub \
  com.samsung.android.aremoji \
  com.samsung.android.aremojieditor \
  com.samsung.android.aware.service \
  com.samsung.android.beaconmanager \
  com.samsung.android.bixby.agent \
  com.samsung.android.bixby.wakeup \
  com.samsung.android.callassistant \
  com.samsung.android.dqagent \
  com.samsung.android.dynamiclock \
  com.samsung.android.easysetup \
  com.samsung.android.fast \
  com.samsung.android.forest \
  com.samsung.android.kidsinstaller \
  com.samsung.android.mdx \
  com.samsung.android.mdx.kit \
  com.samsung.android.mobileservice \
  com.samsung.android.rubin.app \
  com.samsung.android.samsungpass \
  com.samsung.android.samsungpassautofill \
  com.samsung.android.scloud \
  com.samsung.android.service.peoplestripe \
  com.samsung.android.service.tagservice \
  com.samsung.android.smartsuggestions \
  com.samsung.android.smartswitchassistant \
  com.samsung.android.stickercenter \
  com.samsung.android.visionintelligence \
  com.samsung.android.visual.cloudcore \
  com.samsung.knox.securefolder \
  com.samsung.storyservice \
  com.sec.android.diagmonagent \
  com.sec.android.easyMover \
  com.sec.android.easyMover.Agent \
  com.sec.android.mimage.avatarstickers \
; do adb shell pm uninstall --user 0 "$p"; done
```

Disabled with `pm disable-user --user 0` (7 packages; includes Samsung's Camera, Messages and Keyboard):

```sh
for p in \
  com.samsung.android.honeyboard \
  com.samsung.android.knox.zt.framework \
  com.samsung.android.messaging \
  com.sec.android.app.camera \
  com.sec.android.app.vepreload \
  com.sec.android.daemonapp \
  com.sec.android.emergencylauncher \
; do adb shell pm disable-user --user 0 "$p"; done
```

Removing Google before setup finishes can break the setup wizard: finish setup first (skip the Google account), then run these. To bring one back: `adb shell cmd package install-existing <package>` (removed) or `adb shell pm enable <package>` (disabled).

## 3. Settings

| Setting | Value |
|---|---|
| Home app | One UI Home (`com.sec.android.app.launcher`) |
| Keyboard | **HeliBoard** (`helium314.keyboard/.latin.LatinIME`), the only one enabled; the built-in Samsung Keyboard (`com.samsung.android.honeyboard`) is disabled (section 2). `adb shell ime set helium314.keyboard/.latin.LatinIME` |
| Always-on VPN | **Tailscale**, *Block connections without VPN* on, desktop as exit node; **Proton VPN** app as the fallback when the desktop is off |
| Screen lock | Swipe (no PIN or password, since 2026-11-26): storage unlocks at boot, so Tailscale is up right after a restart. Anyone holding the tablet can use it, including KDE Connect (clipboard only); Artemis was removed for this reason |
| Screen timeout | 30 seconds |
| Adaptive brightness | Off |
| Auto-rotate | On |
| Developer options / USB debugging | On |
| Battery optimisation exemptions | Jellyfin, Syncthing-Fork, KDE Connect |

```sh
for p in org.jellyfin.mobile com.github.catfriend1.syncthingfork org.kde.kdeconnect_tp; do adb shell dumpsys deviceidle whitelist +$p; done
```

## 4. App setup

### Syncthing-Fork (four folders)

The desktop side is in the `x86-64_setup` repository (`config/syncthing/syncthing_configure.py`, device IDs in its git-ignored `secrets/syncthing_devices.json`). **(Max)** In Syncthing-Fork, add the desktop as a device (or accept it), then accept the four folders it shares, with these local paths:

| Folder ID | Local path | Type here |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/0/consume#play#digital#content` (~9.3 GB of games) | receive only |
| `consume#play#digital#self#RetroArch#saves` | `/storage/emulated/0/RetroArch/saves` | send & receive |
| `consume#play#digital#self#RetroArch#states` | `/storage/emulated/0/RetroArch/states` | send & receive |
| `Syncthing` | `/storage/emulated/0/Syncthing` | send & receive |

The `Syncthing` folder moves files between all devices: drop a file in on one, it appears on the others (the desktop's end is `~/cloud/Proton Drive/Syncthing`, so the computers get it through Proton Drive). Added 2026-11-26; on a phone with root it can be accepted through Syncthing-Fork's local API, otherwise add it in the app (this tablet has no root): *Add folder*, label and ID `Syncthing`, directory `/storage/emulated/0/Syncthing` (the *Advanced Directory Selection* button next to Directory), share with `desktop`. Checked both ways on the tablet on 2026-11-26.

If the desktop was reinstalled, its device ID is new: replace it here.

In Syncthing-Fork → Settings → Behaviour, turn **Autostart** on so it starts at boot (it was off on the TV, where Syncthing then stayed stopped after every restart).

### RetroArch

Its folder is `/storage/emulated/0/RetroArch`. Saves and states come back through Syncthing; the rest (config, playlists, cheats) does not. Grant it *Files and media* access.

## 5. Not captured here

- Logins: Proton VPN, Tailscale (Headscale), Jellyfin, Brave.
- RetroArch config and playlists (`/storage/emulated/0/RetroArch/config`, `playlists`).
- Samsung settings beyond the table above (display mode, S Pen, edge panels…).

### adb without a cable

Samsung's own system (user build): no rooted debugging, so no permanent fixed port.

1. With the cable once: `adb tcpip 5555`. Until the next restart: `adb connect 192.168.2.145:5555` at home, `100.64.0.7:5555` over the tailnet from anywhere.
2. After a restart: tap the **Wireless debugging** tile in quick settings (Developer options → *Quick settings developer tiles* → Wireless debugging; home Wi-Fi is "always allowed"), find the port with `adb mdns services`, `adb connect IP:PORT`, then `adb tcpip 5555` again.

### Tailscale (Headscale tailnet, desktop as exit node)

The phone is on the tailnet of the desktop's own Headscale server, and uses the desktop as **exit node**: its internet traffic goes through the tailnet to the desktop and leaves through the desktop's Proton VPN (whose kill switch then also covers the phone). Syncthing is direct over the tailnet, at home or away.

1. **(Max)** Tailscale app → log out of anything else → on the login screen, menu → **Use an alternate server** → `https://headscale.maximilien.leclei.net:8443` → **Log in**. The browser shows `headscale auth register --auth-id hskey-authreq-… --user USERNAME`.
2. On the desktop: `sudo headscale auth register --auth-id <that id> --user max`, then `sudo headscale nodes rename -i <id> tablet` if it registered under another name (`sudo headscale nodes list`).
3. Tailscale app → **Exit node** → **desktop**. *Allow LAN access*: off.
4. Check: `adb shell curl -s https://api.ipify.org` shows the desktop's Proton VPN address, not the home one.

Only one VPN runs at a time on Android, so Tailscale replaces the Proton VPN app as the active VPN. Tailscale is the always-on VPN with *Block connections without VPN* on: nothing leaves outside the VPN, even right after a restart.

**When the desktop is off**, the tablet has no internet through the exit node. To fall back to Proton VPN: Settings → Connections → More connection settings → VPN → Tailscale (gear) → turn off *Always-on VPN* and *Block connections without VPN* → open Proton VPN and connect. Undo the same way when the desktop is back. Wi-Fi with a login page (hotels, airports) also needs lockdown off for the login.

The tailnet address is fixed by Headscale (100.64.0.7); the desktop's Syncthing dials it first (`TAILNET` in `config/syncthing/syncthing_configure.py` of `x86-64_setup`).

Tag it on the desktop: `sudo headscale nodes tag -i <id> -t tag:limited` (only the desktop's Syncthing, Jellyfin, KDE Connect and the exit node).

Syncthing-Fork → desktop device → **Addresses**: `tcp://100.64.0.1:22000, tcp://192.168.2.12:22000, dynamic`.

### mpv (CRT shader)

Same as the TV (`tv.md`, section 7): the **Philips 27PS55** CRT shader, file `tv-mpv-crt.glsl` next to this one (sha256 `20f8abb5…ae5bf5c`).

1. Open mpv once, then: `adb push tv-mpv-crt.glsl /sdcard/Android/media/is.xyz.mpv/crt.glsl`
2. mpv → Settings → Advanced → **Edit mpv.conf**, exactly:
   ```
   vo=gpu
   gpu-context=android
   gpu-api=opengl
   glsl-shader="/storage/emulated/0/Android/media/is.xyz.mpv/crt.glsl"
   ```
   (Set this way on the tablet before 2026-11-26; only the shader file was missing.)

### HeliBoard (settings)

Same settings on the S9, S10 and tablet (2026-11-26); everything else at HeliBoard's defaults:

- Languages: **English (Canada)** and **French (Canada)**.
- Emoji key: on. Language switch key: on.
- Gesture typing: floating preview text off; the gesture-data promotion dialog dismissed for good.
- Key sound and vibration: defaults.
- Gesture typing uses Google's closed library `libjni_latinimegoogle.so` (arm64, SHA-256 `b1049983e6ac5cfc6d1c66e38959751044fad213dff0637a6cf1d2a2703e754f`): **(Max)** HeliBoard → Settings → Gesture Typing → load library → pick it from Download. It is not open source and not stored here.

To copy them to another device: HeliBoard → Settings → Advanced → *Backup and restore* → Backup on a configured device, then Restore on the new one. The backup also holds HeliBoard's **clipboard history**: empty its `CLIPBOARD` table (`heliboard.db` inside the zip) before restoring it elsewhere.

### Clip Send (clipboard: text, images, files; replaces KDE Connect's)

Clip Send (`clipsend/`, built here) shares the clipboard with the desktop and every other device through the desktop's hub, as on the Pixel (`phone.md`, *Clipboard: Clip Send*); KDE Connect's clipboard is off for this device on the desktop. Device name `tablet`, its Headscale node: deleting the node revokes it. Set up over adb on 2026-11-27:
```sh
adb install -r clipsend/clipsend.apk
adb shell pm grant local.clipsend android.permission.READ_LOGS
adb shell pm grant local.clipsend android.permission.POST_NOTIFICATIONS
adb shell am broadcast -f 0x20 -n local.clipsend/.ConfigReceiver --es name tablet \
    --es hosts headscale.maximilien.leclei.net,100.64.0.1 --ei port 1765 --es key <key> --es pin <pin> \
    --es client "$(cd ../x86-64_setup && config/clipsend/clipsend_device_cert.sh tablet)"
adb shell settings put secure enabled_accessibility_services <existing>:local.clipsend/local.clipsend.ClipService
adb shell settings put secure accessibility_enabled 1
```
**After each restart, tap *Allow one-time access*** on the log-access prompt (this device's own copies are noticed through the log). Copy a file from an app: Share → *Copy everywhere*; attach a copied one: the file picker's **Clip Send**.

### KDE Connect (clipboard only; paired with the desktop)

```sh
adb shell pm grant org.kde.kdeconnect_tp android.permission.POST_NOTIFICATIONS
adb shell dumpsys deviceidle whitelist +org.kde.kdeconnect_tp
# Automatic phone → desktop clipboard (Android 10+ blocks background clipboard reads;
# with log access KDE Connect notices copies). Android 13+ only offers *Allow one-time access*:
# the prompt comes back whenever KDE Connect's process restarts (reboot, app update).
adb shell pm grant org.kde.kdeconnect_tp android.permission.READ_LOGS
adb shell appops set org.kde.kdeconnect_tp SYSTEM_ALERT_WINDOW allow
```

1. KDE Connect → *Pair new device* → ⋮ → *Add devices by IP* → `100.64.0.1` (the desktop's tailnet address, so it is found away from home too).
2. Tap **desktop** → *Request pairing* (on the home Wi-Fi the desktop appears without step 1); accept on the desktop (`kdeconnect-cli -d <id> --pair`, ids from `kdeconnect-cli -l`).

The Headscale access rules allow the desktop's KDE Connect ports (1714–1764) for this phone.

On the desktop, KDE Connect accepts only the **clipboard** from this device; all its other plugins are off for it (no file sharing, remote input, commands, notifications, media control or file browsing), because the device has no screen lock. Set on the desktop per device: `busctl --user call org.kde.kdeconnect /modules/kdeconnect/devices/<id> org.kde.kdeconnect.device setPluginEnabled sb <plugin> false`, for every plugin except `kdeconnect_clipboard`; saved in `~/app/KDEConnect/.config/kdeconnect/<id>/config`.

