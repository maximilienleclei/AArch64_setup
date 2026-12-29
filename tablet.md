# Galaxy Tab S9+: setup map

Snapshot over adb on 2026-11-26, kept up to date since. Samsung Galaxy Tab S9+ Wi-Fi (SM-X810, `gts9pwifi`, region EUX) on **stock One UI 8.5** (Android 16, build `X810XXS6EZI2`), security patch 2026-09-05. Bootloader locked, verified boot green, Knox intact (warranty bit 0). Single user, no root. Google is removed entirely (Play Store, Play services, Google apps; see section 2). 64-bit ARM (`arm64-v8a`).

Use it to put the tablet back after a factory reset. Steps that need the screen are marked **(Max)**.

**Pending** (Max, with a controller): PS2 in RetroArch, on the same memory card as the PCs. In place: the PlayStation 2 games the desktop's Home keeps (Digital Play Interface), in `20000304 PlayStation 2` (uninstalled there, they leave here too; the platform is 251 GB in all, so check the free space before installing many); the PS2 BIOS in `/storage/emulated/0/RetroArch/system/pcsx2/bios/`, from the desktop through the RetroArch folder; the PCs' core, ParaLLEl PS2 (Core Downloader → *Sony - PlayStation 2 (LRPS2)*, `pcsx2_libretro_android.so`, with the PCs' options, `config/ParaLLEl PS2/`: native resolution). God of War and Katamari Damacy hold 60 on their title screens with the CRT look (2026-12-29); adb's key presses don't reach the game, so play wasn't measured. ARMSX2, an ARM-tuned fork, is on the buildbot's nightly (`armsx2_libretro_android.so.zip`) but not in this RetroArch's Core Downloader: the fallback if play dips (installed as the 3DS core, `retroarch.md` §3).
- Memory card: the core keeps every game's saves on `system/pcsx2/memcards/Mcd001.ps2`, the PCs' file, synced both ways (empty on 2026-12-29). Save states don't carry over between the cores (each core has its own `states/` folder). Let Syncthing finish before starting a PS2 game here: a game saved on two machines before the card synced leaves a conflict copy (`Mcd001.sync-conflict-*.ps2`).
- Left: play a few minutes of a demanding game (God of War) with the frame counter, check that a save made on a PC loads here and the reverse, then add the core to section 4's RetroArch notes.

## 0. Get adb access

**Read first what adb gives away: [`README.md`](README.md#adb).**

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
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.2.0.0 | Obtainium: https://github.com/researchxxl/syncthing-android |
| PipePipe (YouTube without ads, SponsorBlock built in) | `InfinityLoop1309.NewPipeEnhanced` | 5.6.2 | Obtainium: https://github.com/InfinityLoop1308/PipePipe (APK filter `arm64-v8a`; betas are GitHub pre-releases, which Obtainium skips) |
| TiviMate | `ar.tvplayer.tv` | 5.3.3 | manual APK; if Samsung disables it, re-enable it in Settings → Apps → TiviMate → Enable (adb may not change Samsung's *disabled until used* state) |
| Eden (Switch; the tablet only) | `dev.eden.eden_emulator` | v0.2.1 (2026-12-11) | Obtainium, added on this device alone (not in the shared list): https://git.eden-emu.dev/eden-emu/eden, source *Forgejo (Codeberg)*, *Filter links by regex* `standard\.apk$`; setup below (*Eden*) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`), `adb install`; setup below (*Clipboard Sync*) |

The tablet has the same apps as the S9 and S10, plus Eden, its own (no Proton Mail, Calendar, Drive, Pass, Meet, Signal, Aurora Store or Rain). Its WebView (`com.google.android.webview`) is the system copy 140.0.7339.207 with an update to **157.0.8103.52** that Aurora installed: with Aurora gone nothing updates it, and a reset goes back to 140.

Samsung also installed three language packs itself (Bixby on-device English and French, English↔French translation); the two Bixby ones are removed (section 2), the translation one stays.

After adding, removing or changing an Obtainium app, do it on all three (S9, S10, tablet) — or change it on one, export, and import the export on the other two — then replace `s9-s10-tablet-obtainium.json` with the export (Obtainium → Settings → Import/export → *Obtainium export*).

Not used here: **Artemis** (it could control the desktop through Apollo, and this device has no screen lock); **Tailscale** (nothing here goes through the desktop, and Headscale has only the computers); KDE Connect (Clipboard Sync replaces it).

## 2. Removed and disabled system apps (bloat)

Removed with `pm uninstall --user 0` (131 packages): all of Google (Play Store, Play services, Chrome, Gmail, Maps, YouTube, Gemini, Assistant, Messages, Meet…), Microsoft (OneDrive, Link to Windows), Samsung Cloud and Pass (Samsung Account, `com.osp.app.signin`, is kept, with no account signed in), Bixby, Secure Folder, Smart Switch, AR Emoji, Routines, Kids and Parental care, and others; also telemetry (`knox.analytics.uploader`, `dsms`, `da.daagent`), the text-to-speech voices except English (UK, US) and French, Bixby's leftovers, the phone parts (Phone, in-call screen, call and text on other devices), Contacts, Samsung Video, Interpreter, Reading glass, the Edge panels, clock pack, picture-frame widget, live wallpapers, game tools and Game Optimizing Service, Buds and earphone managers, the McAfee device security scan, Galaxy Store with its billing, and Samsung push. Find My Mobile (`com.samsung.android.fmm`) stays: Samsung protects it (`Failed to uninstall`, and `disable-user` is refused too); with no Samsung account it does nothing. They stay in the system image, so a reset or a One UI update can bring them back; re-run this.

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

Disabled with `pm disable-user --user 0` (6 packages; includes Samsung's Messages and Keyboard). Samsung's Camera (`com.sec.android.app.camera`) is **enabled**; Samsung's *auto-disable unused apps* turns it, or TiviMate, off again after a while, so re-enable either in Settings → Apps if that happens:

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
| Always-on VPN | **Proton VPN**, *Block connections without VPN* **on**, at home and away; **no Tailscale**: nothing here depends on the desktop for internet. The desktop is reached through the internet like any other place: Clipboard Sync (`headscale.maximilien.leclei.net:1765`), Syncthing (`tcp://headscale.maximilien.leclei.net:22000` first in the desktop's addresses) and Jellyfin (`https://jellyfin.maximilien.leclei.net:8920/<secret path>`, x86-64_setup's `private/secrets/jellyfin_path`; signed in as `max` with Quick Connect, approved from the desktop). Over adb: `settings put secure always_on_vpn_app ch.protonvpn.android`, `always_on_vpn_lockdown 1`, applied at the next restart (uninstalling the VPN app that was always-on clears both: set them after) |
| Screen lock | Swipe (no PIN or password): storage unlocks at boot, so the always-on VPN is up right after a restart. Anyone holding the tablet can use it, which is why Artemis isn't installed |
| Screen timeout | 30 seconds |
| Adaptive brightness | Off |
| Auto-rotate | On (`adb shell settings put system accelerometer_rotation 1`) |
| Device and Bluetooth name | `tablet` |
| Dark mode | On |
| Eye comfort shield | Custom schedule, 17:00–07:00 (a fixed schedule rather than *Sunset to sunrise*, which needs location): `settings put system blue_light_filter_on_time 1020` (minutes after midnight), `blue_light_filter_off_time 420` |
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

### Syncthing-Fork (two folders)

The desktop side is in the `x86-64_setup` repository (`config/app/Syncthing/syncthing_configure.py`, device IDs in its git-ignored `private/secrets/syncthing_devices.json`). **(Max)** In Syncthing-Fork, add the desktop as a device (or accept it), then accept the two folders it shares, with these local paths:

| Folder ID | Local path | Type here |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/0/consume#play#digital#content` (~9.3 GB of games) | receive only |
| `consume#play#digital#app#RetroArch` | `/storage/emulated/0/RetroArch` (RetroArch's whole folder: saves, config, shaders, system) | send & receive |

**Changing a folder's ID** (when the desktop's path moves): over Syncthing-Fork's REST API (adb forward to its `127.0.0.1:8384`; the API key from `config.xml` with `adb root` where there is root, otherwise from an *Export Configuration* deleted right after reading it), re-add the folder's whole configuration (path, type, Trash Can versioning) under the new ID and label, then remove the old one; the files, `.stignore` files and `.stfolder` markers stay where they are. Syncthing-Fork keeps its own copy of the configuration and can write it back over changes made through the API while it runs: restart it afterwards (`am force-stop com.github.catfriend1.syncthingfork`, then open it), or stop it first and edit `config.xml` (root). Removing a folder renames its `.stfolder` marker to `.stfolder.removed-<date>`, which then syncs to every device as an ordinary folder: delete those on the desktop (they hold only a `DO_NOT_DELETE` note).

**Which games come here**: the desktop sends every game it keeps of the library; the content folder's device-local ignore file, `/storage/emulated/0/consume#play#digital#content/.stignore` (Syncthing doesn't sync it; its copy is this repository's `library/tablet.stignore`, pushed from there), is an include list of the platforms this device plays at full speed, by their folder names (`!/19711101 Arcade` and so on, then `*`): Arcade, Family Computer, Mega Drive, Game Boy, Super Famicom, PlayStation, Nintendo 64, Sega Dreamcast, Nintendo GameCube, Game Boy Color, Game Boy Advance, Nintendo DS, PlayStation Portable, PlayStation 2, Nintendo 3DS, Nintendo Switch (`!/20170303 Nintendo Switch`, played in Eden). The desktop sends each of them only because its own list names it too (x86-64_setup's `config/host/desktop/desktop.toml`, `android_platforms_chosen`): a platform added here is added there as well. Above them (the first matching line wins), lines that leave arcade games out, each `/19711101 Arcade/<name>`: the computer games on MAME, `spacewar`, `icss` and `oregon` (folders, PC-only: Android's MAME is the arcade-only build); `pong.zip` and `breakout.zip` (MAME draws them from their circuits, and neither holds full speed here); `kinst.zip` and its hard disk image, the `kinst` folder (Killer Instinct: 30–37 fps on the tablet, the strongest of these devices, with or without a shader; `retroarch.md` §5). The 3D boards (Virtua Fighter, Daytona USA, Ridge Racer) hold 60 here and come. The arcade games come from the desktop's own folder (it keeps them, Proton Drive doesn't). A platform added means a line added here, before its games are kept on the desktop. A platform taken out and put back: the games deleted here meanwhile are this folder's *local changes* (it only receives: shown as *Local Additions*), which it doesn't download again by itself. *Revert Local Changes* brings them back; it would also delete what was added here and undo what was changed, so look first (Syncthing's API, `GET /rest/db/localchanged?folder=consume%23play%23digital%23content`, over HTTPS). So came back the DS games, deleted 2026-12-09 (2026-12-11).

**Shared RetroArch settings**: the `config` folder is RetroArch's config directory (core options `<Core>/<Core>.opt`, core and game overrides, controller remaps, each platform's shader preset), the same on every device: what was chosen for each platform (native resolution, the shader presets, the no-save-states overrides) is x86-64_setup's `config/app/RetroArch/shared/`, which the desktop writes into this folder at each login. The shader presets (`global.slangp`, the CRT one every home console and arcade uses, and each platform's `<Core>/*.slangp`) are each device's own and not synced (x86-64_setup's `RetroArch.stignore`): the GPUs differ, so each device keeps, platform by platform, the best preset it holds full speed with, measured on it (one game per platform, full speed with no dips: `retroarch.md` §5), and a platform that misses full speed even without a shader doesn't come to it. The ladders, best first: CRT, the Philips 27PS55 settings (`warpX = "0.000000"`, `warpY = "0.000000"`: a flat screen with rounded corners, on every rung) on crt-guest-advanced, then its fast and fastest versions, then `crt/zfast-crt`; Mega Drive, `crt/crt-guest-advanced-ntsc` (composite), then the device's CRT one (`#reference "../global.slangp"`); Game Boy `handheld/gameboy` then `handheld/zfast-lcd`; Game Boy Color `handheld/authentic_gbc` then `authentic_gbc_fast`. The PCs' are x86-64_setup's `config/app/RetroArch/shared/`; a new device starts from them and steps down where it misses. To measure: `./retroarch-fps.sh <adb serial> <core> "<platform folder>/<game>"` (this repository) starts the game with the presets in place and prints its frame rate from SurfaceFlinger; change a preset over adb (`adb push` into `config/`), measure again. On the TV, RetroArch's own counter instead (tv.md, *RetroArch*). `shaders` holds libretro's slang shaders (from `https://buildbot.libretro.com/assets/frontend/shaders_slang.zip`, unzipped into `shaders/shaders_slang`), which the presets load by a relative path (`../shaders/shaders_slang/...`), so one file works on every device; `system` is the BIOS directory. The main settings file (`retroarch.cfg`: drivers, menu, paths) stays per device. **No save states**: every game is played with its own saves (save points, battery saves, passwords, memory cards). Every core's override, `config/<Core>/<Core>.cfg`, is x86-64_setup's `config/app/RetroArch/no-save-states.cfg`: none is made or loaded, by hand or on its own, rewind is off, and their buttons and menu entries are gone. A core used for the first time gets its copy too (the folder is the core's name, as in `saves/`). This device's `retroarch.cfg` has the same settings (written over adb), so a core without its override has none either.

The desktop's device ID stays the same through a reinstall: x86-64_setup keeps its Syncthing key (`machine_state` in its `config/host/desktop/desktop.toml`).

The desktop device's **Addresses**: `tcp://headscale.maximilien.leclei.net:22000` (the desktop's public address), `tcp://192.168.2.28:22000` (its LAN address, used at home: Proton VPN allows LAN connections), `dynamic`.

Both folders use **Trash Can** file versioning (Edit Folder → File Versioning). `/storage/emulated/0/RetroArch/.stignore` (device-local: Syncthing doesn't sync it) is x86-64_setup's `config/app/Syncthing/RetroArch.stignore`, the same on every device: it leaves out what each device has of its own (`playlists`, which name its cores; `logs`, `temp`, `downloads`, `thumbnails`, `screenshots`), the `.nomedia` files, Proton Drive's downloads in progress on the desktop, and any `.stignore`, `.stfolder` or `.stversions` below the top. Put it there before accepting the folder, so that its first scan already leaves those out: `adb push <x86-64_setup>/config/app/Syncthing/RetroArch.stignore /sdcard/RetroArch/.stignore`.

In Syncthing-Fork → Settings → Behaviour, turn **Autostart** on so it starts at boot (it was off on the TV, where Syncthing then stayed stopped after every restart).

### RetroArch

Installed and set up by the steps of `retroarch.md` (Syncthing first, storage access, cores, settings, presets); what this device chose is below.

Its folder is `/storage/emulated/0/RetroArch`. Saves, config, shaders and BIOS come back through Syncthing; playlists do not (they name this device's cores). In `/sdcard/Android/data/com.retroarch.aarch64/files/retroarch.cfg` (RetroArch stopped, `am force-stop com.retroarch.aarch64`, since it rewrites the file on exit): `video_shader_dir = "/storage/emulated/0/RetroArch/shaders"` and `video_shader_enable = "true"`, so the shared CRT preset loads for every game. Video driver **Vulkan** (`video_driver = "vulkan"`, not `gl`, which can't run slang shaders). Grant it *Files and media* access.

Its own presets (measured 2026-12-09 with RetroArch's frame counter: SurfaceFlinger lists no RetroArch layer here): the PCs', every one; the screen runs at 120 Hz in the menu, the games at their own rate.

| Platform | Preset | fps |
|---|---|---|
| Arcade, Famicom, Super Famicom, PlayStation | `global.slangp`: the Philips 27PS55 CRT, full crt-guest-advanced | 60 |
| Mega Drive | `crt/crt-guest-advanced-ntsc` | 60 |
| Game Boy, Game Boy Color, Game Boy Advance | `handheld/gameboy`, `handheld/authentic_gbc`, `handheld/ags001` | 60 |
| 3DS | `handheld/3ds-lcd-grid-v2` (Azahar, Kid Icarus: Uprising) | 60 |

Measured 2026-12-10 (`retroarch.md` §5), every platform passes. Uncapped, the real rate (full speed with no dips: 25% above the game's own rate, 75 fps for a 60 Hz game): the arcade 115–207 (Soul Calibur 94.9, Ninja Gaiden 96.2), Game Boy Color 88.8, the 3DS's 2D games 386–455. Sustained (capped, read every 30 s): Pokémon Sun and Monster Hunter 4 Ultimate 60.0–60.2 for 15 min each; the heavy arcade boards, 5 min each: Virtua Fighter, Daytona USA and Ridge Racer a steady 60 (they come here, not to the phones), Pong dips to 51 and Breakout to 51–62 (left out, *Which games come here*). The DS isn't measured: it holds the heavier 3DS at 60, and the S10's much weaker Exynos holds Mario Kart DS with the DS colours (59.5–59.9). The frame counter is off again (`fps_show = "false"`).

Cores: those of `retroarch.md`'s table for its platforms, Azahar included (the 3DS plays here), and no other. `retroarch.cfg` (adb writes it, RetroArch stopped): `video_driver = "vulkan"`, `video_shader_enable = "true"`, `input_overlay_enable = "false"`.

The *Multi (MAME/MESS)* core, installed by mistake, is gone (checked 2026-12-11): the arcade's core is Arcade (MAME/Arcade).

### Eden (Switch)

Installed from Obtainium (§1); its files are in `/sdcard/Android/data/dev.eden.eden_emulator/files`. First start, its setup screens:

- **Keys**: `prod.keys` from the computers' Ryujinx folder (x86-64_setup's library, `app/Ryujinx/system/prod.keys`), copied to the tablet with `adb push` and deleted afterwards.
- **Firmware**: a zip of the Ryujinx folder's installed firmware, `app/Ryujinx/bis/system/Contents/registered`: each `<id>.nca` there is a folder holding one file, `00`; the zip holds that file as `<id>.nca`, all 238 at its top. Deleted after the import.
- **Games**: the content folder, `/storage/emulated/0/consume#play#digital#content`, with *Deep scan* on (the Switch's folder is below it; Android's folder picker refuses `Download` and the storage root).
- **Notifications** permission: grant it (`adb shell pm grant dev.eden.eden_emulator android.permission.POST_NOTIFICATIONS`). Without it Eden closes as soon as it opens (its foreground service can't start).

**GPU driver: Mesa's Turnip**, not Samsung's. With the system driver (Qualcomm 512.676.1) every game closes Eden as it starts (a null pointer in `vulkan.adreno.so`). Settings → *GPU driver manager* → *Install*: `Turnip_v26.0.0_R8.zip` from https://github.com/K11MCH1/AdrenoToolsDrivers/releases (the Adreno 7xx build; this device's GPU is an Adreno 740).

**Controller: Switch A on the bottom button**, as on the PCs (x86-64_setup: every controller by the position of its buttons, Xbox's); Eden's own mapping has a Nintendo controller's, A on the right. Settings → *Controls* → Player 1 → *Auto-map a controller* → the controller, which writes its buttons into `config/config.ini` (`player_0_button_a="engine:android,port:0,guid:…,button:97,…"`); then, Eden stopped, swap A's and B's `button:` codes there, and save it as a profile named after the controller (*Profile* → *Create new profile*: `config/input/<name>.ini`). The Switch Pro Controller (2026-12-29): Android's codes by position, bottom 96, right 97, left 99, top 100 (`getevent` reads `BTN_SOUTH`, `BTN_EAST`, `BTN_WEST`, `BTN_NORTH`, the key layout `Vendor_057e_Product_2009.kl` names them `BUTTON_A`, `BUTTON_B`, `BUTTON_X`, `BUTTON_Y`), so A 96, B 97, X 99, Y 100; profile *Pro Controller*.

Everything else at Eden's defaults: handheld mode, resolution 1× (`resolution_setup=3` in `config/config.ini`: the list starts at ¼×), the frame-rate overlay on (top left).

**Shared saves** (the computers play the Switch in Eden too, x86-64_setup commit 6b0d7a6): Eden's `nand` (saves, the users they belong to, the firmware) and `keys` are the computers' Proton Drive folder `consume/play/digital/app/Eden`, which the desktop's Syncthing shares as `consume#play#digital#app#Eden`. Here (done 2026-12-11): add it in Syncthing-Fork (*Add folder*: label and ID `consume#play#digital#app#Eden`, directory `/storage/emulated/0/Eden`, shared with the desktop; send & receive, Trash Can versioning; Syncthing-Fork showed no offer for it; its `.stignore` first: `adb push <x86-64_setup>/config/app/Syncthing/Eden.stignore /sdcard/Eden/.stignore`), then Eden → Settings → *Advanced settings* → *Custom Paths* → *NAND Directory* `/storage/emulated/0/Eden/nand` (it needs *All files access*: `adb shell appops set dev.eden.eden_emulator MANAGE_EXTERNAL_STORAGE allow`; Android's folder picker, `Eden` → `nand` → *Use this folder*; Eden asked nothing about migrating). The shared NAND brings the firmware, and holds the one user every machine's saves belong to (`nand/system/save/8000000000000010/su/avators/profiles.dat`: the first Eden to start, the tablet's, made it). *Save Data Directory* stays *Default*: inside the NAND. The NAND Eden had before, in its own app folder, is no longer used.

## 5. Not captured here

- Logins: Proton VPN, Jellyfin, Brave.
- RetroArch config and playlists (`/storage/emulated/0/RetroArch/config`, `playlists`).
- Samsung settings beyond the table above (display mode, S Pen, edge panels…).

### adb without a cable

Samsung's own system (user build): no rooted debugging, so no permanent fixed port.

1. With the cable once: `adb tcpip 5555`. Until the next restart: `adb connect 192.168.2.22:5555` on the home Wi-Fi.
2. After a restart: tap the **Wireless debugging** tile in quick settings (Developer options → *Quick settings developer tiles* → Wireless debugging; home Wi-Fi is "always allowed"), find the port with `adb mdns services`, `adb connect IP:PORT`, then `adb tcpip 5555` again.

### Tailscale (removed)

### mpv (CRT shader)

Same as the TV (`tv.md`, section 7): the **Philips 27PS55** CRT shader, file `tv-mpv-crt.glsl` next to this one (sha256 `15817321…095d708`).

1. Open mpv once, then: `adb push tv-mpv-crt.glsl /sdcard/Android/media/is.xyz.mpv/crt.glsl`
2. mpv → Settings → Advanced → **Edit mpv.conf**, exactly:
   ```
   vo=gpu
   gpu-context=android
   gpu-api=opengl
   glsl-shader="/storage/emulated/0/Android/media/is.xyz.mpv/crt.glsl"
   ```

### HeliBoard (settings)

Same settings on the S9, S10 and tablet; everything else at HeliBoard's defaults:

- Languages: **English (Canada)** and **French (Canada)**.
- Emoji key: on. Language switch key: on.
- Gesture typing: floating preview text off; the gesture-data promotion dialog dismissed for good.
- Vibrate on keypress **on**, also in Do Not Disturb (*Vibrate in do not disturb mode*); key sound: default (off).
- Gesture typing uses Google's closed library `libjni_latinimegoogle.so` (arm64, SHA-256 `b1049983e6ac5cfc6d1c66e38959751044fad213dff0637a6cf1d2a2703e754f`): **(Max)** HeliBoard → Settings → Gesture Typing → load library → pick it (copy it to Download for this). HeliBoard keeps its own copy, so delete the file in Download afterwards. It is not open source and not stored here.

To copy them to another device: restore `heliboard-settings.zip` (next to this file; made on the S9, clipboard and learned words left out) with HeliBoard → Settings → Advanced → *Backup and restore* → Restore, then load the gesture library. Or make a fresh Backup on a configured device and Restore it on the new one. The backup also holds HeliBoard's **clipboard history**: empty its `CLIPBOARD` table (`heliboard.db` inside the zip) before restoring it elsewhere.

### Clipboard Sync (clipboard: text, images, files)

Clipboard Sync (`Clipboard Sync/`, built here) shares the clipboard with the desktop and every other device through the desktop's hub, as on the Pixel (`phone.md`, *Clipboard: Clipboard Sync*). Device name `tablet`: the hub accepts its certificate only while `tablet` is a line of `~/app/Clipboard Sync/devices` on the desktop (delete the line to revoke it). Set up over adb, from this folder, with x86-64_setup next to it:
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

**Nintendo 64 (2026-12-10)**: Mupen64Plus-Next (GLES3 build) in RetroArch's OpenGL driver, with the Philips look's
GLSL version (`retroarch/shaders_glsl/`; this device's `config/Mupen64Plus-Next/19960623 Nintendo 64.cfg` and
`.glslp`). Donkey Kong 64 holds its own 30; Super Smash Bros., a 60 fps game, 60.2–60.3. Started in Vulkan the core
hangs on the splash screen (RetroArch's switch to OpenGL), and its Vulkan renderer (ParaLLEl-RDP) reaches only
12–25 fps. The counter shows the game's own rate (30 for Donkey Kong 64, 20 for Zelda): a 60 fps game measures.
Include list: `!/19960623 Nintendo 64`.

**Dreamcast (2026-12-11)**: Flycast with the full Philips CRT (the shared preset). Skies of Arcadia holds its own 30. Include list: `!/19981127 Sega Dreamcast`.

**PSP (2026-12-11)**: PPSSPP with the PSP's colours (`handheld/color-mod/psp-color`, the shared preset). Tekken 5: Dark Resurrection holds 60.25–60.30 through its intro and its demo fights. The core reads its fonts and firmware files from `RetroArch/system/PPSSPP`: the PCs' `ppsspp-assets` (`/usr/share/ppsspp/assets`), copied there with `adb push`. Include list: `!/20041212 PlayStation Portable`.

**Nintendo Switch (2026-12-11)**: Eden, not RetroArch (*Eden* below). Super Mario Odyssey at native resolution, handheld mode (720p, the Switch's own screen): 59.9 on the title, 60.0 through the opening cutscene once its shaders were built (54.9 while Eden compiled 340 of them, first run only), 59.9–60.6 in the first scene in Cap Kingdom. Not measured further: adb's injected touches don't move Eden's on-screen sticks (its buttons respond), so the game stopped at its first camera prompt. Include list: `!/20170303 Nintendo Switch`.

**PlayStation 2 (2026-12-10)**: ARMSX2 with the full Philips CRT. Shadow of the Colossus (its opening ride, the PAL
version at 50 Hz) and Burnout 3 (attract video and title) play at normal speed, the music clean. The counter isn't the
game's rate with this core: it reads 95–114 throughout, so the sound and the game's own speed judge it.

**GameCube (2026-12-11)**: Dolphin with the fastest Philips CRT (`config/dolphin-emu/dolphin-emu.slangp` →
`config/global-fastest.slangp`). F-Zero GX's title fly-through holds 60.0–60.3 with it; with the full Philips CRT it read
39.4–55.5. Include list: `!/20010914 Nintendo GameCube`; not the Wii (left out by choice).
