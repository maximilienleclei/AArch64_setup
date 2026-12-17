# AArch64_setup

How my Android devices are set up, written down precisely enough to rebuild each one after a loss or a reset: apps and
where they come from, settings, removed bloat, and the few small apps and scripts I had to write myself.

<div align="center">

[<img src="screenshot.webp" width="300" alt="The Pixel's user profiles, one per company, with a clip just received from a computer">](screenshot.webp)

</div>

| Device | System | Guide |
| --- | --- | --- |
| Pixel 8 | GrapheneOS (Android 17), 32 user profiles | [`phone.md`](phone.md) |
| Galaxy S9 | /e/OS (Android 15) | [`s9.md`](s9.md) |
| Galaxy S10 | LineageOS (Android 16) | [`s10.md`](s10.md) |
| Galaxy Tab S9+ | One UI (Android 16), without Google | [`tablet.md`](tablet.md) |
| Sony BRAVIA XR-65X90L | Google TV (Android 12, 32-bit), almost without Google | [`tv.md`](tv.md) |
| Meta Quest 2 | Meta Horizon OS (Android 14) | [`quest.md`](quest.md) |

It goes with [x86-64_setup](https://codeberg.org/maximilienleclei/x86-64_setup), the operating system of my four
computers. Its `desktop` is the hub: it keeps the clipboard, the saves and the game library that these devices share.

**This is my setup, not a product.** My domain, addresses, device names and choices are hardcoded, and will stay so.
Read it, take pieces of it, or fork/clone it and make it yours.

> [!WARNING]
> **Don't run a guide's commands as is on another device.** The lists of removed and disabled system apps were made for
> one model on one version of its system: elsewhere they can break something you need.

<a id="adb"></a>

> [!WARNING]
> **This setup depends on adb, a development interface, and leaves it on.** Know what you accept before enabling it:
>
> - A computer you *Always allow* keeps its access. It can install and remove apps, grant them permissions, read shared
>   files and control the screen, across the Pixel's user profiles too, and as root on the S9 and S10.
> - Whoever gets that computer's adb key (`~/.android/adbkey`), or runs code as you there, gets the same. So does the
>   coding agent you point at these devices.
> - Port 5555, which the guides open on all but the Quest, asks for an authorized key but isn't encrypted, unlike
>   Wireless debugging: only use it on a network you trust.
> - The S9 and S10 have no PIN here: anyone holding one can authorize another computer. On both, Termux has
>   an authorized key too, for the GPU watcher: whatever runs in it has root.
>
> Only allow a computer you control. To end the access: Developer options → *Revoke USB debugging authorisations*, then
> turn debugging off. What runs over adb stops with it: adb Tunnel, and the GPU watcher.

## How it works

- **Guides, not an installer.** Android can't be rebuilt from a script as a computer can, so each device has a file that
  says how it is now, with the commands that get it there.
- **Made for a coding agent with adb.** The agent does what adb allows, taps on the screen included. The steps that need
  me (a password, a sign-in, the screen) are marked **(Max)**. [`AGENTS.md`](AGENTS.md) holds what agents learned the
  hard way about driving these devices.
- **Open source first**, installed and updated from each project's own releases by Obtainium. The lists of apps can be
  imported: [S9, S10 and tablet](s9-s10-tablet-obtainium.json), [TV](tv-obtainium.json).
- **No secrets here.** Passwords, keys and certificates stay out of the repository; the guides say where each one goes.

## Worth picking out individually

| What | Where |
| --- | --- |
| A clipboard shared by every device and every user profile: text, images and files | [`Clipboard Sync/`](Clipboard%20Sync/) |
| One screen brightness for every user profile | [`Brightness Sync/`](Brightness%20Sync/) |
| Coding agent sessions on a computer, from the phone | [`Pi Remote/`](Pi%20Remote/) |
| The phone's adb on a computer, wherever the phone is | [`adb Tunnel/`](adb%20Tunnel/) |
| One user profile per company, and how to script them all over adb | [`phone.md`](phone.md), [`profile-script-lib.sh`](profile-script-lib.sh), [`profile-home-lib.sh`](profile-home-lib.sh) |
| Faithful CRT and handheld looks in RetroArch, measured on each device, and on Jellyfin through mpv | [`retroarch.md`](retroarch.md), [`retroarch/`](retroarch/), [`tv-mpv-crt.glsl`](tv-mpv-crt.glsl) |
| A TV that switches its picture mode for games, and bitstreams Dolby and DTS from Jellyfin | [`tv.md`](tv.md) |

Brightness Sync works by itself. The other three apps each need their other half, which runs on a computer:

| App | Its other half, in x86-64_setup |
| --- | --- |
| Clipboard Sync | [`config/app/Clipboard Sync/`](https://codeberg.org/maximilienleclei/x86-64_setup/src/branch/main/config/app/Clipboard%20Sync) |
| Pi Remote | [`config/app/Pi/`](https://codeberg.org/maximilienleclei/x86-64_setup/src/branch/main/config/app/Pi) |
| adb Tunnel | [`config/app/adb Tunnel/`](https://codeberg.org/maximilienleclei/x86-64_setup/src/branch/main/config/app/adb%20Tunnel) |

There are no APKs to download. Each app's `build.sh` makes one with a JDK and the Android SDK, without Gradle, and signs
it with a key it creates the first time: keep that key, or you can't update the app.

## If you fork it

Point your coding agent at [`AGENTS.md`](AGENTS.md), and replace:

1. `leclei.net`, with the address your devices reach your computer at.
2. The home network's `192.168.2.x` addresses.
3. The Pixel's serial number in [`AGENTS.md`](AGENTS.md).
4. The game lists in [`library/`](library/), and RetroArch's presets if your devices aren't these.

## Documentation

- [`FEATURES.md`](FEATURES.md): everything these devices do, in short.
- The device guides in the table at the top.
- [`retroarch.md`](retroarch.md): RetroArch on all of them but the Quest, from installation to measured presets.

## License

[0BSD](LICENSE): do what you want with it, without warranty. Parts that come from other projects keep their own
licenses: the CRT shaders ([`tv-mpv-crt.glsl`](tv-mpv-crt.glsl) and
[`retroarch/shaders_glsl/`](retroarch/shaders_glsl/)) are GPL-2.0-or-later.
