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
3. The game library's include list (its file, *Which games come here*): only the platforms this device
   plays.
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
| Mark III, Game Gear | Sega - MS/GG/SG-1000 (Gearsystem) | |
| Mega Drive | Sega - MS/GG/MD/CD (Genesis Plus GX) | Genesis Plus GX Wide, BlastEm |
| Game Boy, Game Boy Color | Nintendo - Game Boy / Color (SameBoy) | Gambatte |
| Super Famicom | Nintendo - SNES / SFC (Snes9x) | Snes9x 2002, 2005, 2010 |
| PC Engine CD | NEC - PC Engine / CD (Beetle PCE FAST) | Beetle PCE |
| PlayStation | Sony - PlayStation (SwanStation) | |
| Game Boy Advance | Nintendo - Game Boy Advance (mGBA) | |
| Nintendo DS | Nintendo - DS (melonDS DS) | melonDS |

The 3DS's core, Azahar, isn't in the Core Downloader: its releases
(`https://github.com/azahar-emu/azahar/releases`) carry `azahar-libretro-android-arm64-v8a-<version>.zip`;
put the `azahar_libretro.so` it holds, renamed `azahar_libretro_android.so`, in RetroArch's
`downloads` folder (`adb push`), then Load Core → *Install or Restore a Core* → that file. Installed cores
show `[#]` in the Core Downloader; Settings → Core → Manage Cores deletes one.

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
| No on-screen controls (the 8BitDo FlipPad's buttons play) | Settings → User Interface → On-Screen Overlay → Display Overlay | `input_overlay_enable = "false"` |
| No save states | the shared overrides; the device's own config too | x86-64_setup's `config/app/RetroArch/no-save-states.cfg`'s lines |

`retroarch.cfg` is `/storage/emulated/<user>/Android/data/com.retroarch.aarch64/files/retroarch.cfg`;
adb writes it on the S9, the S10 and the tablet, not in the Pixel's profile 25 (the menu, then).

## 5. Presets, measured

Each device keeps its own shader presets (`config/global.slangp`, `config/<Core>/*.slangp`): start from
the PCs' (x86-64_setup's `config/app/RetroArch/shared/`), measure one game per platform, step down the
ladders (*Shared RetroArch settings*) where it misses full speed (58.5 fps or more), record them in the
device's file, and keep a copy of its files in `retroarch/<device>/config/` (this repository; `retroarch/README.md`). Put a preset in place with `adb push <file> "<RetroArch folder>/config/<Core>/"`; in a
profile adb can't write, through the media index: `content insert --user 25 --uri
content://media/external/file --bind _display_name:s:<name> --bind relative_path:s:RetroArch/config/<Core>/`,
then `adb exec-in "content write --user 25 --uri content://media/external/file/<id>" < <file>` (`<id>` from
`content query --user 25 --uri content://media/external/file --projection _id --where "_data='<path>'"`).

Measuring:

- `./retroarch-fps.sh <adb serial> <core> "<platform folder>/<game>"`: the frame rate from SurfaceFlinger,
  the game started with a copy of the device's settings whose saves go to a folder of its own (deleted
  after), so a run never writes a save. Works on the S9 and the S10.
- Where SurfaceFlinger lists no RetroArch layer (the tablet, the TV, the Pixel's profile 25): RetroArch's
  own counter, Settings → User Interface → On-Screen Notifications → Notification Visibility → *Display
  Frame-rate* (`fps_show = "true"`), read on a screenshot (top right) 35 s into the game; off again after.
  Start the game with `am start [--user N] -n com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture
  -e ROM <game> -e LIBRETRO /data/user/<N>/com.retroarch.aarch64/cores/<core>_libretro_android.so
  -e CONFIGFILE <its retroarch.cfg> -e QUITFOCUS ''`: without `CONFIGFILE`, RetroArch starts with its
  defaults (no shaders, the on-screen controls). Such a run writes saves: run it only once the device's
  saves are synced (step 1.4).

## 6. The DS on a phone with the FlipPad

The FlipPad covers the phone's lower part: both DS screens go above it, a content folder override
`config/melonDS DS/20041121 Nintendo DS.cfg` (each device's own): `aspect_ratio_index = "23"` (custom),
`custom_viewport_width`/`custom_viewport_height` in the DS's 2:3, as large as fits above the pad,
`custom_viewport_x = "0"` (RetroArch centres a custom area and adds x to it), `custom_viewport_y = "0"`.
Find the pad's edge on a screen with text (the Wireless debugging page, Settings) and `uiautomator dump`
or a screenshot; set it, start a DS game, and adjust with the pad on.
