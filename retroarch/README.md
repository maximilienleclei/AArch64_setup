# Each Android device's RetroArch presets

The files each device keeps of its own in RetroArch's `config` folder (Syncthing leaves them out:
x86-64_setup's `RetroArch.stignore`), laid out as that folder: the shader presets (`global.slangp`,
`<Core>/*.slangp`, and a game's own preset where one game needs a lighter look than its platform: the S9's and the S10's `Snes9x/Super Mario RPG∶ Legend of the Seven Stars.slangp` and `Snes9x/Super Mario World 2∶ Yoshi's Island.slangp`, `crt/zfast-crt-curvature`) and the DS games' picture (`melonDS DS/20041121 Nintendo DS.cfg`). The tablet and the TV also keep the N64's OpenGL files (`Mupen64Plus-Next/19960623 Nintendo 64.cfg` and `.glslp`; `shaders_glsl/README.md`). Why each preset
was chosen, with its measurements, is in the device's file (*RetroArch*); how presets are chosen, in
`../retroarch.md` §5.

| Folder | Device | Its RetroArch folder |
|---|---|---|
| `s9/` | Galaxy S9 | `/storage/emulated/0/RetroArch` |
| `s10/` | Galaxy S10 | `/storage/emulated/0/RetroArch` |
| `tablet/` | Galaxy Tab S9+ | `/storage/emulated/0/RetroArch` |
| `phone/` | Pixel 8, profile 25 | `/storage/emulated/25/RetroArch` |
| `tv/` | Sony TV (`com.retroarch`) | `/storage/emulated/0/Android/media/com.retroarch/RetroArch` |

Put them back after a reinstall: `adb push <device>/config/. "<its RetroArch folder>/config/"`; on the
Pixel's profile 25, adb can't write there: each file through the media index (`../retroarch.md` §5).
A preset changed on a device is copied back here (`adb pull`), with its new measurement in the device's
file.
