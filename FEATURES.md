# Features

What these devices do, in short. All of them have it unless **bold** says which do; the Quest has only its own group.
How each one is set up: the device's guide, listed in [`README.md`](README.md).

## Privacy and network

- **Always-on VPN**: Proton VPN, with everything outside it blocked. Two exceptions: Jellyfin on the TV, and the Pixel's
  one profile on the private network, which uses Tailscale.
- **No Google**: no Play Store nor Play services **(S9, S10, tablet, TV)**; sandboxed, and only in the profiles that need
  them **(Pixel)**.
- **Debloated**: unneeded system apps removed or disabled, with the list to redo it **(S9, S10, tablet, TV)**.
- **Open-source keyboard**: HeliBoard, in English and French, with gesture typing **(all but the TV)**.

## Apps

- **Updates from the source**: Obtainium follows each open-source app's own releases.
- **One app list** shared by the S9, the S10 and the tablet, to import in one go; the TV has its own.
- **YouTube without ads**: PipePipe **(S9, S10, tablet)**, TizenTube **(TV)**.
- **Films and music** from the desktop's Jellyfin.
- **CRT look for videos**, in mpv.

## User profiles (Pixel)

- **One profile per company**, a few exceptions aside: 32 profiles, so that companies' apps don't see each other.
- **One VPN connection per profile**, so that they don't share an address.
- **Locks where they matter**: only the sensitive profiles ask for a PIN or a fingerprint.
- **Ordered for the thumb**: the most used profiles are at the bottom of the list.
- **Same home screen rule everywhere**: one page, alphabetical, packed into the bottom right corner.
- **Scripted**: a setting or a home screen can be changed in every profile by one script running on the phone.

## Made here

- **Clipboard Sync**: copy on one device or profile, paste on any other, computers included: text, images and files.
  - Cleared everywhere after 10 minutes, or an hour for files.
  - Post-quantum encryption, and a certificate per device that can be revoked.
- **Brightness Sync**: every profile keeps the brightness set in the last one **(Pixel)**.
- **Pi Remote**: start, follow and stop coding agent sessions on the desktop, the ones open in its terminals included
  **(Pixel)**.
- **adb Tunnel**: the phone's adb on the desktop, whatever the network or the profile in front **(Pixel)**.

## Computers from the phone (Pixel)

- **Private network**: one profile is on the same Headscale network as the computers.
- **Remote screens** of the four computers, with aFreeRDP.
- **SSH** to them, from Acode's terminal.

## Games

- **Same library everywhere**: the desktop sends each device only the platforms it plays at full speed.
- **Same saves everywhere**, computers included, through Syncthing.
- **Platforms**: arcade, Famicom, Mega Drive, Super Famicom, Game Boy Color and Game Boy Advance.
  - Game Boy **(all but the S9)**, PlayStation and DS **(all but the TV)**.
  - N64, Dreamcast, PS2, GameCube, PSP, 3DS and Switch **(tablet)**.
- **Faithful looks**: a flat Philips CRT with rounded corners for consoles and each handheld's own screen, in the best version that holds
  full speed on that device.
- **Game lists made by the desktop**, in release order, updated within minutes.
- **Same controls everywhere**: buttons by position, Start + Select quits, Down + Select opens the menu.
- **8BitDo FlipPad layout**: the DS screens and vertical arcade games sit above the controller **(Pixel, S9, S10)**.
- **GPU watcher**: raises the GPU's clock while RetroArch is on screen, against missed frames **(S9, S10)**.

## TV

- **Own home screen**: ltvL, with five favourite apps; the others are in its app list.
- **Picture mode follows the game**: Game while RetroArch is in front, Custom for the rest.
- **Untouched sound**: Dolby (Atmos and TrueHD included) and DTS go as they are to the soundbar.
- **Tied to the 5 GHz Wi-Fi**, so that 4K films don't stop to buffer.
- **Remapped remote**: its buttons open the apps used here.
- **Tells the legion when it wakes**, so the legion's picture comes back with it.

## Battery and screen

- **Charge limit** **(all but the TV)**.
- **Warmer screen at night**, on a fixed schedule that needs no location **(all but the TV)**.

## Quest

- **Offline**: Wi-Fi and Bluetooth off; Wi-Fi comes on only for system updates.
- **Debloated**: 27 of Meta's own apps disabled.
