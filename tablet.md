# Galaxy Tab S9+: setup map

Snapshot taken 2026-11-26 over adb (USB). Samsung Galaxy Tab S9+ Wi-Fi (SM-X810, `gts9pwifi`, region EUX) on **stock One UI 8.5** (Android 16, build `X810XXS6EZI2`), security patch 2026-09-05. Bootloader locked, verified boot green, Knox intact (warranty bit 0). Single user, no root. Google is removed entirely (Play Store, Play services, Google apps; see section 2). 64-bit ARM (`arm64-v8a`).

Use it to put the tablet back after a factory reset. Steps that need the screen are marked **(Max)**.

## 0. Get adb access

**(Max)** Settings → About tablet → Software information → tap *Build number* 7 times. In Developer options turn on *USB debugging*, plug into the desktop and accept *Allow USB debugging?* with *Always allow* ticked.

## 1. Apps

Install Obtainium first (manual APK from https://github.com/ImranR98/Obtainium), then import `s9-s10-tablet-obtainium.json` (next to this file; one list shared by the S9, S10 and tablet, which run the same 9 Obtainium apps with the same settings; TiviMate is not in it): Obtainium → Settings → Import/export → *Obtainium import*, and install each app from Obtainium. Jellyfin asks which APK: pick `libre-release`; Proton VPN: `production-vanilla-direct-release`. Pick the `arm64-v8a` APK when a release offers several.

| App | Package | Version (2026-11-26) | Source |
|---|---|---|---|
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK the first time (https://github.com/ImranR98/Obtainium), then tracks itself |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium: https://github.com/ProtonVPN/android-app |
| Brave | `com.brave.browser` | 1.100.58 (1.100.59 offered) | Obtainium: https://github.com/brave/brave-browser |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium: https://github.com/heliborg/heliboard (APK `HeliBoard_<version>-release.apk`); the only keyboard |
| Jellyfin (mobile) | `org.jellyfin.mobile` | 2.7.3 | Obtainium: https://github.com/jellyfin/jellyfin-android |
| mpv | `is.xyz.mpv` | 2026-09-17-release | Obtainium: https://github.com/mpv-android/mpv-android |
| RetroArch (AArch64) | `com.retroarch.aarch64` | 1.22.2_GIT | Obtainium: https://buildbot.libretro.com/stable/ |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium: https://github.com/researchxxl/syncthing-android |
| PipePipe (YouTube without ads, SponsorBlock built in) | `InfinityLoop1309.NewPipeEnhanced` | 5.6.0 | Obtainium: https://github.com/InfinityLoop1308/PipePipe (APK filter `arm64-v8a`; betas are GitHub pre-releases, which Obtainium skips) |
| TiviMate | `ar.tvplayer.tv` | 5.3.3 | manual APK; enabled again on 2026-11-26 (Settings → Apps → TiviMate → Enable: adb may not change Samsung's *disabled until used* state) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`), `adb install`; setup below (*Clipboard Sync*) |

On 2026-11-26 the tablet was aligned with the S9 and S10: Proton Mail, Calendar, Drive, Pass and Meet, Signal, Aurora Store and Rain were removed (HeliBoard was reinstalled, with default settings). Its WebView (`com.google.android.webview`) is the system copy 140.0.7339.207 with an update to **157.0.8103.52** installed by Aurora on 2026-11-26, before Aurora was removed: nothing updates it now, and a reset goes back to 140.

Samsung also installed three language packs itself (Bixby on-device English and French, English↔French translation); the two Bixby ones were removed on 2026-11-29 (section 2), the translation one stays.

After adding, removing or changing an Obtainium app, do it on all three (S9, S10, tablet) — or change it on one, export, and import the export on the other two — then replace `s9-s10-tablet-obtainium.json` with the export (Obtainium → Settings → Import/export → *Obtainium export*).

Artemis was removed on 2026-11-26 (it could control the desktop through Apollo, and this device has no screen lock).

## 2. Removed and disabled system apps (bloat)

Removed with `pm uninstall --user 0` (131 packages): all of Google (Play Store, Play services, Chrome, Gmail, Maps, YouTube, Gemini, Assistant, Messages, Meet…), Microsoft (OneDrive, Link to Windows), Samsung Cloud and Pass (Samsung Account, `com.osp.app.signin`, is kept, with no account signed in), Bixby, Secure Folder, Smart Switch, AR Emoji, Routines, Kids and Parental care, and others. On 2026-11-29, 47 more: telemetry (`knox.analytics.uploader`, `dsms`, `da.daagent`), the text-to-speech voices except English (UK, US) and French, Bixby's leftovers, the phone parts (Phone, in-call screen, call and text on other devices), Contacts, Samsung Video, Interpreter, Reading glass, the Edge panels, clock pack, picture-frame widget, live wallpapers, game tools and Game Optimizing Service, Buds and earphone managers, the McAfee device security scan, Galaxy Store with its billing, and Samsung push. Find My Mobile (`com.samsung.android.fmm`) stays: Samsung protects it (`Failed to uninstall`, and `disable-user` is refused too); with no Samsung account it does nothing. They stay in the system image, so a reset or a One UI update can bring them back; re-run this.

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
  com.samsung.SMT.lang_ar_ae_m00 \
  com.samsung.SMT.lang_de_de_f00 \
  com.samsung.SMT.lang_es_es_f00 \
  com.samsung.SMT.lang_es_mx_f00 \
  com.samsung.SMT.lang_es_us_f00 \
  com.samsung.SMT.lang_hi_in_f00 \
  com.samsung.SMT.lang_id_id_f00 \
  com.samsung.SMT.lang_it_it_f00 \
  com.samsung.SMT.lang_ja_jp_f00 \
  com.samsung.SMT.lang_pl_pl_f00 \
  com.samsung.SMT.lang_pt_br_f00 \
  com.samsung.SMT.lang_ru_ru_f00 \
  com.samsung.SMT.lang_th_th_f00 \
  com.samsung.SMT.lang_vi_vn_f00 \
  com.samsung.SMT.lang_zh_cn_f00 \
  com.samsung.SMT.lang_zh_hk_f00 \
  com.samsung.SMT.lang_zh_tw_f00 \
  com.samsung.accessory.budsunitemgr \
  com.samsung.android.app.clipboardedge \
  com.samsung.android.app.clockpack \
  com.samsung.android.app.contacts \
  com.samsung.android.app.dressroom \
  com.samsung.android.app.earphonetypec \
  com.samsung.android.app.interpreter \
  com.samsung.android.app.parentalcare \
  com.samsung.android.app.readingglass \
  com.samsung.android.app.routines \
  com.samsung.android.app.sharelive \
  com.samsung.android.app.taskedge \
  com.samsung.android.app.watchmanagerstub \
  com.samsung.android.aremoji \
  com.samsung.android.aremojieditor \
  com.samsung.android.aware.service \
  com.samsung.android.beaconmanager \
  com.samsung.android.bixby.agent \
  com.samsung.android.bixby.ondevice.enus \
  com.samsung.android.bixby.ondevice.frfr \
  com.samsung.android.bixby.wakeup \
  com.samsung.android.bixbyvision.framework \
  com.samsung.android.callassistant \
  com.samsung.android.callbgprovider \
  com.samsung.android.da.daagent \
  com.samsung.android.dialer \
  com.samsung.android.dqagent \
  com.samsung.android.dsms \
  com.samsung.android.dynamiclock \
  com.samsung.android.easysetup \
  com.samsung.android.fast \
  com.samsung.android.forest \
  com.samsung.android.game.gametools \
  com.samsung.android.game.gos \
  com.samsung.android.incallui \
  com.samsung.android.intellivoiceservice \
  com.samsung.android.kidsinstaller \
  com.samsung.android.knox.analytics.uploader \
  com.samsung.android.mdecservice \
  com.samsung.android.mdx \
  com.samsung.android.mdx.kit \
  com.samsung.android.mobileservice \
  com.samsung.android.rubin.app \
  com.samsung.android.samsungpass \
  com.samsung.android.samsungpassautofill \
  com.samsung.android.scloud \
  com.samsung.android.service.peoplestripe \
  com.samsung.android.service.tagservice \
  com.samsung.android.sm.devicesecurity \
  com.samsung.android.smartcallprovider \
  com.samsung.android.smartsuggestions \
  com.samsung.android.smartswitchassistant \
  com.samsung.android.stickercenter \
  com.samsung.android.video \
  com.samsung.android.visionintelligence \
  com.samsung.android.visual.cloudcore \
  com.samsung.android.wallpaper.live \
  com.samsung.android.widget.pictureframe \
  com.samsung.gpuwatchapp \
  com.samsung.knox.securefolder \
  com.samsung.storyservice \
  com.sec.android.app.billing \
  com.sec.android.app.samsungapps \
  com.sec.android.diagmonagent \
  com.sec.android.easyMover \
  com.sec.android.easyMover.Agent \
  com.sec.android.mimage.avatarstickers \
  com.sec.spp.push \
; do adb shell pm uninstall --user 0 "$p"; done
```

Disabled with `pm disable-user --user 0` (6 packages; includes Samsung's Messages and Keyboard). Samsung's Camera (`com.sec.android.app.camera`) is **enabled** (checked 2026-11-29); Samsung's *auto-disable unused apps* turns it, or TiviMate, off again after a while, so re-enable either in Settings → Apps if that happens:

```sh
for p in \
  com.samsung.android.honeyboard \
  com.samsung.android.knox.zt.framework \
  com.samsung.android.messaging \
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
| Default browser | Brave (`adb shell cmd role add-role-holder android.app.role.BROWSER com.brave.browser`); Brave and Obtainium may install apps |
| Keyboard | **HeliBoard** (`helium314.keyboard/.latin.LatinIME`), the only one active; the built-in Samsung Keyboard (`com.samsung.android.honeyboard`) is disabled (section 2), though `enabled_input_methods` still lists it. `adb shell ime set helium314.keyboard/.latin.LatinIME` |
| Always-on VPN | **Proton VPN**, *Block connections without VPN* **on**, at home and away; **Tailscale uninstalled** (2026-11-28): nothing here depends on the desktop for internet. The desktop is reached through the internet like any other place: Clipboard Sync (`headscale.maximilien.leclei.net:1765`), Syncthing (`tcp://headscale.maximilien.leclei.net:22000` first in the desktop's addresses) and Jellyfin (`https://jellyfin.maximilien.leclei.net:8920/<secret path>`, x86-64_setup's `secrets/jellyfin_path`; signed in as `max` with Quick Connect, approved from the desktop). Over adb: `settings put secure always_on_vpn_app ch.protonvpn.android`, `always_on_vpn_lockdown 1`, applied at the next restart (uninstalling the VPN app that was always-on clears both: set them after) |
| Screen lock | Swipe (no PIN or password, since 2026-11-26): storage unlocks at boot, so the always-on VPN is up right after a restart. Anyone holding the tablet can use it; Artemis was removed for this reason |
| Screen timeout | 30 seconds |
| Adaptive brightness | Off |
| Auto-rotate | On |
| Device and Bluetooth name | `tablet` |
| Dark mode | On |
| Eye comfort shield | Custom schedule, 17:00–07:00 (since 2026-11-29, was 19:00; a fixed schedule rather than *Sunset to sunrise*, which needs location): `settings put system blue_light_filter_on_time 1020` (minutes after midnight), `blue_light_filter_off_time 420` |
| Navigation | Gestures |
| Location, Wi-Fi and Bluetooth scanning | Off |
| Touch sounds | Off |
| Battery protection | On (stops at 80 %) |
| Language | English (Canada), `en-CA` |
| Quick settings | Wireless debugging first, then Proton VPN *Quick connect* and Syncthing tiles |
| Developer options / USB debugging | On |
| Battery optimisation exemptions | Jellyfin, Syncthing-Fork, Obtainium (its update checks) |

```sh
for p in org.jellyfin.mobile com.github.catfriend1.syncthingfork dev.imranr.obtainium; do adb shell dumpsys deviceidle whitelist +$p; done
```

## 4. App setup

### Syncthing-Fork (six folders)

The desktop side is in the `x86-64_setup` repository (`config/syncthing/syncthing_configure.py`, device IDs in its git-ignored `secrets/syncthing_devices.json`). **(Max)** In Syncthing-Fork, add the desktop as a device (or accept it), then accept the six folders it shares, with these local paths:

| Folder ID | Local path | Type here |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/0/consume#play#digital#content` (~9.3 GB of games) | receive only |
| `consume#play#digital#RetroArch#saves` | `/storage/emulated/0/RetroArch/saves` | send & receive |
| `consume#play#digital#RetroArch#states` | `/storage/emulated/0/RetroArch/states` | send & receive |
| `consume#play#digital#RetroArch#config` | `/storage/emulated/0/RetroArch/config` | send & receive |
| `consume#play#digital#RetroArch#shaders` | `/storage/emulated/0/RetroArch/shaders` | send & receive |
| `consume#play#digital#RetroArch#system` | `/storage/emulated/0/RetroArch/system` | send & receive |

**Renamed on 2026-11-30** (the desktop's folders moved from `consume/play/digital/self/RetroArch` to `consume/play/digital/RetroArch`): the five RetroArch folder IDs lost their `#self`. Done over Syncthing-Fork's REST API (adb forward to its `127.0.0.1:8384`): each old folder's whole configuration (path, type, Trash Can versioning) was re-added under the new ID and label, and the old one removed; the files, `.stignore` files and `.stfolder` markers stayed where they were. The API key came from `config.xml` with `adb root` where there is root (S9, S10), otherwise from an *Export Configuration* deleted right after reading it. **Two lessons from it:** (1) Syncthing-Fork keeps its own copy of the configuration and can write it back over changes made through the API while it runs (the S9 went back to the old IDs ten minutes later): after such a change, restart it (`am force-stop com.github.catfriend1.syncthingfork`, then open it), or stop it first and edit `config.xml` (root). (2) Removing a folder renames its `.stfolder` marker to `.stfolder.removed-<date>`, which then syncs to every device as an ordinary folder: delete those (they hold only a `DO_NOT_DELETE` note) on the desktop.


**Shared RetroArch settings** (2026-11-29): the `config` folder is RetroArch's config directory (core options `<Core>/<Core>.opt`, core and game overrides, controller remaps, the global CRT shader preset `global.slangp`), the same on every Android device; `shaders` holds libretro's slang shaders (from `https://buildbot.libretro.com/assets/frontend/shaders_slang.zip`, unzipped into `shaders/shaders_slang`), which `global.slangp` loads by a relative path (`../shaders/shaders_slang/presets/crt-guest-philips-27ps55-syboxez.slangp`), so the one file works on every device; `system` is the BIOS directory. The main settings file (`retroarch.cfg`: drivers, menu, paths) stays per device.

The shared `Syncthing` drop folder was removed on 2026-11-28 on every device: Clipboard Sync replaces it.

If the desktop was reinstalled, its device ID is new: replace it here.

The desktop device's **Addresses**: `tcp://headscale.maximilien.leclei.net:22000` (the desktop's public address) first; the old tailnet address `100.64.0.1` no longer works (remove it if it is still listed: Edit Device → Addresses; the S9 and S10 had it until 2026-11-29).

`RetroArch/saves` and `RetroArch/states` each have a `.stignore` (device-local, not synced) with one rule, `(?d).nomedia`, so the `.nomedia` files never conflict between devices.

In Syncthing-Fork → Settings → Behaviour, turn **Autostart** on so it starts at boot (it was off on the TV, where Syncthing then stayed stopped after every restart).

### RetroArch

Its folder is `/storage/emulated/0/RetroArch`. Saves, states, config, shaders and BIOS come back through Syncthing; playlists and cheats do not. In `/sdcard/Android/data/com.retroarch.aarch64/files/retroarch.cfg` (RetroArch stopped, `am force-stop com.retroarch.aarch64`, since it rewrites the file on exit): `video_shader_dir = "/storage/emulated/0/RetroArch/shaders"` and `video_shader_enable = "true"` (set 2026-11-29), so the shared CRT preset loads for every game. Video driver **Vulkan** (`video_driver = "vulkan"`, was `gl`, which can't run slang shaders). Grant it *Files and media* access.


## 5. Not captured here

- Logins: Proton VPN, Jellyfin, Brave.
- RetroArch config and playlists (`/storage/emulated/0/RetroArch/config`, `playlists`).
- Samsung settings beyond the table above (display mode, S Pen, edge panels…).

### adb without a cable

Samsung's own system (user build): no rooted debugging, so no permanent fixed port.

1. With the cable once: `adb tcpip 5555`. Until the next restart: `adb connect 192.168.2.145:5555` on the home Wi-Fi (the old tailnet address `100.64.0.7` no longer works).
2. After a restart: tap the **Wireless debugging** tile in quick settings (Developer options → *Quick settings developer tiles* → Wireless debugging; home Wi-Fi is "always allowed"), find the port with `adb mdns services`, `adb connect IP:PORT`, then `adb tcpip 5555` again.

### Tailscale (removed)

Tailscale was removed on 2026-11-28: the tablet no longer goes through the desktop (no exit node), and its Headscale node `tablet` was deleted (Headscale now has only the computers). Proton VPN is the always-on VPN (section 3).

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
- Vibrate on keypress **on**, also in Do Not Disturb (*Vibrate in do not disturb mode*, since 2026-11-29); key sound: default (off).
- Gesture typing uses Google's closed library `libjni_latinimegoogle.so` (arm64, SHA-256 `b1049983e6ac5cfc6d1c66e38959751044fad213dff0637a6cf1d2a2703e754f`): **(Max)** HeliBoard → Settings → Gesture Typing → load library → pick it (copy it to Download for this). HeliBoard keeps its own copy, so the file in Download was deleted afterwards (2026-11-28). It is not open source and not stored here.

To copy them to another device: restore `heliboard-settings.zip` (next to this file; made on the S9 on 2026-11-29, clipboard and learned words left out) with HeliBoard → Settings → Advanced → *Backup and restore* → Restore, then load the gesture library. Or make a fresh Backup on a configured device and Restore it on the new one. The backup also holds HeliBoard's **clipboard history**: empty its `CLIPBOARD` table (`heliboard.db` inside the zip) before restoring it elsewhere.

### Clipboard Sync (clipboard: text, images, files)

Clipboard Sync (`Clipboard Sync/`, built here) shares the clipboard with the desktop and every other device through the desktop's hub, as on the Pixel (`phone.md`, *Clipboard: Clipboard Sync*). Device name `tablet`: the hub accepts its certificate only while `tablet` is a line of `~/app/Clipboard Sync/devices` on the desktop (delete the line to revoke it). Set up over adb (2026-11-27; hosts reset to the public address only on 2026-11-29), from this folder, with x86-64_setup next to it:
```sh
X=../x86-64_setup
adb install -r "Clipboard Sync/clipboardsync.apk"
adb shell pm grant local.clipboardsync android.permission.READ_LOGS
adb shell am broadcast -f 0x20 -n local.clipboardsync/.ConfigReceiver --es name tablet \
    --es hosts headscale.maximilien.leclei.net --ei port 1765 --es key "$(cat $X/secrets/clipboard_push_key)" \
    --es pin "$(openssl x509 -in $X/secrets/clipboard_sync_tls.crt -outform der | sha256sum | cut -d' ' -f1)" \
    --es client "$(cd $X && bash config/clipboard_sync/clipboard_sync_device_cert.sh tablet)"
adb shell settings put secure enabled_accessibility_services local.clipboardsync/local.clipboardsync.ClipService
adb shell settings put secure accessibility_enabled 1
```
Only adb can send the configuration (the receiver requires `DUMP`). Run the certificate script on the desktop with your own `$HOME`: it adds the name to the devices file there. **After each restart and each Clipboard Sync update, tap *Allow one-time access*** on the log-access prompt (this device's own copies are noticed through the log). Copy a file from an app: Share → *Copy everywhere*; attach a copied one: the file picker's **Clipboard Sync**.

KDE Connect was removed on 2026-11-27: Clipboard Sync replaces it.
