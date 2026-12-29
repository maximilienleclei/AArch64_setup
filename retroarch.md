# RetroArch on the Android devices: install and set up

The steps every Android device's RetroArch goes through, in order: the S9, the S10, the tablet and the
Pixel (profile 25) run *RetroArch (AArch64)* (`com.retroarch.aarch64`); the Sony TV runs the 32-bit
`com.retroarch`, with its own notes in `tv.md`. What each device chose (its platforms, cores, presets and
their measurements) is in its own file, *RetroArch*; what is shared with the PCs (the config folder, the
ladders of presets) in its *Shared RetroArch settings*.

Over adb, RetroArch's menu takes taps and, on some devices only, key presses (arrows, Enter); its search
box (the magnifier) opens RetroArch's own keyboard, which takes taps on its keys, not `input text`.

## 1. Syncthing first

1. Syncthing-Fork with the device's two folders (its file, *Syncthing-Fork*): RetroArch's (Send &
   Receive) and the game library's (Receive Only).
2. RetroArch's folder ignores x86-64_setup's `config/app/Syncthing/RetroArch.stignore`: `adb push` it to
   `<RetroArch folder>/.stignore`; in a profile adb can't write (the Pixel's 25), paste its patterns (its
   lines but the `//` comments) into Syncthing-Fork → the folder → Edit Folder → *Ignore Patterns*
   (Clipboard Sync brings them; in the field select all, then tap the keyboard's clipboard chip), then ✓.
   It leaves out what is each device's own: the shader presets, the DS games' picture, PPSSPP's files.
3. The game library's include list (`library/<device>.stignore`, pushed as `library/README.md` says; why each
   line, its file, *Which games come here*): only the platforms this device plays.
4. **Wait until RetroArch's folder is Up to Date before starting any game.** Until then the device lacks
   the BIOS files (`system/`: `disksys.rom`, `syscard3.pce`, `scph550x.bin`, `bios7.bin`, `bios9.bin`,
   `firmware.bin`, `gba_bios.bin`), so those games don't start, and the saves: a game started without its
   save writes a blank one, newer, which Syncthing then sends to every device in place of the real one.

## 2. RetroArch and its storage access

1. Install *RetroArch (AArch64)* with Obtainium (its file, *Apps*).
2. Allow its storage access (Settings → Apps → RetroArch → Permissions → *Files and media*: *Allow
   management of all files*; over adb `appops set [--user N] com.retroarch.aarch64 MANAGE_EXTERNAL_STORAGE
   allow`). Without it RetroArch has no cores and Online Updater → Core Downloader lists *No Entries*.
3. Its folders (Settings → Directory) are the synced `RetroArch` folder's (`config`, `saves`, `states`,
   `system`, `shaders`); a fresh install sets them itself when the folder is `/storage/emulated/<user>/RetroArch`.

## 3. Cores

One per platform, the PCs' (x86-64_setup's `config/emulator.toml`), and only for the platforms the
device plays. Online Updater → Core Downloader → search, then the entry:

| Platform | Core Downloader entry | Not |
|---|---|---|
| Arcade | Arcade (MAME/Arcade) | Multi (MAME/MESS): a black screen here; the MAME 20xx ones |
| Family Computer | Nintendo - NES / Famicom (Mesen) | Mesen-S |
| Mega Drive | Sega - MS/GG/MD/CD (Genesis Plus GX) | Genesis Plus GX Wide, BlastEm |
| Game Boy, Game Boy Color | Nintendo - Game Boy / Color (SameBoy) | Gambatte |
| Super Famicom | Nintendo - SNES / SFC (Snes9x) | Snes9x 2002, 2005, 2010 |
| PlayStation | Sony - PlayStation (SwanStation) | |
| Game Boy Advance | Nintendo - Game Boy Advance (mGBA) | |
| Nintendo DS | Nintendo - DS (melonDS DS) | melonDS |

