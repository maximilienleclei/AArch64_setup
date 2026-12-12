# Each Android device's game library include list

The game library's folder (`consume#play#digital#content`, Receive Only) holds every game the desktop
keeps; each device's `.stignore` in it, device-local (Syncthing doesn't sync it), lets through only the
platforms that device plays at full speed, and leaves out the games that miss it there. Why each line
is there, with its measurements, is in the device's file (*Which games come here*).

| File | Device | Its library folder |
|---|---|---|
| `s9.stignore` | Galaxy S9 | `/storage/emulated/0/consume#play#digital#content` |
| `s10.stignore` | Galaxy S10 | `/storage/emulated/0/consume#play#digital#content` |
| `tablet.stignore` | Galaxy Tab S9+ | `/storage/emulated/0/consume#play#digital#content` |
| `phone.stignore` | Pixel 8, profile 25 | `/storage/emulated/25/consume#play#digital#content` |
| `tv.stignore` | Sony TV | `/storage/emulated/0/consume#play#digital#content` |

Put one on its device: `adb push <device>.stignore "<its library folder>/.stignore"`, then Syncthing-Fork
→ the folder → *Rescan*. On the Pixel's profile 25, adb can't write there: through the media index
(`../retroarch.md` §5; `content write` doesn't truncate, so a shorter file is padded to the old length
with spaces at its end). Check one: `adb shell cat "<its library folder>/.stignore" | diff - <device>.stignore`.
A change is made here first, then pushed; a game a device drops goes in before its platform's `!` line
(the first matching line decides).
