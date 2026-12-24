# OpenGL (GLSL) versions of the CRT looks, for the N64 on Android

RetroArch's N64 core (Mupen64Plus-Next, GLideN64) draws with OpenGL. On the PCs RetroArch then runs its
`glcore` driver, which loads the slang presets every other platform uses. RetroArch for Android has no
`glcore`: its `gl` driver loads only GLSL shaders, so the N64 there needs GLSL versions of the looks.

| Folder | Look | Used by |
|---|---|---|
| `philips/` | the Philips 27PS55 by Syboxez (crt-guest-advanced-hd), `warpX 0`, `warpY 0` (a flat screen) | the tablet |
| `philips-fastest/` | the same settings on crt-guest-advanced-fastest (`tools/convert_fastest.py`) | none: the TV crackles with it (Donkey Kong 64 28.7 of its 30) |

`philips/` was converted from libretro's slang-shaders with `tools/convert.py` (`convert.py <slang-shaders
root> <output dir>`, by text: pass by pass, RetroArch's GLSL names, GLSL ES 3.00 fixes). On a PC it matches the
slang original within 2/255 per channel (same frame, `gl` against `glcore`). It differs from it in:

- the afterglow pass isn't run: the preset's `AS = 0` multiplies it by 0 (changing `AS` does nothing here);
- the two identical copy passes are one;
- 8-bit framebuffers (`float_framebuffer = "false"`): the tablet's GL driver (Adreno 740) can't create the
  float ones and RetroArch stops ("Failed to set up frame buffer objects").

`philips/` lives in RetroArch's shared `shaders/glsl_ports/` (the desktop's copy reaches every device). Each device
that plays the N64 has two files of its own in `config/Mupen64Plus-Next/` (x86-64_setup's `RetroArch.stignore`
keeps them there): `19960623 Nintendo 64.cfg` (`video_driver = "gl"`: the content folder's override, so the N64
starts in OpenGL; RetroArch's switch to it as the core starts hangs on the tablet) and `19960623 Nintendo 64.glslp`
(`#reference "../../shaders/glsl_ports/<look>.glslp"`).