The 3DS's core, Azahar, isn't in the Core Downloader: its releases
(`https://github.com/azahar-emu/azahar/releases`) carry `azahar-libretro-android-arm64-v8a-<version>.zip`;
put the `azahar_libretro.so` it holds, renamed `azahar_libretro_android.so`, in RetroArch's
`downloads` folder (`adb push`), then Load Core → *Install or Restore a Core* → that file. Installed cores
show `[#]` in the Core Downloader; Settings → Core → Manage Cores deletes one.

Over adb, start RetroArch through its launcher, `am start [--user N] -n
com.retroarch.aarch64/com.retroarch.browser.mainmenu.MainMenuActivity`: started at
`RetroActivityFuture` directly, it runs on a blank default configuration (no cores, no folders, Core
Downloader *No Entries*), which looks like a broken install and isn't one.

## 4. Settings

RetroArch saves its settings when it quits from its menu (*Quit*; a force stop saves nothing) and only if
no override is active: every core used has one (the shared `config/<Core>/<Core>.cfg`, no save states),
so a setting changed with a game loaded is lost (*Not saving. Overrides active.*, even with Configuration
File → Save). Change them from the main menu with no game, then Quit. The one that needs a running core
(Video Shaders) takes a core without an override: the *2048* core (Core Downloader), Load Core → 2048 →
Start Core, the Quick Menu (the on-screen controls' RetroArch button), then Quit; delete 2048 after.

| Setting | Where | Over adb (`retroarch.cfg`, RetroArch stopped) |
|---|---|---|
| Video driver: Vulkan (the presets' `.slang` shaders don't run on `gl`) | Settings → Drivers → Video | `video_driver = "vulkan"` |
| Shaders on (the presets load) | Quick Menu → Shaders → Video Shaders | `video_shader_enable = "true"` |
| The menu's OK on the bottom button, Back on the right (every controller by the position of its buttons, as on the PCs) | Settings → Input → Menu Controls → Menu Swap OK and Cancel Buttons | `menu_swap_ok_cancel_buttons = "true"` (RetroArch's own default here) |
| Start + Select closes the game, at once (the combo that closes every game, on the PCs too) | Settings → Input → Hotkeys → Quit (Controller Combo), and Settings → Input → *Confirm Quit/Close/Reset* off (RetroArch's default is on) | `input_quit_gamepad_combo = "4"`, `quit_press_twice = "false"` |
| Down + Select opens the menu (as on the PCs) | Settings → Input → Hotkeys → Menu Toggle (Controller Combo) | `input_menu_toggle_gamepad_combo = "9"` |
| The controller profiles from the shared folder: RetroArch's own Android ones (copied from its APK, `assets/autoconfig/android/`) and the 8BitDo FlipPad's, which RetroArch lacks (its buttons come by their labels, Nintendo's; x86-64_setup's `config/app/RetroArch/shared/autoconfig/android/`) | Settings → Directory → Controller Profiles | `joypad_autoconfig_dir = "/storage/emulated/0/RetroArch/config/autoconfig"` (RetroArch reads only its `android/` folder; set on the S9 and the S10; on the Pixel, in profile 25, through the menu: in its folder browser, *Parent Directory* up past `/` to the list of places, `/storage/emulated/25/RetroArch` → `config` → `autoconfig` → *Use This Directory*, then *Quit*) |
| No on-screen controls (the 8BitDo FlipPad's buttons play) | Settings → User Interface → On-Screen Overlay → Display Overlay | `input_overlay_enable = "false"` |
| No save states | the shared overrides; the device's own config too | x86-64_setup's `config/app/RetroArch/no-save-states.cfg`'s lines |
| The Playlists tab holds only the platforms, so more of them sit above the 8BitDo FlipPad (the phones: the S9, the S10, the Pixel) | Settings → User Interface → Menu Item Visibility: History, Favourites, Images, Import Content, Explore off, Contentless Cores *Off* | `content_show_history = "false"`, `content_show_favorites = "false"`, `content_show_images = "false"`, `content_show_add_entry = "0"`, `content_show_contentless_cores = "0"`, `content_show_explore = "false"` |
| RetroArch opens on the Playlists tab (the phones and the tablet) | Settings → User Interface → Startup Page → Playlists | `menu_startup_page = "5"` (0 Main Menu, 1 History, 2 Favourites, 3 Contentless Cores, 4 Explore, 5 Playlists) |
| The Main Menu holds Net-play, Online Updater and Quit only (the phones) | Settings → User Interface → Menu Item Visibility → Main Menu: Load Core, Load Content, Information, Configuration File off | `menu_show_load_core = "false"`, `menu_show_load_content = "false"`, `menu_show_information = "false"`, `menu_show_configurations = "false"` |
| No box-art frame beside each game (the desktop's playlists have no pictures; the phones) | Settings → User Interface → Appearance → Thumbnails view (portrait and landscape): Disabled | `materialui_thumbnail_view_portrait = "0"`, `materialui_thumbnail_view_landscape = "0"` |
| Each game one line, its name: no core, runtime or last played under it (the phones) | Settings → Playlists → Show Playlist Sub-Labels: off | `playlist_show_sublabels = "false"` |
| A game's menu holds Run only (every device: the lists are the desktop's, nothing to rename, remove or associate) | Settings → Playlists: Allow to Rename Entries off, Allow to Remove Entries *Off*; Settings → User Interface → Menu Item Visibility → Quick Menu: Add to Favourites, Set Core Association, Reset Core Association, Download Thumbnails, Information off | `playlist_entry_rename = "false"`, `playlist_entry_remove_enable = "0"`, `quick_menu_show_add_to_favorites = "false"`, `quick_menu_show_set_core_association = "false"`, `quick_menu_show_reset_core_association = "false"`, `quick_menu_show_download_thumbnails = "false"`, `quick_menu_show_information = "false"` |
| A game starts as it is chosen, no Run menu in between (every device) | Settings → Playlists → Single-Click Playlists: on (holding OK and pressing the D-Pad still opens the Run menu) | `menu_singleclick_playlists = "true"` |
| The games' lists are the desktop's (below, *Playlists*) | Settings → Directory → Playlists | `playlist_directory = "<RetroArch folder>/device_playlists/<device>"` (`<device>`: its Syncthing name, `s9`, `s10`, `tablet`, `phone`, `tv`; in the Pixel's profile 25 through the menu's folder browser, as the controller profiles) |

In the games, every controller (the FlipPad, a Switch Pro controller) plays by the position of its buttons, as an Xbox
controller's, and the Nintendo platforms have Nintendo's A on the bottom button: the shared remaps
(`config/remaps/<Core>/<Core>.rmp`, x86-64_setup's `config/app/RetroArch/shared/remaps/`) do it, through Syncthing,
nothing to set here but the remap folder, `config/remaps` (`input_remapping_directory`, the default).

`retroarch.cfg` is `/storage/emulated/<user>/Android/data/com.retroarch.aarch64/files/retroarch.cfg`;
adb writes it on the S9, the S10 and the tablet, not in the Pixel's profile 25 (the menu, then).

### Playlists

The desktop writes each device's playlists (x86-64_setup's Digital Play Interface,
`play/android_playlists.py`, every 5 minutes) into the synced RetroArch folder's `device_playlists/<device>/`, one per
platform, named as its library folder (`19941203 PlayStation`), and on the phones five blank ones after them, and five blank games after the games of a playlist of 9 or more (names of no-break spaces: room to scroll the last ones above the 8BitDo FlipPad; a blank game plays nothing): the games it sends that the device's include list
(`library/<device>.stignore`) lets through, each labelled with its release date and its name as the
desktop's game list spells it (`1987-01-14 Zelda II: The Adventure of Link`, with a real `:`: the file
names have `∶`, which RetroArch's menu font lacks), in release order, with the device's own path to the file
and the core that plays it (`/data/user/<user>/<package>/cores/<core>_libretro_android.so`). A game the desktop
keeps or lets go is in or out of the list within minutes; its file can take longer to come. Don't scan the
content folder (Import Content) here: that writes RetroArch's own lists into the same folder, beside these.
RetroArch keeps its History (and Favourites) in that folder's `builtin/` and its play times in its `logs/`:
the device's own, which Syncthing leaves out (`RetroArch.stignore`) and the desktop doesn't touch. When the
folder was set, the History the device had (`playlists/builtin/content_history.lpl`) was copied there.

## 5. Presets, measured

Each device keeps its own shader presets (`config/global.slangp`, `config/<Core>/*.slangp`): start from
the PCs' (x86-64_setup's `config/app/RetroArch/shared/`), measure one game per platform, step down the
ladders (*Shared RetroArch settings*) where it misses full speed (no dips, below), record them in the
device's file, and keep a copy of its files in `retroarch/<device>/config/` (this repository; `retroarch/README.md`). Put a preset in place with `adb push <file> "<RetroArch folder>/config/<Core>/"`; in a
profile adb can't write, through the media index: `content insert --user 25 --uri
content://media/external/file --bind _display_name:s:<name> --bind relative_path:s:RetroArch/config/<Core>/`,
then the file pushed to `/data/local/tmp/` and, in `adb shell`, `content write --user 25 --uri
content://media/external/file/<id> < /data/local/tmp/<file>` (`<id>` from `content query --user 25 --uri
content://media/external/file --projection _id --where "_data='<path>'"`): piped in through `adb exec-in`, the
write ends without an error and writes nothing (2026-12-13). Profile 25 must be the one in front: it can't run
in the background (phone.md, *25 – RetroArch*).

A game that costs more than its platform's measured one (a Super Famicom game with an extra chip, say)
gets a game preset of its own, one rung down: `config/<Core>/<the game's file name, without its extension>.slangp` (RetroArch
loads it for that game, over the core's and `global.slangp`), e.g. `#reference
"../../shaders/shaders_slang/crt/zfast-crt.slangp"`. Android's Syncthing writes a `:` of a
file name as `∶` (U+2236), so the game's file and its preset carry `∶` there
(`Super Mario RPG∶ Legend of the Seven Stars.slangp`).

Full speed means **no dips**: a game runs at least 25% above its own rate uncapped (75 fps for a 60 Hz
game, 68 for Midway's 54.7 Hz boards, 51 for Star Wars, which MAME runs at 41.0 Hz), or holds a steady
60 in the sustained test below. A platform or game that doesn't stays off the device (its include list).
Only faithful looks (2026-12-10): a platform's real look (the Philips CRT, a handheld's own screen) or that look's fast
version (the Philips CRT's fast and fastest, `authentic_gbc_fast`); never a generic stand-in, the zfast family
(`crt/zfast-crt`, `handheld/zfast-lcd`): a platform none of those holds on a device stays off it.
On the S9 and the S10 the uncapped rate doesn't vouch for a **look**: capped, Android lets their GPU sink
to a low clock between frames, so a shader that runs far above 75 uncapped can miss 60 at the game's own
speed (Sonic with the fastest Philips CRT: 103–121 uncapped, 48 capped, 2026-12-10). There a look is
judged capped with the GPU watcher running (below): a reading every 30 s for 5 minutes, RetroArch's counter
and SurfaceFlinger's frame times (late frames: gaps over 25 ms), and over 15 minutes for a look that
heats the GPU, since heat lowers its clock (the thermal limit on the G3D sensor: the S10 from 65 °C, held
at 88; the S9 from 80, held at 88). The other devices' uncapped figures agreed with their capped runs (the
Pixel, the TV and the MacBook checked on 2026-12-10).

**GPU watcher** (the S9 and the S10): `gpu-watch.sh` (this repository), run as root from
`/data/local/tmp`, raises the GPU's minimum clock (`/sys/kernel/gpu/gpu_min_clock`) while RetroArch is the
app in front, to the floor of the core it runs, and gives the lowest step back when RetroArch leaves. The
power service (`/vendor/etc/powerhint.json`) writes the minimum back whenever an app starts or the screen
or a controller is touched (every few seconds in play, to 156 or 377 MHz, and each time the sound chops),
so the watcher looks for RetroArch every second and, while it is in front, puts the floor back within 0.1 s; only root writes it, and nothing else raises it (the
governors, the Mali driver's `highspeed_clock`, RetroArch's sustained performance mode; the power
service's *expensive rendering* mode reaches 572 MHz on the S10 but 338 on the S9, and turns itself off).
The floors: on the S10 572 MHz of its 702, and 702 for the Mega Drive core (Genesis Plus GX);
on the S9 its top, 572, for every core. The maximum stays the top of the table, and heat
still lowers it. Root is adb's: at every boot Termux:Boot runs `gpu-boot.sh` (Termux's
`~/.termux/boot/`), which connects Termux's adb to the phone's own adbd (127.0.0.1:5555, *Rooted
debugging* on), restarts adbd as root and starts the watcher. adbd then stays root until the next restart:
back to the shell user (`adb unroot`), it would end the watcher. One copy only (its PID in
`/data/local/tmp/gpu-watch.pid`); its log is `/data/local/tmp/gpu-watch.log`, the boot script's is
Termux's `~/gpu-boot.log`. A frequency in `/data/local/tmp/gpu-floor` replaces every floor while the file
exists (for measuring). Being root and always running, it also answers Clipboard Sync's log-access prompt
(phone.md, *Clipboard Sync*), shown after each restart: every 2 s it looks at the window in front
(`dumpsys window displays`), and on that prompt, for Clipboard Sync only (its title read through
`uiautomator dump`), taps *Allow one-time access*; another app's prompt is left alone. Set up from a PC with `./gpu-watch-setup.sh <adb serial>` (adb as root): it
installs Termux and Termux:Boot (their GitHub builds, debuggable, so `run-as com.termux` reaches Termux's
files), unpacks Termux's bootstrap, installs adb in Termux from packages downloaded on the PC (Termux's
`apt` can't resolve names through `run-as`), authorises Termux's adb key, puts the two scripts in place and
runs the boot script once, which also takes Termux:Boot out of the *stopped* state of a never-opened app.
Where the system rewrites `/data/misc/adb/adb_keys` (the S9's /e/OS), the key is accepted on the
*Allow USB debugging* prompt, which the script taps after checking its fingerprint. Run it again after
changing either script.

Measuring:

- `./retroarch-fps.sh <adb serial> <core> "<platform folder>/<game>"`: the frame rate from SurfaceFlinger,
  the game started with a copy of the device's settings whose saves go to a folder of its own (deleted
  after), so a run never writes a save. Works on the S9 and the S10. Capped at the screen's 60: it only
  says the game keeps up now, not how much room is left.
- **Uncapped**, the real rate: a copy of the device's `retroarch.cfg` with `video_vsync = "false"`,
  `audio_sync = "false"`, `fps_show = "true"` and the saves sent to a scratch folder (as
  `retroarch-fps.sh` does), the game started with it (`CONFIGFILE`, below); RetroArch's counter
  (top right, on a screenshot 35 s in) then shows how fast the device can go, above the screen's
  refresh. Works on the S9, the S10, the tablet and the Pixel; not on the TV, whose Vulkan driver keeps
  waiting for vsync (stuck at 60).
- **The TV**: unlimited fast-forward through RetroArch's network commands: `network_cmd_enable = "true"`
  and `fastforward_ratio = "0.0"` in the copy, then `echo -n FAST_FORWARD | nc -u -w1 127.0.0.1 55355`
  on the TV, and read the counter. It measures the emulation's spare power, not the shader's: a shader
  costs the same every frame, and the TV holds every look at 60.
- **Sustained**, for games whose cost varies (extra chips, 3D, MAME's circuit-drawn machines): the normal
  capped settings with the counter on, read every 30 s for 5–15 minutes; any reading under about 59 is a
  dip. An uncapped reading is one moment and can catch a quiet one (Super Mario RPG read 124 on the S9
  during a black intro screen).
- On the Pixel, uncapped readings late in a 40-minute run fell below its capped ones (the Tensor heats
  up and slows down): heavy games are judged there by sustained capped runs.
- Where SurfaceFlinger lists no RetroArch layer (the tablet, the TV, the Pixel's profile 25), the
  counter is Settings → User Interface → On-Screen Notifications → Notification Visibility → *Display
  Frame-rate* (`fps_show = "true"`); off again after. Start the game with `am start [--user N] -n
  com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture -e ROM <game> -e LIBRETRO
  /data/user/<N>/com.retroarch.aarch64/cores/<core>_libretro_android.so -e CONFIGFILE <its retroarch.cfg>
  -e QUITFOCUS ''`: without `CONFIGFILE`, RetroArch starts with its defaults (no shaders, the on-screen
  controls). A run with the device's own `retroarch.cfg` writes saves: only once the device's saves are
  synced (step 1.4); a copy with the saves sent to a scratch folder writes none.
- In the Pixel's profile 25, adb can't write files, but the media index can: `content write --user 25
  --uri content://media/external/file/<id>` (and `content read`) writes and reads the config copies,
  the presets and the content folder's `.stignore` (the include list) alike (`<id>`: §5's `content query`).

No Xbox 360 on these devices: RetroArch for Android has no core for it, and the separate Xenia-based app, Xendroid+, names the tablet's Snapdragon 8 Gen 2 its bare minimum (on it, reports have Call of Duty 4 dipping to about 25 fps and Fable II at about 15, 2026-12-11). The desktop and the legion play it. No PS3 either: no Android RetroArch core, and the separate apps (aPS3e, ARMSX3) put the tablet's chip near their minimum, even for light games; the library's are among the PS3's heaviest (2026-12-11).

No Killer Instinct (`kinst.zip`, its hard disk image in the `kinst` folder): MAME runs it at 30–37 fps uncapped on the
tablet, the strongest of these devices, and the same without a shader, so the processor misses, not the look
(its attract mode, 2026-12-29). Every device's include list leaves both out.

## 6. The DS on a phone with the FlipPad

The FlipPad covers the phone's lower part: both DS screens go above it, a content folder override
`config/melonDS DS/20041121 Nintendo DS.cfg` (each device's own): `aspect_ratio_index = "23"` (custom),
`custom_viewport_width`/`custom_viewport_height` in the DS's 2:3, as large as fits above the pad,
`custom_viewport_x = "0"` (RetroArch centres a custom area and adds x to it), `custom_viewport_y = "0"`.
Find the pad's edge on a screen with text (the Wireless debugging page, Settings) and `uiautomator dump`
or a screenshot; set it, start a DS game, and adjust with the pad on.

The vertical arcade games (MAME reports their aspect as 0.750: `[Core] Geometry: …, Aspect: 0.750` in
RetroArch's log, with `log_to_file` and `log_verbosity` on) fill a portrait screen's width, which makes
their picture taller than the space above the pad: the bottom of the playfield goes under it. Each gets a
game override, `config/MAME/<game>.cfg` (each phone's own, x86-64_setup's `RetroArch.stignore`), the
same custom area in 3:4, as tall as the DS's: the S10 1350×1800, the S9 1386×1848, the Pixel 1035×1380.
The library's vertical games: `centiped`, `dkong`, `frogger`, `galaga`, `invaders`, `mspacman`,
`puckman`, `qbert` (Mario Bros., Asteroids, Defender and the others are horizontal). A vertical game
added to the library gets its file on each phone that plays the arcade (the S9, the S10 and the Pixel's
profile 25). The files are in `retroarch/<device>/config/MAME/`.
