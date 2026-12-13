# Phone (Pixel 8): setup map

Snapshot over adb on 2026-11-23, kept up to date since. GrapheneOS build 2026111301 (Android 17), security patch 2026-11-01, bootloader re-locked.

Use it to rebuild the phone after a loss: create the same profiles, then install each profile's apps from the source listed.

## How each profile was built

Every profile is set up the same way, in this order:

1. **Proton VPN first.** Download the APK from Proton VPN's GitHub releases. Use the same version for every profile during setup: install it once, then *Install in another user* for each new profile. Log in, turn the VPN on, and only then install anything else.
2. **Obtainium for open-source apps.** If the profile needs any open-source app, install Obtainium (APK from its GitHub releases) and add those apps through it. Proton VPN is added to Obtainium **only in the Proton profile (28)**; that one Obtainium keeps the shared Proton VPN APK up to date for all profiles.
   For updates to install by themselves (on every device): in each profile, *Install unknown apps* allowed for Obtainium (`adb shell appops get --user <N> dev.imranr.obtainium REQUEST_INSTALL_PACKAGES` says `allow`); Obtainium exempt from battery optimisation (`adb shell dumpsys deviceidle whitelist +dev.imranr.obtainium`, once per device, all profiles; without it Android put it in the *rare* or *restricted* standby bucket and its checks seldom ran); and Obtainium the installer of each app it tracks (`pm list packages -i --user <N>` shows `installer=dev.imranr.obtainium`), otherwise Android asks before every update. An app installed with adb is handed over by reinstalling its own APK: `adb shell pm install -r -i dev.imranr.obtainium --update-ownership --user <N> "$(adb shell pm path --user <N> <package> | sed 's/^package://')"` (same version, data kept). A profile that is not running checks nothing: only those allowed to run in the background (*Profile permissions and locks*) update while another one is in front.
3. **Google Play services + Google Play Store only where needed.** The two come as a pair (sandboxed, from the GrapheneOS App Store). Install them only in profiles where an app needs on-time notifications (push), map/location features or other Google APIs.
4. **Accrescent for Molly** (profile 22).
5. **Aurora Store** for every profile whose apps can be installed without a Google Play account (anonymous login).
6. **Play Store with a Google account** only where Aurora isn't enough:
   - **17 rednote:** Max's girlfriend's Google account.
   - **27 Google:** Max's own Google account.

### Known bug: profiles above ID 32

Profiles with a user ID **above 32** (here: 33 to 37) have storage problems. This is an upstream bug with an open issue thread on GitHub, expected to be fixed in the next AOSP release. Until then, use only profiles up to ID 32 for anything that needs storage, and don't delete and recreate profiles: freed IDs aren't reused, so a recreated profile gets an ID above 32. That's why the profiles above 32 hold only apps that need no shared storage (33 Hisense, 34 Epic, 35 Radio Garden, 36 Valve, 37 Alibaba), and why a profile that needs storage takes over the ID of one that doesn't, which is recreated above 32: 12 (as Indie F2P) and 18 (as Microsoft) were reused that way, and 11 and 16 are being turned into X and Bluesky (*11 – Valve*). For HeliBoard's settings in these profiles: *33 – Hisense*.

What breaks: the media database can't create files for user 33. MediaProvider logs `Xattr:user.extdbnextrowid33 not found on external storage: ... ENODATA` and every insert into `/storage/emulated/33` fails with `SQLiteException: Exception thrown by custom scalar function`. So nothing new can be saved to 33's shared storage (Download, pictures, screenshots, files an app saves there). Apps' private data works: installing an app with `pm install-existing`, signing in to Proton VPN, and ConnectLife all work. To get a file into 33, use Clipboard Sync (copy it on the desktop, then pick it in the file picker under *Clipboard Sync*), not the media-index route used elsewhere in this file.

## Profile permissions and locks

Read over adb (`dumpsys user`, `dumpsys fingerprint`, `cmd lock_settings`). Set them in Owner → Settings → System → Multiple users → <profile> (background, calls/SMS) and inside each profile → Settings → Security (lock, fingerprint).

| # | Profile | Screen lock | Fingerprints | Run in background | Calls & SMS |
|---|---|---|---|---|---|
| 0 | Owner | yes | 2 | always | yes |
| 10 | Academia | none | – | no | no |
| 11 | Valve | none | – | no | no |
| 12 | Indie F2P | none | – | no | no |
| 13 | Discord | none | – | no | no |
| 14 | Communauto | none | – | no | no |
| 15 | Taxi/Courrier | none | – | no | no |
| 16 | Alibaba | none | – | no | no |
| 17 | rednote | none | – | no | no |
| 18 | Microsoft | none | – | no | no |
| 19 | Anthropic | none | – | no | no |
| 20 | Headscale | **yes** (password) | 2 | yes | no |
| 21 | Jellyfin | none | – | no | no |
| 22 | Molly | none | – | no | no |
| 23 | Brave | **yes** | 3 | no | **yes** |
| 24 | ByteDance | none | – | no | no |
| 25 | RetroArch | none | – | no | no |
| 26 | Reddit | none | – | no | no |
| 27 | Google | none | – | no | no |
| 28 | Proton | **yes** | 2 | **yes** | **yes** |
| 29 | Meta | none | – | **yes** | no |
| 30 | D-BOX | none | – | no | no |
| 31 | Tencent | none | – | no | **yes** |
| 32 | Banking | **yes** | 2 | no | no |
| 33 | Hisense | none | – | no | no |
| 34 | Epic | none | – | yes (**Pending**: no) | no |
| 35 | Radio Garden | none | – | yes | no |
| 36 | Valve | none | – | yes (**Pending**: no) | no |
| 37 | Alibaba | none | – | yes (**Pending**: no) | no |

Profiles without a screen lock still have their own encryption, but it unlocks without any input when you switch to them. GrapheneOS also blocks the microphone for profiles running in the background (`no_record_audio`); that is automatic, not a setting.

*Run in background* is the user restriction `no_run_in_background` (shown by `dumpsys user`); only Owner's Settings can change it (`pm set-user-restriction` from adb is refused). A profile without it is stopped as soon as you switch away. At most **5 profiles run at once**, Owner and the one in front included (fixed in GrapheneOS, no setting), so 3 places are left; Proton, Meta and Headscale use them (Headscale for adb Tunnel), so none is pushed out. Nothing starts them after a restart: open each once (Proton and Headscale unlock with their password), then go back to the one in use.

**Night Light** (each profile its own): *Scheduled at a custom time*, 17:00–07:00, in every profile but 17 rednote (off, 21:00–09:00 left as found: **Pending**, on at 17:00–07:00 as the others). A fixed schedule rather than *Sunset to sunrise*, which needs location. Over adb: `settings put --user <ID> secure night_display_auto_mode 1`, `night_display_custom_start_time 61200000`, `night_display_custom_end_time 25200000` (milliseconds after midnight). **Adaptive brightness**: off in every profile (`settings put --user <ID> system screen_brightness_mode 0`, and `settings put global brightness_sync_mode 0`, which Brightness Sync carries to each profile): **Pending**, the Pixel wasn't reachable on 2026-12-12. Android's Night Light isn't available on the S9, S10 or TV; the S10 gets a night tint from its display's colour gains (s10.md, *Root watcher*).

## Profiles

Each profile's icon (the user picker, the quick settings' user button) is a coloured circle from Android's eight default colours, read off a screenshot of the user picker; several profiles share a colour.

**Order:** the user picker lists the profiles in this table's order, top to bottom. The less-used profiles are at the top on purpose: holding the phone in one hand and tapping with the thumb, the top of the list is the hardest part to reach, so the most-used profiles go at the bottom, where the thumb lands. The order comes from the order the profiles were created, so a rebuild creates them in this order.

| # | Profile | Apps installed by you | Icon colour |
|---|---|---|---|
| 0 | Owner | 2 | red (`#E46962`) |
| 10 | Academia | 8 | blue (`#4C8DF6`) |
| 11 | Valve | 8 | purple (`#AF5CF7`) |
| 12 | Indie F2P | 19 | yellow (`#FBBC04`) |
| 13 | Discord | 5 | purple (`#AF5CF7`) |
| 14 | Communauto | 6 | green (`#1EA446`) |
| 15 | Taxi/Courrier | 12 | yellow (`#FBBC04`) |
| 16 | Alibaba | 6 | red (`#E46962`) |
| 17 | rednote | 6 | pink (`#F439A0`) |
| 18 | Microsoft | 7 | blue (`#4C8DF6`) |
| 19 | Anthropic | 5 | orange (`#FA903E`) |
| 20 | Headscale | 5 | pink (`#F439A0`) |
| 21 | Jellyfin | 5 | purple (`#AF5CF7`) |
| 22 | Molly | 7 | purple (`#AF5CF7`) |
| 23 | Brave | 6 | orange (`#FA903E`) |
| 24 | ByteDance | 5 | cyan (`#4ECDE6`) |
| 25 | RetroArch | 5 | blue (`#4C8DF6`) |
| 26 | Reddit | 4 | red (`#E46962`) |
| 27 | Google | 30 | green (`#1EA446`) |
| 28 | Proton | 11 | purple (`#AF5CF7`) |
| 29 | Meta | 12 | blue (`#4C8DF6`) |
| 30 | D-BOX | 11 | orange (`#FA903E`) |
| 31 | Tencent | 25 | green (`#1EA446`) |
| 32 | Banking | 7 | yellow (`#FBBC04`) |
| 33 | Hisense | 4 | cyan (`#4ECDE6`) |
| 34 | Epic | 6 | **Pending** (read off the user picker) |
| 35 | Radio Garden | 4 | **Pending** |
| 36 | Valve | 5 | **Pending** |
| 37 | Alibaba | 5 | **Pending** |

## Home screens

Read over adb: a screenshot plus `uiautomator dump` of the launcher in each profile, switching with `am switch-user` (the five profiles with a screen lock unlocked by hand when they came up). Each switch gives the phone a new Wi-Fi address (.30, .31, .32 and so on) and wireless debugging a new port, so adb has to reconnect each time (`adb mdns services`, then `adb connect`). Launcher3 (Quickstep) uses a grid of 4 columns × 6 rows.

**The rule:** one page, no search bar, the dock empty. The apps go in alphabetical order, read left to right then top to bottom, and are packed into the bottom-right corner: the last app sits bottom right, the bottom row fills first, and an incomplete row is the top one, pushed to the right.

| # | Profile | Home screen (rows from the top; `·` = empty cell) |
|---|---|---|
| 0 | Owner | **empty** |
| 10 | Academia | row 6: Duo Mobile, Nextcloud, Outlook, Slack |
| 11 | Valve | **Pending** (X added; Steam leaving): row 6: · · · X |
| 12 | Indie F2P | **Pending** (three games moved out): row 3: AB Friends, Block Blast!, Cut the Rope, Doodle Jump; row 4: Free Fire, Free Fire MAX, Fruit Ninja, Hill Climb Racing; row 5: Ludo King, My Angela, My Tom, My Tom 2; row 6: Pou, Roblox, TempleRun, TempleRun2 |
| 13 | Discord | row 6: · · · Discord |
| 14 | Communauto | row 6: · · · Communauto |
| 15 | Taxi/Courrier | row 5: · Bolt, DiDi, DoorDash; row 6: Lyft, Skip, Uber, Uber Eats |
| 16 | Alibaba | **Pending** (Bluesky added; AliExpress and Alipay leaving): row 6: · · · Bluesky |
| 17 | rednote | row 6: · · · rednote |
| 18 | Microsoft | **Pending** (Candy Crush added): row 6: Call of Duty, Candy Crush Saga, Hearthstone, LinkedIn |
| 19 | Anthropic | row 6: · · · Claude |
| 20 | Headscale | row 6: · Acode, aFreeRDP, Pi |
| 21 | Jellyfin | row 6: · · · Jellyfin |
| 22 | Molly | row 6: · · · Molly |
| 23 | Brave | row 6: · · · Brave |
| 24 | ByteDance | row 6: · · Mobile Legends: Bang Bang, TikTok |
| 25 | RetroArch | row 5: · · RetroArch (AArch64), Syncthing-Fork; row 6 left empty on purpose: the 8BitDo FlipPad covers the bottom row (the one exception to the rule) |
| 26 | Reddit | row 6: · · · Reddit |
| 27 | Google | row 1: · · Bloons TD 6, Calendar; row 2: Chargemap, Chrome, Docs, Drive; row 3: Gemini, Geometry Dash, Gmail, Google Earth; row 4: Maps, Meet, Minecraft, Mini Metro; row 5: Sheets, Slides, Stardew Valley, Terraria; row 6: Translate, Waze, YouTube, YT Music (no Google app or Play Store) |
| 28 | Proton | row 5: Lumo, Proton Calendar, Proton Drive, Proton Mail; row 6: Proton Meet, Proton Pass, Proton VPN, Proton Wallet |
| 29 | Meta | row 5: · Facebook, Instagram, Messenger; row 6: Meta AI, Meta Horizon, Threads, WhatsApp |
| 30 | D-BOX | row 5: · Claude, Confluence, Jira; row 6: OneNote, Outlook, Teams, Trello |
| 31 | Tencent | **Pending** (8 Ball Pool and Subway Surf added, Epic's games leaving): row 3: · 8 Ball Pool, Boom Beach, Brawl Stars; row 4: Clash of Clans, Clash Royale, Hay Day, Honor of Kings; row 5: LoR, PUBG MOBILE, Riot Mobile, Squad Busters; row 6: Subway Surf, TFT, WeChat, Wild Rift |
| 32 | Banking | row 6: BMO, PayPal, RBC Mobile, Wise |
| 33 | Hisense | row 6: · · · ConnectLife |
| 34 | Epic | **Pending** (Max places the icons; page and dock cleared): row 6: · Fall Guys, Fortnite, RL Sideswipe |
| 35 | Radio Garden | **Pending** (Max places the icon; page and dock cleared): row 6: · · · Radio Garden |
| 36 | Valve | **Pending** (Max places the icons; page and dock cleared): row 6: · · Steam, Steam Chat |
| 37 | Alibaba | **Pending** (Max places the icons; page and dock cleared): row 6: · · AliExpress, Alipay |

## Quick settings

Each profile has its own tiles, read with `adb shell settings --user <N> get secure sysui_qs_tiles` (a profile that isn't running answers too). A profile is set up by three things, and the list alone doesn't make it look right; check by looking at the panel (`adb shell cmd statusbar expand-settings`, then a screenshot), not only at the setting:

1. **Which tiles, in order:** with the profile on screen, `adb shell cmd statusbar set-tiles <list>`. `settings put ... sysui_qs_tiles` is not enough: SystemUI puts its own list back while the profile is on screen.
2. **Size:** all tiles small, in two rows of four. Android saves which tiles are large apart from the list, and a new profile has Internet, Bluetooth and Do Not Disturb (*Modes*) large. With the profile on screen: `adb shell cmd statusbar set-large-tiles` (no argument: none large).
3. **State**, set per profile by tapping the tiles (read in 33): Do Not Disturb **on** (by hand, *Priority only*), Camera access and Microphone access **blocked**, Location off.

| Profiles | Tiles, in order (`sysui_qs_tiles`) |
|---|---|
| 0 Owner | Internet, Bluetooth, Mobile data, Flashlight, Camera access, Location, Microphone access, QR code scanner (`wifi,bt,cell,flashlight,cameratoggle,location,mictoggle,qr_code_scanner`) |
| 10 to 37 | Internet, Bluetooth, Do Not Disturb, Flashlight, Camera access, Location, Microphone access, QR code scanner (`wifi,bt,dnd,flashlight,cameratoggle,location,mictoggle,qr_code_scanner`): the Owner's tiles with Do Not Disturb in place of Mobile data |

## Auto-rotate

**Off** in every profile (`accelerometer_rotation` 0): each profile has its own, `adb shell settings --user <N> put system accelerometer_rotation 0` (works for a profile that isn't running).

## Other settings in every profile

The same in every secondary profile, each profile having its own (`settings put --user <ID> ...` works on a stopped one; compare a new profile with an old one with `settings list --user <ID> secure` and `system`):

| Setting | Value |
|---|---|
| Dark theme | `secure ui_night_mode 2`, `ui_night_mode_custom_type -1` |
| Night Light colour temperature | `secure night_display_color_temperature 686` (its schedule: *Profile permissions and locks*) |
| Notification dots off | `secure notification_badging 0` |
| Assistant can't read the screen | `secure assist_structure_enabled 0`, `assist_screenshot_enabled 0` |
| Bluetooth doesn't turn itself back on | `secure bluetooth_automatic_turn_on 0` |
| Battery percentage shown | `system status_bar_show_battery_percent 1` |
| Screen timeout 30 s | `system screen_off_timeout 30000` |
| Camera and microphone blocked, Location off | `cmd sensor_privacy enable <ID> camera` (and `microphone`), `secure location_mode 0` |
| Do Not Disturb on | `cmd notification set_dnd priority`, with the profile on screen |
| Disabled system apps | *Removed and disabled system apps* |

## Apps per profile

Source = the app that installed it (where to get it again). An app's APK is stored once per phone and its source is recorded per app, so "Obtainium" appears in profiles that don't have Obtainium. Obtainium itself is only in 20 Acode, 21 Jellyfin, 23 Brave, 25 RetroArch and 28 Proton. Install an app once (from Obtainium or Aurora in some profile), then enable it in every other profile listed below with *Settings → Apps → <app> → Install in another user* or `adb shell pm install-existing --user <N> <package>`. An update made in any profile updates all of them.

### 0 – Owner

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 10 – Academia

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Duo Mobile | `com.duosecurity.duomobile` | 4.122.0 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Nextcloud | `com.nextcloud.client` | 35.0.0 | Aurora Store |
| Outlook | `com.microsoft.office.outlook` | 5.2638.0 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Slack | `com.Slack` | 26.09.41.0 | Aurora Store |

### 11 – Valve

No GameNative or Steam Link (uninstalled with their data, in every profile).

**Pending:** becomes the **X** profile (X needs shared storage, and Valve doesn't: Valve moves to 36). X is already installed here. Once Max has signed in to Steam in 36 and moved the Steam Guard authenticator there: `pm uninstall --user 11` Steam and Steam Chat, rename the profile *X* (Owner → Settings → System → Multiple users; adb can't rename), and this section loses its Steam rows.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Steam | `com.valvesoftware.android.steam.community` | 3.10.11 | Aurora Store |
| Steam Chat | `com.valvesoftware.android.steam.friendsui` | 1.1 | Aurora Store |
| X | `com.twitter.android` | 12.51.0-prod.01 | Aurora Store |

### 12 – Indie F2P

Free-to-play games.

| App | Package | Version | Source |
|---|---|---|---|
| AB Friends (Angry Birds Friends) | `com.rovio.angrybirdsfriends` | 14.9.0 | Aurora Store |
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Block Blast! | `com.block.juggle` | 11.1.3 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Cut the Rope | `com.zeptolab.ctr.ads` | 4.3.0 | Aurora Store |
| Doodle Jump | `com.lima.doodlejump` | 3.11.40 | Aurora Store |
| Free Fire | `com.dts.freefireth` | 1.132.1 | Aurora Store |
| Free Fire MAX | `com.dts.freefiremax` | 2.133.1 | Aurora Store |
| Fruit Ninja | `com.halfbrick.fruitninjafree` | 3.98.4 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Hill Climb Racing | `com.fingersoft.hillclimb` | 1.74.0 | Aurora Store |
| Ludo King | `com.ludo.king` | 10.7.0.425 | Aurora Store |
| My Talking Angela | `com.outfit7.mytalkingangelafree` | 26.6.2.9144 | Aurora Store |
| My Talking Tom | `com.outfit7.mytalkingtomfree` | 26.5.4.9664 | Aurora Store |
| My Talking Tom 2 | `com.outfit7.mytalkingtom2` | 26.6.0.30070 | Aurora Store |
| Pou | `me.pou.app` | 1.4.141 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Roblox | `com.roblox.client` | 2.748.1527 | Aurora Store |
| Temple Run | `com.imangi.templerun` | 1.44.0 | Aurora Store |
| Temple Run 2 | `com.imangi.templerun2` | 1.138.0 | Aurora Store |

### 13 – Discord

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Discord | `com.discord` | 347.12 - Stable | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 14 – Communauto

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Communauto | `com.communauto.reservauto` | 2.12.1 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 15 – Taxi/Courrier

Competitors together on purpose, an exception to keeping each company in its own profile (32 Banking is the other): each app sees the others installed (a user who compares prices), which should get better prices and promos. Don't split it.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Bolt | `ee.mtakso.client` | CA.227.1 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| DiDi | `com.sdu.didi.psnger` | 8.0.14 | Aurora Store |
| DoorDash | `com.dd.doordash` | 15.295.4 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Lyft | `me.lyft.android` | 2026.37.3.1790148538 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| SkipTheDishes | `com.ncconsulting.skipthedishes_android` | 5.50.2 | Aurora Store |
| Uber | `com.ubercab` | 4.650.10003 | Aurora Store |
| Uber Eats | `com.ubercab.eats` | 6.342.10001 | Aurora Store |

### 16 – Alibaba

**Pending:** becomes the **Bluesky** profile (Bluesky needs shared storage, and AliExpress and Alipay don't: they move to 37). Bluesky is already installed here. Once Max has signed in to both in 37: `pm uninstall --user 16` AliExpress and Alipay, rename the profile *Bluesky*.

| App | Package | Version | Source |
|---|---|---|---|
| AliExpress | `com.alibaba.aliexpresshd` | 8.180.1 | Aurora Store |
| Alipay | `com.eg.android.AlipayGphone` | 12.12.16.7200 | Aurora Store |
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Bluesky | `xyz.blueskyweb.app` | 1.139.1 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 17 – rednote

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Gboard | `com.google.android.inputmethod.latin` | 18.6.3.1002251336-release-arm64-v8a | Play Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| RedNote (Xiaohongshu) | `com.xingin.xhs` | 9.55.1 | Play Store |

### 18 – Microsoft

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Call of Duty: Mobile | `com.activision.callofduty.shooter` | 1.0.60 | Aurora Store |
| Candy Crush Saga | `com.king.candycrushsaga` | 1.341.2.1 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Hearthstone | `com.blizzard.wtcg.hearthstone` | 37.0.255790 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| LinkedIn | `com.linkedin.android` | 4.1.1276 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 19 – Anthropic

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Claude | `com.anthropic.claude` | 1.261002.20 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 20 – Headscale

| App | Package | Version | Source |
|---|---|---|---|
| Acode | `com.foxdebug.acode` | 1.13.5 | Obtainium |
| aFreeRDP | `com.freerdp.afreerdp` | 3.34.1 | Obtainium: https://f-droid.org/packages/com.freerdp.afreerdp (first installed with adb from F-Droid's APK) |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK |
| Pi | `local.piremote` | 1.0 | built here (`Pi Remote/`) |
| Tailscale | `com.tailscale.ipn` | 1.106.4 | Obtainium (first installed from pkgs.tailscale.com) |

The phone's only profile on the tailnet (its name is set inside the profile, Settings → System → Multiple users → *You* → name). No Proton VPN; Tailscale installed with `adb install --user 20` from Tailscale's own APK, Acode with `pm install-existing --user 20 com.foxdebug.acode`, Obtainium (`pm install-existing`) to keep both up to date: an app is updated by the Obtainium of a profile it is installed in. Its entries were added with `obtainium://app/<URL-encoded app JSON>` links (`adb shell am start -a android.intent.action.VIEW -d '<link>' dev.imranr.obtainium`, then *Continue*), the JSON taken from `s9-s10-tablet-obtainium.json`. Always-on VPN: Tailscale, with *Block connections without VPN*.

On the Headscale tailnet as node **`phone`** (100.64.0.5), tagged `tag:trusted` (full access to the computers, as legion, deck and macbook), with the **desktop as exit node** (checked: its public IP is the desktop's Proton VPN IP). It is the only Android device on the tailnet. To register it again:

1. Tailscale → Settings → Accounts → ⋮ → *Use an alternate server* → `https://headscale.maximilien.leclei.net:8443` → *Add account*.
2. Read the registration ID: `adb shell dumpsys activity activities | grep -o 'hskey-authreq-[A-Za-z0-9_-]*'`.
3. On the desktop:
   ```sh
   sudo headscale auth register --auth-id <id> --user max
   sudo headscale nodes rename -i <id> phone
   sudo headscale nodes tag -i <id> -t tag:trusted
   ```
4. Tailscale → *Exit node* → desktop.

**SSH to the computers from Acode**. Acode → *Terminal* installs its Alpine Linux the first time. Then:
```sh
apk add openssh-client-default openssh-keygen curl
mkdir -p ~/.ssh && ssh-keygen -t ed25519 -N "" -C max@phone -f ~/.ssh/id_ed25519
```
The public key (`~/.ssh/id_ed25519.pub`, `max@phone`, SHA256 `MftjqAYghU2GTXfL7QAKGzWnQ8fWFpxUeTvODnWn0nk`) is in x86-64_setup's `home_file/all/.ssh/authorized_keys`, which every computer gets; a new key replaces that line. `~/.ssh/config` in Acode names the computers (`ssh desktop`, `legion`, `deck`, `macbook`):
```
Host desktop
  HostName 100.64.0.1
  User max
```
(and the same for legion 100.64.0.2, deck 100.64.0.3, macbook 100.64.0.4). It also has the entry for adb away from home (see *adb away from home*):
```
Host remote-adb
HostName 100.64.0.1
User max
RemoteForward 15555 localhost:5555
SessionType none
ExitOnForwardFailure yes
ServerAliveInterval 30
```

**The computers' screens from aFreeRDP**. The computers run KRDP (x86-64_setup, `setup_krdp_server`), which listens on their tailnet address only, so the phone views and controls them from this profile alone; the other way round is scrcpy. aFreeRDP is FreeRDP's own client (the library under KRDP and KRDC), installed with `adb install --user 20` from F-Droid's arm64 build (`https://f-droid.org/repo/com.freerdp.afreerdp_<versionCode>.apk`: the code ending in 3 is arm64-v8a) To have this profile's Obtainium update it (same F-Droid signature), in profile 20: `adb shell am start -a android.intent.action.VIEW -d 'obtainium://add/https://f-droid.org/packages/com.freerdp.afreerdp' dev.imranr.obtainium`, then *Add*. One bookmark per computer (made on 2026-11-29): *Label* and *Hostname* `desktop`, `legion`, `deck` and `macbook` (MagicDNS; or 100.64.0.1–4), *Credentials* user `max` and the password the computers share (x86-64_setup's `private/secrets/krdp_password`, not the login password), saved in the bookmark; everything else left at its default. aFreeRDP cannot import bookmarks and its database is private (no root), so they were typed over adb (`New Connection`, then each field's dialog, `input text`, *Save*). The first connection asks to accept the computer's certificate (kept across its reboots).

### 21 – Jellyfin

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Jellyfin | `org.jellyfin.mobile` | 2.7.3 | Obtainium |
| mpv | `is.xyz.mpv` | 2026-09-17 | Obtainium (reinstalled with `adb install --user 21`, `app-default-arm64-v8a-release.apk`) |
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

No Tailscale, Acode (profile 20), RetroArch or Syncthing-Fork (profile 25) here. No Artemis anywhere on the phone. Its Obtainium tracks Jellyfin and mpv.

**mpv** has the TV's CRT shader (`tv.md`, *mpv (CRT shader)*), with this profile's storage in the path. adb can't write another profile's storage directly; the shader went in through the media index: `adb exec-in "content write --user 21 --uri content://media/external/file/<id>" < tv-mpv-crt.glsl`, `<id>` from `content query --user 21 --uri content://media/external/file --projection _id:_data --where "_data LIKE '%is.xyz.mpv/crt.glsl'"` (a new file: `content insert --user 21 --uri content://media/external/file --bind _display_name:s:crt.glsl --bind relative_path:s:Android/media/is.xyz.mpv/`). mpv → Settings → Advanced: *Use gpu-next* on, and *Edit mpv.conf*:
```
vo=gpu
gpu-context=android
gpu-api=opengl
glsl-shader="/storage/emulated/21/Android/media/is.xyz.mpv/crt.glsl"
``` Always-on VPN: Proton VPN, with *Block connections without VPN*.

Jellyfin points at `https://jellyfin.maximilien.leclei.net:8920/<secret path>` (x86-64_setup's `private/secrets/jellyfin_path`), signed in as `max` with Quick Connect (approved from the desktop).

### 22 – Molly

| App | Package | Version | Source |
|---|---|---|---|
| Accrescent (app store) | `app.accrescent.client` | 0.29.1 | Accrescent |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Molly (Signal fork) | `im.molly.app` | 8.37.3-2 | Accrescent |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

No Google Play: Molly gets its notifications over its own WebSocket instead of Google's push (FCM), so sandboxed Google Play services and the Play Store aren't installed here. GrapheneOS's GmsCompat apps (`app.grapheneos.gmscompat`, `.config`, `.lib`) stay: they are part of the system and in every profile, Play or not, and do nothing without Play. The profile can't run in the background, so Molly's messages arrive when 22 is opened.

### 23 – Brave

| App | Package | Version | Source |
|---|---|---|---|
| Brave | `com.brave.browser` | 1.97.59 | Obtainium |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK |
| Proton Pass | `proton.android.pass` | 1.43.0 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 24 – ByteDance

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Mobile Legends | `com.mobile.legends` | 2.2.16.12322 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| TikTok | `com.zhiliaoapp.musically` | 47.1.4 | Aurora Store |

### 25 – RetroArch

Installed and set up by the steps of `retroarch.md` (Syncthing first, storage access, cores, settings, presets); what this device chose is below.

**Pending** **(Max)**, in RetroArch's menu (adb can't write profile 25's `retroarch.cfg`): the controller combos of `retroarch.md` §4, Quit (Controller Combo) *Start + Select*, Menu Toggle (Controller Combo) *Down + Select*, *Confirm Quit* off; then Quit from the menu so it saves.

Done (2026-12-09): the RetroArch folder's ignore patterns (x86-64_setup's `RetroArch.stignore`, pasted), its storage access, the cores of `retroarch.md`'s table for its platforms, Vulkan, shaders on, no on-screen controls (through the 2048 core, `retroarch.md` §4), the PCs' presets written in (the media index).

Its presets (measured 2026-12-09 with RetroArch's frame counter, as SurfaceFlinger lists no layer of profile 25's RetroArch): the PCs', every one: the Philips 27PS55 CRT on full crt-guest-advanced (Famicom, Super Famicom, PC Engine CD, PlayStation), `crt/crt-guest-advanced-ntsc` (Mark III, Mega Drive), `handheld/gameboy`, `handheld/authentic_gbc`, x86-64_setup's Game Gear one, `handheld/ags001`: 60 fps each.

The DS games' picture sits above the 8BitDo FlipPad, which covers the screen from about y = 1540 of 2400 (just under *Modes* in Settings): `config/melonDS DS/20041121 Nintendo DS.cfg`, a content folder override (this device's own, x86-64_setup's `RetroArch.stignore`; `retroarch.md` §6): `aspect_ratio_index = "23"` (custom), `custom_viewport_width = "920"`, `custom_viewport_height = "1380"`, `custom_viewport_x = "0"`, `custom_viewport_y = "0"`: both screens stacked and centred (checked by eye with Kirby Super Star Ultra).

Measured 2026-12-10 (`retroarch.md` §5). Uncapped, the light games far above full speed (25% above the game's own rate, 75 fps for a 60 Hz game): Chrono Trigger 264, the arcade 100–223, Game Boy 132. Capped: the DS (Mario Kart DS, Kingdom Hearts 358/2 Days) 60, Tekken and Soul Calibur 60. Late in a 40-minute run the uncapped readings fell below the capped ones (the Tensor heats up and slows down): heavy games are judged here by sustained capped runs (`retroarch.md` §5). The frame counter is off again (`fps_show = "false"`).

No 3DS here (capped, 5 min each): Rhythm Paradise Megamix 40–45, Phoenix Wright: Ace Attorney – Dual Destinies 46–48 the first minute then 60, Spirit of Justice never came on screen; Kid Icarus: Uprising 41.9. Azahar is deleted; the 3DS is played on the tablet and the Steam Deck.

**The 3D arcade boards stay off** (measured 2026-12-11, capped, with the Philips CRT): Virtua Fighter 28–37 fps, Daytona USA 26–30, Ridge Racer 29–32; Daytona with no shader at all 50–53, so the processor misses, not the look. The include list leaves them out (*Syncthing-Fork*, *Which games come here*). Its cores are those of its platforms only (*Multi (MAME/MESS)* and *2048* are gone), and profile 25's screen timeout is 30 s.

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| RetroArch (AArch64) | `com.retroarch.aarch64` | 1.22.2_GIT | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.2.0.0 | Obtainium |

RetroArch and Syncthing-Fork (see *Syncthing-Fork* below). RetroArch needs its storage access allowed in this profile: without it, it has no cores and Online Updater → Core Downloader shows *No Entries*, VPN and network notwithstanding. Its Obtainium tracks RetroArch and Syncthing-Fork (added with `obtainium://app/` links, as in 20; Proton VPN only in 28, rule 2 above). Always-on VPN: Proton VPN, with *Block connections without VPN*.

### 26 – Reddit

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Reddit | `com.reddit.frontpage` | 2026.38.0 | Aurora Store |

### 27 – Google

| App | Package | Version | Source |
|---|---|---|---|
| Android Auto | `com.google.android.projection.gearhead` | 17.6.663454-release | GrapheneOS App Store |
| Bloons TD 6 | `com.ninjakiwi.bloonstd6` | 58.1 | Play Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Chargemap | `com.chargemap_beta.android` | 4.64.5 | Play Store |
| Chrome | `com.android.chrome` | 156.0.8078.79 | Play Store |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Gemini | `com.google.android.apps.bard` | 1.0.995038376 | Play Store |
| Geometry Dash | `com.robtopx.geometryjump` | 2.2.145 | Play Store |
| Gmail | `com.google.android.gm` | 2026.10.26.1012468012.Release | Play Store |
| Google app | `com.google.android.googlequicksearchbox` | 17.81.18.ve.arm64 | Play Store |
| Google Calendar | `com.google.android.calendar` | 2026.42.1-1011997444-release | Play Store |
| Google Docs | `com.google.android.apps.docs.editors.docs` | 1.26.471.02.90 | Play Store |
| Google Drive | `com.google.android.apps.docs` | 2.26.457.0.all.alldpi | Play Store |
| Google Earth | `com.google.earth` | 10.127.83.00 | Play Store |
| Google Maps | `com.google.android.apps.maps` | 26.45.00.1011720968 | Play Store |
| Google Meet | `com.google.android.apps.tachyon` | 383.0.1007082291.duo.android_20261026.02_p0 | Play Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Google Sheets | `com.google.android.apps.docs.editors.sheets` | 1.26.471.02.90 | Play Store |
| Google Slides | `com.google.android.apps.docs.editors.slides` | 1.26.471.01.90 | Play Store |
| Google Translate | `com.google.android.apps.translate` | 10.46.73.1030375165.4-release | Play Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Minecraft | `com.mojang.minecraftpe` | 1.26.66.1 | Play Store |
| Mini Metro | `nz.co.codepoint.minimetro` | 2.57.2 | Play Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Stardew Valley | `com.chucklefish.stardewvalley` | 1.6.15.3 | Play Store |
| Terraria | `com.and.games505.TerrariaPaid` | 1.4.6.2.1 | Play Store |
| Waymo | `com.waymo.carapp` | 26110906.1023210034-release | Play Store (no launcher icon) |
| Waze | `com.waze` | 5.26.5.0 | Play Store |
| YouTube | `com.google.android.youtube` | 21.44.534 | Play Store |
| YouTube Music | `com.google.android.apps.youtube.music` | 9.47.52 | Play Store |

### 28 – Proton

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Obtainium | `dev.imranr.obtainium` | 1.7.5 | manual APK |
| Proton Calendar | `me.proton.android.calendar` | 2.34.2 | Obtainium |
| Proton Drive | `me.proton.android.drive` | 3.4.0 | Obtainium |
| Proton Lumo | `me.proton.android.lumo` | 2.2.0-nogms | Obtainium |
| Proton Mail | `ch.protonmail.android` | 7.12.13 | Obtainium |
| Proton Meet | `proton.android.meet` | 1.2.2 | Obtainium |
| Proton Pass | `proton.android.pass` | 1.43.0 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Proton Wallet | `me.proton.wallet.android` | 1.3.5 | Obtainium |

### 29 – Meta

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Facebook | `com.facebook.katana` | 589.0.0.103.55 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Instagram | `com.instagram.android` | 457.0.0.55.73 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Messenger | `com.facebook.orca` | 589.0.0.118.98 | Aurora Store |
| Meta AI / Meta View | `com.facebook.stella` | 302.0.0.22.166 | Aurora Store |
| Meta Quest (Horizon) | `com.oculus.twilight` | 398.1.0.41.225 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Threads | `com.instagram.barcelona` | 458.0.0.54.164 | Aurora Store |
| WhatsApp | `com.whatsapp` | 2.26.47.82 | Aurora Store |

### 30 – D-BOX

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Claude | `com.anthropic.claude` | 1.261002.20 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Confluence | `com.atlassian.android.confluence.core` | 5.22.2.6 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Jira | `com.atlassian.android.jira.core` | 2026.19.7 | Aurora Store |
| OneNote | `com.microsoft.office.onenote` | 16.0.20326.20108 | Aurora Store |
| Outlook | `com.microsoft.office.outlook` | 5.2638.0 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Teams | `com.microsoft.teams` | 1416/1.0.0.2026173602 | Aurora Store |
| Trello | `com.trello` | 2026.20.3.86722 | Aurora Store |

Always-on VPN: Proton VPN, **without** *Block connections without VPN* (the only profile with a VPN where it is off).

### 31 – Tencent

**Pending:** Epic Games Store, Fortnite, Fall Guys and Rocket League Sideswipe move to 34 Epic (Tencent owns a minority of Epic only): `pm uninstall --user 31` all four once Max has signed in to Epic in 34 and played each there.

| App | Package | Version | Source |
|---|---|---|---|
| 8 Ball Pool | `com.miniclip.eightballpool` | 56.36.2 | Aurora Store |
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Boom Beach | `com.supercell.boombeach` | 64.96 | Aurora Store |
| Brawl Stars | `com.supercell.brawlstars` | 70.888 | Aurora Store |
| Clash of Clans | `com.supercell.clashofclans` | 19.32.4 | Aurora Store |
| Clash Royale | `com.supercell.clashroyale` | 160635013 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Epic Games Store | `com.epicgames.portal` | 1.7.4 | manual APK |
| Fall Guys | `com.Mediatonic.FallGuys_client` | 21.3.1 | Epic Games Store |
| Fortnite | `com.epicgames.fortnite` | 43.11.0-60687381-Android | Epic Games Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Hay Day | `com.supercell.hayday` | 1.73.91 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Honor of Kings | `com.levelinfinite.sgameGlobal` | 12.1.1.9 | Aurora Store |
| League of Legends (Riot Mobile) | `com.riotgames.mobile.leagueconnect` | 5.8.1 | Aurora Store |
| Legends of Runeterra | `com.riotgames.legendsofruneterra` | 07.11.015 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| PUBG Mobile | `com.tencent.ig` | 4.7.0 | Aurora Store |
| Rocket League Sideswipe | `com.Psyonix.RL2D` | 1.12.5 | Epic Games Store |
| Squad Busters | `com.supercell.squad` | 140415001 | Aurora Store |
| Subway Surfers | `com.kiloo.subwaysurf` | 3.72.10 | Aurora Store |
| Teamfight Tactics | `com.riotgames.league.teamfighttactics` | 18.7-6007566 | Aurora Store |
| WeChat | `com.tencent.mm` | 8.0.72 | Aurora Store |
| Wild Rift | `com.riotgames.league.wildrift` | 7.3.0.2813 | Aurora Store |

### 32 – Banking

Several companies together, and that's fine: they already know of each other through the accounts and transfers linking them, so being installed side by side tells them nothing new.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| BMO | `com.bmo.mobile` | 6.34.0 | Aurora Store |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| PayPal | `com.paypal.android.p2pmobile` | 10.20.1 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| RBC | `com.rbc.mobile.android` | 4.68.1 | Aurora Store |
| Wise | `com.transferwise.android` | 9.48.2 | Aurora Store |

### 33 – Hisense

The phone's Hisense profile (ConnectLife), above ID 32 and so with the storage bug (*Known bug: profiles above ID 32*), which ConnectLife doesn't mind. Its apps were added with `pm install-existing --user 33` (nothing downloaded). Always-on VPN: Proton VPN, with *Block connections without VPN*. HeliBoard's settings can't go through Download here (the bug): send both files with Clipboard Sync instead (copy them on the desktop, `wl-copy --type text/uri-list` with their `file://` URIs), then pick them under *Clipboard Sync* in the file picker.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| ConnectLife (Hisense) | `com.hisense.juconnect.connectlife` | 2.17.1 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

### 34 – Epic

Epic's games, out of 31 Tencent (Tencent owns about 40 % of Epic, without control). Above ID 32 (*Known bug*): the games keep their data in their own storage. Apps added with `pm install-existing --user 34` from 31's copies. No Google Play services. Always-on VPN: Proton VPN, with *Block connections without VPN*.

| App | Package | Version | Source |
|---|---|---|---|
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| Epic Games Store | `com.epicgames.portal` | 1.7.4 | manual APK |
| Fall Guys | `com.Mediatonic.FallGuys_client` | 21.3.1 | Epic Games Store |
| Fortnite | `com.epicgames.fortnite` | 43.11.0-60687381-Android | Epic Games Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Rocket League Sideswipe | `com.Psyonix.RL2D` | 1.12.5 | Epic Games Store |

### 35 – Radio Garden

Above ID 32 (*Known bug*). Radio Garden installed from Aurora in this profile; Aurora set up as in the others (anonymous, *Filter all other installers*). It stops playing when another profile comes to the front unless the profile may run in the background (*Profile permissions and locks*). Always-on VPN: Proton VPN, with *Block connections without VPN*.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Radio Garden | `com.jonathanpuckey.radiogarden` | 5.1.1 | Aurora Store |

### 36 – Valve

Steam, out of 11 (*11 – Valve*): above ID 32 (*Known bug*), Steam needs no shared storage. Apps added with `pm install-existing --user 36`. Always-on VPN: Proton VPN, with *Block connections without VPN*.

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |
| Steam | `com.valvesoftware.android.steam.community` | 3.10.11 | Aurora Store |
| Steam Chat | `com.valvesoftware.android.steam.friendsui` | 1.1 | Aurora Store |

### 37 – Alibaba

AliExpress and Alipay, out of 16 (*16 – Alibaba*): above ID 32 (*Known bug*). Apps added with `pm install-existing --user 37`. Always-on VPN: Proton VPN, with *Block connections without VPN*.

| App | Package | Version | Source |
|---|---|---|---|
| AliExpress | `com.alibaba.aliexpresshd` | 8.180.1 | Aurora Store |
| Alipay | `com.eg.android.AlipayGphone` | 12.12.16.7200 | Aurora Store |
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Brightness Sync | `local.brightnesssync` | 1.0 | built here (`Brightness Sync/`) |
| Clipboard Sync | `local.clipboardsync` | 1.0 | built here (`Clipboard Sync/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.21.57.0 | Obtainium |

## Apps by source

- **Accrescent**: Accrescent (app store), Molly (Signal fork)
- **Aurora Store**: 8 Ball Pool, AB Friends (Angry Birds Friends), AliExpress, Alipay, Block Blast!, Bluesky, BMO, Bolt, Boom Beach, Brawl Stars, Call of Duty: Mobile, Candy Crush Saga, Clash of Clans, Clash Royale, Claude, Communauto, Confluence, ConnectLife (Hisense), Cut the Rope, DiDi, Discord, Doodle Jump, DoorDash, Duo Mobile, Facebook, Free Fire, Free Fire MAX, Fruit Ninja, Hay Day, Hearthstone, Hill Climb Racing, Honor of Kings, Instagram, Jira, League of Legends (Riot Mobile), Legends of Runeterra, LinkedIn, Ludo King, Lyft, Messenger, Meta AI / Meta View, Meta Quest (Horizon), Mobile Legends, My Talking Angela, My Talking Tom, My Talking Tom 2, Nextcloud, OneNote, Outlook, PayPal, Pou, PUBG Mobile, Radio Garden, RBC, Reddit, Roblox, SkipTheDishes, Slack, Squad Busters, Steam, Steam Chat, Subway Surfers, Teams, Teamfight Tactics, Temple Run, Temple Run 2, Threads, TikTok, Trello, Uber, Uber Eats, WeChat, WhatsApp, Wild Rift, Wise, X
- **Epic Games Store**: Fall Guys, Fortnite, Rocket League Sideswipe
- **GrapheneOS App Store**: Android Auto, Google Play Store, Google Play services (sandboxed)
- **Obtainium**: Acode, Brave, HeliBoard, Jellyfin, mpv, Proton Calendar, Proton Drive, Proton Lumo, Proton Mail, Proton Meet, Proton Pass, Proton VPN, Proton Wallet, RetroArch (AArch64), Syncthing-Fork, Tailscale
- **Play Store**: Bloons TD 6, Chargemap, Chrome, Gboard, Gemini, Geometry Dash, Gmail, Google Calendar, Google Docs, Google Drive, Google Earth, Google Maps, Google Meet, Google Sheets, Google Slides, Google Translate, Google app, Minecraft, Mini Metro, RedNote (Xiaohongshu), Stardew Valley, Terraria, Waymo, Waze, YouTube, YouTube Music
- **manual APK**: Aurora Store, Epic Games Store, Obtainium
- **built here** (`Clipboard Sync/`): Clipboard Sync

## Who updates what

Each app has **one** updater, in every profile:

- **Obtainium**, one per profile that has it, each tracking a different set:
  - 20 Headscale: Acode, aFreeRDP, Tailscale
  - 21 Jellyfin: Jellyfin, mpv
  - 23 Brave: Brave, HeliBoard (for every profile)
  - 25 RetroArch: RetroArch (AArch64), Syncthing-Fork
  - 28 Proton: Proton Calendar, Drive, Lumo, Mail, Meet, Pass, Wallet, and Proton VPN (for every profile)
  - Each of the five also tracks Obtainium itself (left that way on purpose).
- **Aurora Store** updates only the apps it installed: in every profile that has it (10–16, 18, 19, 24, 26, 29–32, 35–37), Aurora → More → Settings → Updates → *Filter apps from other sources* → **Filter all other installers** on. Without it, Aurora offered the Play Store build of Proton VPN over the Obtainium one. After turning it on, pull down on the Updates tab to refresh the list.
- **Play Store** (17, 27), **Accrescent** (22), **Epic Games Store** (31, 34) and the **GrapheneOS App Store** update their own apps.

## HeliBoard (settings)

In every profile that has it (all but 17 rednote), the same as the S9, S10 and tablet; everything else at HeliBoard's defaults:

- Languages: **English (Canada)** and **French (Canada)**.
- Emoji key on, language switch key on.
- Vibrate on keypress **on**, also in Do Not Disturb (*Vibrate in do not disturb mode*).
- Gesture typing on, floating preview text off, the gesture-data promotion dialog dismissed for good.
- Gesture typing uses Google's closed library `libjni_latinimegoogle.so` (arm64, SHA-256 `b1049983e6ac5cfc6d1c66e38959751044fad213dff0637a6cf1d2a2703e754f`, from `https://github.com/erkserkserks/openboard/raw/46fdf2b550035ca69299ce312fa158e7ade36967/app/src/main/jniLibs/arm64-v8a/libjni_latinimegoogle.so`; not stored here). Each profile keeps its own copy.

`heliboard-settings.zip` (next to this file) holds these settings: a HeliBoard backup made on the S9 with its clipboard history emptied and its learned words and library checksum left out. For each profile:

1. Put both files in that profile's Download, over adb, while the profile runs:
   ```sh
   adb shell "content insert --user <ID> --uri content://media/external/downloads --bind _display_name:s:heliboard-settings.zip --bind relative_path:s:Download/ --bind mime_type:s:application/zip"
   adb shell "content query --user <ID> --uri content://media/external/downloads --projection _id --where \"_display_name='heliboard-settings.zip'\""
   adb shell content write --user <ID> --uri content://media/external/downloads/<_id> < heliboard-settings.zip
   ```
   (the same for `libjni_latinimegoogle.so`, type `application/octet-stream`).
2. HeliBoard → Settings → Advanced → *Backup and restore* → **Restore** → `heliboard-settings.zip`; then Advanced → *Load gesture typing library* → **Load library** → `libjni_latinimegoogle.so` (the dialog then offers *Delete library*: loaded).
3. Delete both from Download: `adb shell "content delete --user <ID> --uri content://media/external/downloads --where \"_display_name='<name>'\""`.

## Syncthing-Fork (profile 25 RetroArch)

Profile 25 does not run in the background, so it syncs only while RetroArch is the profile in front: saves made elsewhere arrive when you open it, and its own saves leave before you switch away (give it a moment). To sync it without taking the screen, over adb: `am start-user -w 25`, then `am broadcast --user 25 -a com.github.catfriend1.syncthingfork.action.START -n com.github.catfriend1.syncthingfork/com.nutomic.syncthingandroid.receiver.AppConfigReceiver`; it runs until Android stops the profile.

In profile 25. The desktop side is in the `x86-64_setup` repository (`config/app/Syncthing/syncthing_configure.py`; device IDs in its git-ignored `private/secrets/syncthing_devices.json`, where this phone is `phone`). A new install has a new device ID: put it there and re-run the desktop's `x86-64-setup-syncthing-configure`.

1. Grant it all-files access and notifications, and exempt it from battery optimisation:
   ```sh
   adb shell appops set --user 25 com.github.catfriend1.syncthingfork MANAGE_EXTERNAL_STORAGE allow
   adb shell pm grant --user 25 com.github.catfriend1.syncthingfork android.permission.POST_NOTIFICATIONS
   adb shell dumpsys deviceidle whitelist +com.github.catfriend1.syncthingfork
   ```
2. **(Max)** Open RetroArch (AArch64) once in this profile so it creates `/storage/emulated/25/RetroArch/{saves,states,…}`.
3. Syncthing-Fork → *Devices* → add **desktop** (its device ID: Syncthing on the desktop → *Show ID*), with **Addresses** `tcp://headscale.maximilien.leclei.net:22000, dynamic` (the desktop's public address first). The desktop's device ID stays the same through a reinstall: x86-64_setup keeps its Syncthing key (`machine_state` in its `config/host/desktop/desktop.toml`).
4. Accept each folder from its folder-share notification, choosing the path in the app's folder picker (*Advanced Directory Selection*); folder ID = label, shared with desktop:

| Folder ID | Path | Type |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/25/consume#play#digital#content` (create it in the picker) | Receive Only |
| `consume#play#digital#app#RetroArch` | `/storage/emulated/25/RetroArch` (RetroArch's whole folder: saves, config, shaders, system) | Send & Receive |

`/storage/emulated/25/RetroArch/.stignore` (device-local: Syncthing doesn't sync it) is x86-64_setup's `config/app/Syncthing/RetroArch.stignore`, the same on every device: it leaves out what each device has of its own (`playlists`, which name its cores; `logs`, `temp`, `downloads`, `thumbnails`, `screenshots`), the `.nomedia` files, Proton Drive's downloads in progress on the desktop, and any `.stignore`, `.stfolder` or `.stversions` below the top. Put it there before accepting the folder, so that its first scan already leaves those out: adb can't write into profile 25's storage, so accept it with *Pause Folder* on, type the file's patterns (its lines other than the `//` comments) into Edit Folder → *Ignore Patterns*, then unpause it. To update it later (when x86-64_setup's changes), adb writes it through the media index from any profile: `content query --user 25 --uri content://media/external/file --projection _id --where "_data='/storage/emulated/25/RetroArch/.stignore'"`, then `adb shell "content write --user 25 --uri content://media/external/file/<id>" < RetroArch.stignore` (profile 25 running; last done 2026-12-11).

**Changing a folder's ID** (when the desktop's path moves): over Syncthing-Fork's REST API (adb forward to its `127.0.0.1:8384`; the API key from `config.xml` with `adb root` where there is root, otherwise from an *Export Configuration* deleted right after reading it), re-add the folder's whole configuration (path, type, Trash Can versioning) under the new ID and label, then remove the old one; the files, `.stignore` files and `.stfolder` markers stay where they are. Syncthing-Fork keeps its own copy of the configuration and can write it back over changes made through the API while it runs: restart it afterwards (`am force-stop com.github.catfriend1.syncthingfork`, then open it), or stop it first and edit `config.xml` (root). Removing a folder renames its `.stfolder` marker to `.stfolder.removed-<date>`, which then syncs to every device as an ordinary folder: delete those on the desktop (they hold only a `DO_NOT_DELETE` note).

**Which games come here**: the desktop sends every game it keeps of the library; the content folder's device-local ignore file, `/storage/emulated/25/consume#play#digital#content/.stignore` (Syncthing doesn't sync it; its copy is this repository's `library/phone.stignore`, pushed from there), is an include list of the platforms this device plays at full speed, by their folder names (`!/19711101 Arcade` and so on, then `*`): Arcade, Family Computer, Sega Mark III, Mega Drive, Game Boy, Sega Game Gear, Super Famicom, PC Engine Super CD-ROM², PlayStation, Game Boy Color, Game Boy Advance, Nintendo DS (not PS2 (the Pixel's Mali GPU does badly with it), nor the 3DS). Above them (the first matching line wins), lines that leave arcade games out, each `/19711101 Arcade/<name>`: the computer games on MAME, `spacewar`, `icss` and `oregon` (folders, PC-only: Android's MAME is the arcade-only build); `pong.zip` and `breakout.zip` (MAME draws them from their circuits, and neither holds full speed here); `kinst.zip` (Killer Instinct needs its hard disk, a CHD the library lacks); and the 3D boards, below full speed here as on the S9 and the S10 (*25 – RetroArch*): `vf.zip` (Virtua Fighter), `daytona.zip` (Daytona USA), `ridgerac.zip` (Ridge Racer). The arcade games come from the desktop's own folder (it keeps them, Proton Drive doesn't). A platform added means a line added here, before its games are kept on the desktop. Set in Syncthing-Fork (the folder → Ignore Patterns, pasted through Clipboard Sync): adb can't reach profile 25's storage.

**Shared RetroArch settings**: the `config` folder is RetroArch's config directory (core options `<Core>/<Core>.opt`, core and game overrides, controller remaps, each platform's shader preset), the same on every device: what was chosen for each platform (native resolution, the shader presets, the no-save-states overrides) is x86-64_setup's `config/app/RetroArch/shared/`, which the desktop writes into this folder at each login. The shader presets (`global.slangp`, the CRT one every home console and arcade uses, and each platform's `<Core>/*.slangp`) are each device's own and not synced (x86-64_setup's `RetroArch.stignore`): the GPUs differ, so each device keeps, platform by platform, the best preset it holds full speed with, measured on it (one game per platform, full speed with no dips: `retroarch.md` §5), and a platform that misses full speed even without a shader doesn't come to it. The ladders, best first: CRT, the Philips 27PS55 settings (`warpX = "0.030000"`, `warpY = "0.040000"`: the curved tube, kept on every rung) on crt-guest-advanced, then its fast and fastest versions, then `crt/zfast-crt-curvature`; Mark III and Mega Drive, `crt/crt-guest-advanced-ntsc` (composite), then the device's CRT one (`#reference "../global.slangp"`); Game Boy `handheld/gameboy` then `handheld/zfast-lcd`; Game Boy Color `handheld/authentic_gbc` then `authentic_gbc_fast`; Game Gear x86-64_setup's (its LCD's slow response and grid) then `handheld/zfast-lcd`. The PCs' are x86-64_setup's `config/app/RetroArch/shared/`; a new device starts from them and steps down where it misses. To measure: `./retroarch-fps.sh <adb serial> <core> "<platform folder>/<game>"` (this repository) starts the game with the presets in place and prints its frame rate from SurfaceFlinger; change a preset over adb (`adb push` into `config/`), measure again. On the TV, RetroArch's own counter instead (tv.md, *RetroArch*). `shaders` holds libretro's slang shaders (from `https://buildbot.libretro.com/assets/frontend/shaders_slang.zip`, unzipped into `shaders/shaders_slang`), which the presets load by a relative path (`../shaders/shaders_slang/...`), so one file works on every device; `system` is the BIOS directory. The main settings file (`retroarch.cfg`: drivers, menu, paths) stays per device. **No save states**: every game is played with its own saves (save points, battery saves, passwords, memory cards). Every core's override, `config/<Core>/<Core>.cfg`, is x86-64_setup's `config/app/RetroArch/no-save-states.cfg`: none is made or loaded, by hand or on its own, rewind is off, and their buttons and menu entries are gone. A core used for the first time gets its copy too (the folder is the core's name, as in `saves/`). This profile's own `retroarch.cfg` is out of adb's reach: the overrides alone keep them off here. Added here over Syncthing's API (its key from Syncthing-Fork → Import and Export → *Export Configuration*, read through the media index, the export then deleted). RetroArch here gets its cores itself (its settings stayed in 21's private storage): with its storage access allowed (above), Online Updater → Core Downloader, then, with a game running, Quick Menu → Shaders → *Video Shaders* on, so the shared CRT preset loads.

5. Settings → Behaviour → **Autostart: on**.

Profile 25 doesn't run in the background (see the note at the top of this section). Its always-on VPN is Proton VPN with *Block connections without VPN*; it dials the desktop at its public address, `tcp://headscale.maximilien.leclei.net:22000`.

## Clipboard Sync in every profile (phone-<ID>)

**Every profile** shares the clipboard through Clipboard Sync. The aim is copy in one profile, paste in another: Android keeps one clipboard per profile, so the copy goes profile → desktop → every device (including the other profiles, the S9, S10, tablet and TV).

**What stays on a device:** a received clip is saved in Clipboard Sync's private cache (images and files are pasted from there). It keeps the last 3 clips, and when the hub's clear arrives (10 minutes after a copy, 1 hour for files; x86-64_setup's `clipboard_sync_hub.py`), every older clip is deleted: only the blank clear is left. The computers do the same. Android's clipboard itself is only in memory.

Each profile is its own device, named **`phone-<profile ID>`** (`phone-0`, `phone-10`, …): its Clipboard Sync device name (its certificate, and its line in the hub's devices file). (Profile 25 is `phone` in Syncthing.)

1. **VPN: Proton VPN, at home and away.** Every profile uses its own Proton VPN connection (always-on, *Block connections without VPN*), so the profiles don't share an exit. Over adb, for a stopped profile (applies when it next starts; a running one needs `am stop-user`):
   ```sh
   adb shell settings put --user <ID> secure always_on_vpn_app ch.protonvpn.android
   adb shell settings put --user <ID> secure always_on_vpn_lockdown 1
   ```
   Owner got Proton VPN with `pm install-existing --user 0 ch.protonvpn.android`, then signed in. Only profile 20 has Tailscale; the desktop is not an exit node.
2. **No Syncthing-Fork or KDE Connect** in these profiles: Clipboard Sync carries clips and files (Share → *Copy everywhere*). Syncthing is only in profile 25 (RetroArch saves and states, the ROMs).

**Clipboard: Clipboard Sync** (the app in `Clipboard Sync/`, built here, no store). Copy text, formatted text, an image or files in any of these profiles or on the desktop; paste in all of them. KDE Connect (removed) couldn't do it here: it sends only text, and notices a copy only if it may read the system log, whose permission prompt Android shows in Owner whatever the profile (hidden there, then dropped).

How it works, the desktop being the hub (`x86-64-setup-clipboard-sync`, x86-64_setup `config/clipboard_sync/`):

1. Android writes a line to the system log, shared by all profiles, each time it keeps an app of profile N from a new clipboard. Clipboard Sync registers a clipboard listener only to produce that line.
2. Clipboard Sync in **Owner** reads the log (it may: the prompt shows there) and tells the hub "profile N copied". It runs as a foreground service ("Sending the other profiles' copies"), because Android runs accessibility services only in the profile on screen.
3. Clipboard Sync in profile N waits on the hub, which answers "read": an invisible window comes to the front for a moment (the only way Android lets an app read the clipboard), and the clip goes to the hub.
4. The hub makes it the current clip: on the desktop clipboard, and for every other profile, which downloads it and writes it to its own clipboard (allowed from the background). A profile not running gets it when opened, once Clipboard Sync connects (a few seconds). That includes the profile the copy came from: Android empties a profile's clipboard when it stops it, so on starting, Clipboard Sync asks the hub once for the current clip even if it sent it (`/wait?start=1`; otherwise a copy would be lost in its own profile after switching away and back).
5. A copy on the desktop, or on another computer or device, becomes the current clip the same way.
6. Ten minutes after a copy (files: an hour), the hub replaces it with a single space everywhere, so a copy (a password) does not linger: copy again right before pasting if more time passed.

Images and files on the phone: the clipboard holds them as files of Clipboard Sync, which pasting apps read (most messengers paste images; fewer paste other files). **Attach / Choose file → Clipboard Sync** (the file picker's side menu) shows the last copied image or files, which works in every app. Android file managers don't put files on the clipboard: to copy a file, photo or anything else from an app, **Share → Copy everywhere**. On the desktop, files paste where Dolphin's own do (Dolphin, chat apps) and images paste as PNG, the one image type Chromium-based apps (WhatsApp, Discord) take; so a GIF arrives still, and formatted text arrives plain (wl-copy offers one type at a time). Up to 1 GB per copy.

Not sent back: a profile writing a clip it received is a copy too for Android; the hub ignores that profile's notices from the moment it hands the clip over until 3 s after the profile comes back waiting (once the clip is written), and one copy logged twice is read once. Clipboard Sync never sends a clip it wrote itself (its label is "Clipboard Sync").

The hub is reached at `headscale.maximilien.leclei.net:1765` (the router forwards port 1765, as 8443 for Headscale), whatever the VPN: a profile behind Proton VPN goes out through Proton and comes back to the home address (Android's lockdown keeps it from the home network itself, even with Proton's *LAN connections* on). Anyone can try the port, so: HTTPS with the hub's own certificate (`x86-64_setup/secrets/clipboard_sync_tls.crt`), whose SHA-256 the app pins; **each device has its own client certificate**, named after the device (`phone-<ID>`, `s9`, `s10`, `tablet`, `tv`...), issued by `x86-64_setup/"config/app/Clipboard Sync/clipboard_sync_device_cert.sh" <name>` from the authority in `x86-64_setup/secrets/clipboard_sync_ca.*`; a connection without one is refused in the TLS handshake, and a certificate is accepted only while the device's name is listed in `~/app/Clipboard Sync/devices` on the desktop (one name per line, `#` comments allowed; `clipboard_sync_device_cert.sh` adds the name when it issues the certificate). **Revoking a lost device: delete its line in that file**; it takes effect on the next request. A device acts only under its own name, and a token derived from a shared key (`x86-64_setup/secrets/clipboard_push_key`) is checked too. The hub runs sandboxed (it can write only its cache).

What you see: after each copy, Android's "Clipboard Sync pasted from your clipboard" message and, if the keyboard is open, a short flicker. **After each restart (and each Clipboard Sync update), unlock Owner and tap *Allow*** on the log-access prompt; without it, copies are not noticed (received ones still arrive). Owner's watcher tells the hub every 5 minutes that it runs, and again as soon as the screen comes on (its 5-minute wait doesn't count deep sleep); it says so only once the log reaches it: when the log reader starts, the watcher reads the clipboard from the background, which makes Android write the same line for Owner ("... for user 0"), and waits up to about a minute for it (that line is not sent as a copy). A reader Android refused stops instead, and the next unlock of Owner starts one again, from the front, with the prompt. That matters because Android refuses, without a prompt, a log reader started in the background, which happens whenever Android brings Clipboard Sync back on its own: low memory, an update, and, some hours after each update, once more when it has finished compiling the app in the background (`dumpsys activity exit-info local.clipboardsync` shows `bg-dexopt-completed`). Once Owner's watcher has been silent for 12.5 minutes, the profile on screen shows the notification **"Copies here aren't sent"** until it runs again: only with the screen on and from a question asked 10 s or more after it came on, so never at night nor for a watcher that just hadn't had the chance to say so after a sleep. That covers a restart of Android itself (system_server crashing, which kills every app without rebooting the phone): the phone may come back in Owner's lock screen and let you switch straight to another profile, and Owner's watcher then starts only the next time Owner is on screen and unlocked.

| | |
|---|---|
| Installed | every profile, 0 and 10–37 (accessibility service *Clipboard Sync* on). 23 Brave and 32 Banking have a screen lock: unlock them by hand before setting them up over adb. |
| Build | `JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35, build-tools;35.0.0> bash "Clipboard Sync/build.sh"`; signed by `sign.sh` with RSA-3072; its keys in `Clipboard Sync/secrets/` (git-ignored, keep them: another key can't update the app; `lineage` is the old EC key's signature of the RSA one, which lets installed copies take the update). The app bundles its own TLS library, Conscrypt (`conscrypt.sh` downloads the pinned release into `.cache/` and checks its SHA-256), and offers only the post-quantum key exchange `X25519MLKEM768`: Android's own TLS has it only with Google Play system updates or Android 17. The hub's log shows it per device (`<device>: key exchange X25519MLKEM768`) |
| Install | `adb install -r --user <ID> "Clipboard Sync/clipboardsync.apk"` (**always with `--user`**: without it, every profile gets it; an update reaches every profile that has it), or `pm install-existing --user <ID> local.clipboardsync` once one profile has it |
| Update | rebuild, then `adb install -r "Clipboard Sync/clipboardsync.apk"` **without** `--user` on every device that has it: the Pixel (reaches all its profiles), S9, S10, tablet and TV (`adb connect 192.168.2.14:5555` first if it isn't listed), then the desktop hub if it changed (`sudo install -m 755 x86-64_setup/config/clipboard_sync/clipboard_sync_hub.py /usr/local/bin/x86-64-setup-clipboard-sync`, `systemctl --user restart x86-64-setup-clipboard-sync`). Don't `am force-stop` the app. After installing, check that `settings get secure enabled_accessibility_services` still lists `local.clipboardsync/local.clipboardsync.ClipService` (an update can drop it: put the device's full list back, then `settings put secure accessibility_enabled 1`). **Then tell Max to tap *Allow* on the log-access prompt** in the Pixel's Owner, on the S9, S10 and tablet (Android 13+ asks again whenever the app restarts; the TV, on Android 12, doesn't ask). Check with the hub's log (`journalctl --user -u x86-64-setup-clipboard-sync`) that each device is back waiting |
| Configure | profile running and unlocked (`am start-user -w <ID>` starts one without a screen lock in the background; `am stop-user <ID>` after), then `adb shell am broadcast --user <ID> -f 0x20 -n local.clipboardsync/.ConfigReceiver --es hosts headscale.maximilien.leclei.net --ei port 1765 --es key <key> --es pin <SHA-256 of the certificate> --es client "$("config/app/Clipboard Sync/clipboard_sync_device_cert.sh" phone-<ID>)"` (`openssl x509 -in private/secrets/clipboard_sync_tls.crt -outform der \| sha256sum`; `--es name <name>` for a device other than phone-<ID>); only adb can send it (the receiver requires `DUMP`) |
| Permissions | `pm grant --user <ID> local.clipboardsync android.permission.ACCESS_LOCAL_NETWORK`; profiles 10–37 also `android.permission.POST_NOTIFICATIONS` (the "Copies here aren't sent" notification) |
| Clipboard access | **Allow**, in every profile: Settings → Apps → Clipboard Sync → Clipboard access (`am start --user <ID> -a android.settings.OPEN_APP_CLIPBOARD_READ_SETTINGS -d package:local.clipboardsync`). The phone's default is *Paste only* (below, *Privacy*), under which Android refuses Clipboard Sync the copy it should send (`ClipboardService: Clipboard Sync was blocked from accessing`): received clips still arrive, the profile's own copies go nowhere, and no notification says so. GrapheneOS keeps this per app and per profile and only Settings' screen changes it (no adb command), so with the profile on screen; for many profiles at once, AGENTS.md's script (point 7); the four with a screen lock (20, 23, 28, 32) by hand |
| Turn on | `adb shell settings put --user <ID> secure enabled_accessibility_services local.clipboardsync/local.clipboardsync.ClipService:local.brightnesssync/local.brightnesssync.SyncService` (the list holds every enabled service: keep Brightness Sync's entry) and `... secure accessibility_enabled 1`; Owner also `pm grant --user 0 local.clipboardsync android.permission.READ_LOGS` |
| Debug | `--ez debug true` to the same broadcast: logs (tag `ClipboardSync`) what happens; Owner's watcher then logs every line it reads |

Switching profiles over adb sometimes leaves an empty password-like screen: turning the screen off and on again gets past it.

**Privacy:** whatever is copied anywhere (a password from Proton Pass included, images and files too) reaches the clipboard of every one of these profiles, and the latest image or files are in every profile's file picker: TikTok, WeChat, Meta's apps, Discord, Reddit. Apps don't read it on their own: GrapheneOS's **Clipboard access** default (Owner → Settings → Privacy → Clipboard access → *Default access for third-party apps*) is **Paste only**, one setting for the whole phone (`settings get global allow_clipboard_read` shows `0`; only Settings can write it): a third-party app reads only what it copied itself or what you paste into it. Exceptions, per app and per profile, on the same page (*Manage app access*): Clipboard Sync, *Allow* (its table above). System apps and the keyboard (HeliBoard) always have access.

## Brightness Sync in every profile

Android keeps a screen brightness per profile, so switching profiles would change it. **Brightness Sync** (the app in `Brightness Sync/`, built here, Pixel only) makes it one brightness: each profile starts with the brightness last set in any profile. Installed in every profile, 0 and 10–37.

How it works: in the profile on screen (its accessibility service is the only part that runs, and Android binds it in the profile on screen only), it writes each change of the profile's brightness and auto-brightness mode to two global settings, shared by every profile (`settings get global brightness_sync_level`, `brightness_sync_mode`). When a profile comes on screen, its copy sets the profile's brightness to them; for 2 s after that, a change to another value is taken for Android loading the profile's own brightness and undone. No network, no running Owner needed. It reads nothing on screen.

Not on the S9, S10, tablet or TV: one profile each, nothing to carry over; and the same level looks different on each screen.

| | |
|---|---|
| Build | `JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35, build-tools;35.0.0> bash "Brightness Sync/build.sh"`; signed by `sign.sh` with RSA-3072; its keys in `Brightness Sync/secrets/` (git-ignored, keep them: another key can't update the app; `lineage` is the old EC key's signature of the RSA one, which lets installed copies take the update) |
| Install | `adb install -r --user 0 "Brightness Sync/brightnesssync.apk"`, then `pm install-existing --user <ID> local.brightnesssync` (an update without `--user` reaches every profile) |
| Permissions | per profile, works on a stopped one: `pm grant --user <ID> local.brightnesssync android.permission.WRITE_SECURE_SETTINGS` (the shared value) and `appops set --user <ID> local.brightnesssync WRITE_SETTINGS allow` (the profile's own brightness) |
| Turn on | append `:local.brightnesssync/local.brightnesssync.SyncService` to the profile's `secure enabled_accessibility_services` (keep Clipboard Sync's entry), `secure accessibility_enabled 1` |
| Debug | `adb logcat -s BrightnessSync` (it logs only a missing permission) |

## Pi Remote

Installed in **20 Headscale** (certificate `pi-phone-20`), configured and checked: the app lists the desktop's folders and presets.

**Pi** (the app in `Pi Remote/`, package `local.piremote`, built here) starts and uses Pi sessions on the desktop, with nothing typed there: pick any folder of the desktop (tap the folder row to browse its folders, or take a *Recent…* one; paths aren't typed) and a local preset, then chat; answers stream in (their Markdown rendered), tool calls and their output show folded (tap to open), *Stop* interrupts; *Resume…* reopens a saved conversation (a terminal's too) with its earlier messages; Pi sessions running in a terminal on the desktop are listed too (*· desktop*): followed live, prompted and stopped from here, closed only in the terminal; the menu's *Show work* (kept) hides thinking, tool calls and the words between them, leaving the messages and the answers, and the menu closes the session. The desktop side is x86-64_setup's `app/Pi/remote.py` (its `app/Pi/README.md`, "Pi Remote"): local presets and Claude Fable, Opus and Sonnet; web searches and page fetches ask on the phone (Allow / Block), an unused session closes after 15 minutes.

It belongs in **20 Headscale**, the only profile on the tailnet: the hub listens on the desktop's tailnet address only (`100.64.0.1:1766`, as KRDP), so nothing is open to the internet and the other profiles (behind Proton VPN) can't reach it. On top, Clipboard Sync's certificates; and a device is accepted only while its name is in the desktop's `~/app/Pi/remote-devices`, a list of its own (whoever holds that certificate can run anything on the desktop that Pi can).

| | |
|---|---|
| Build | `JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35, build-tools;35.0.0> bash "Pi Remote/build.sh"`; signed by `sign.sh` with RSA-3072; its keys in `Pi Remote/secrets/` (git-ignored, keep them: another key can't update the app; `lineage` is the old EC key's signature of the RSA one, which lets installed copies take the update). Bundles Conscrypt and offers only `X25519MLKEM768`, as Clipboard Sync |
| Install | `adb install -r --user <ID> "Pi Remote/piremote.apk"` |
| Configure | profile running and unlocked, then `adb shell am broadcast --user <ID> -f 0x20 -n local.piremote/.ConfigReceiver --es hosts 100.64.0.1 --ei port 1766 --es pin <SHA-256 of x86-64_setup/secrets/clipboard_sync_tls.crt> --es client "$(DEVICES=/home/max/app/Pi/remote-devices "config/app/Clipboard Sync/clipboard_sync_device_cert.sh" pi-phone-<ID>)"` (run from x86-64_setup on the desktop); only adb can send it |
| Permissions | `pm grant --user <ID> local.piremote android.permission.ACCESS_LOCAL_NETWORK` |
| Revoke | delete the device's line in `~/app/Pi/remote-devices` on the desktop |

## Removed and disabled system apps

Checked over adb (system packages only, profile by profile). GrapheneOS ships almost no bloat, and nothing was debloated by hand beyond the choices below.

**GrapheneOS defaults, nothing to redo:**
- Every secondary profile (10–37) lacks the same 16 system packages, which GrapheneOS installs only for Owner: SIM/eSIM/carrier and virtualization parts (`com.google.euiccpixel*`, `com.google.android.iwlan`, `com.google.android.rilextension`, `com.android.qns`, `com.android.rkpdapp`, `com.android.DeviceAsWebcam`, `com.android.pacprocessor`, `com.android.proxyhandler`, `com.android.statementservice`, `com.android.appsearch.*`, `com.android.compos.payload`, `com.android.microdroid.empty_payload`, `com.google.android.overlay.DeviceAsWebcam`).
- Disabled in every profile after setup: `app.grapheneos.setupwizard`, `com.android.devicelockcontroller`, `com.android.virtualization.terminal`; in secondary profiles also `app.seamlessupdate.client`, `com.android.stk`, `com.google.android.euicc`.
- Owner: `com.android.privatespace` not installed (Private Space unused).

**Choices to redo:**
- **HeliBoard in every profile except 17 rednote**, the only keyboard enabled and the default; 17 uses **Gboard** (Gboard keeps a clipboard history and has network access: every copy from any profile reaches it while 17 runs). For a profile:
  ```sh
  adb shell pm install-existing --user <ID> helium314.keyboard
  adb shell settings put --user <ID> secure enabled_input_methods helium314.keyboard/.latin.LatinIME
  adb shell settings put --user <ID> secure default_input_method helium314.keyboard/.latin.LatinIME
  ```
- AOSP keyboard (`com.android.inputmethod.latin`) **disabled until used** in every profile (0 and 10–37): hidden, and kept as Android's fallback, which turns it back on by itself if no other keyboard is left (HeliBoard broken or removed). adb can't set it (`pm disable-user` and `pm disable-until-used` are refused: *Shell cannot change component state*); Android sets it each time a profile starts while another keyboard is selected. So after installing and selecting the replacement keyboard, start each profile once (no unlock needed, works on a stopped profile) and check:
  ```sh
  for u in $(seq 10 37); do adb shell "am start-user -w $u; am stop-user -w $u"; done   # not a profile in use or one that should keep running (28, 29)
  adb shell dumpsys package com.android.inputmethod.latin | grep -oE "User [0-9]+: .* enabled=[0-9]+" | sed -E 's/: .* enabled=/=/'   # 4 everywhere
  ```
  Enabling it, even for a moment, counts as using it: the state goes back to enabled (0) until the profile starts again.
- `app.grapheneos.gmscompat.config` **disabled** in 30 D-BOX:
  ```sh
  adb shell pm disable-user --user 30 app.grapheneos.gmscompat.config
  ```

Profile numbers come from creation order; after a rebuild, check them with `adb shell pm list users` and adjust.

## adb without a cable (Wireless debugging, home Wi-Fi only)

Paired with the desktop. GrapheneOS has no root here, so the port cannot be fixed: Wireless debugging picks a new port each time it starts, and the desktop finds it by mDNS.

- **Turn on:** Owner → Settings → System → Developer options → **Wireless debugging** (or its quick settings tile: Developer options → *Quick settings developer tiles*). Android turns it off after a restart and when the phone leaves the home Wi-Fi.
- **Connect:** nothing to type. adb sees the phone on the LAN and connects by itself; `adb devices` lists it as `adb-39191FDJH003JE-8fGNet._adb-tls-connect._tcp` (model `Pixel_8`). Use that name with `adb -s`. If it does not show up: `adb mdns services`, then `adb connect <IP>:<port>` with the `_adb-tls-connect` line.
- **Pair again** (new desktop, or after *Revoke USB debugging authorisations*): Wireless debugging → *Pair device with pairing code*, then `adb pair <IP>:<pairing port> <code>` on the desktop.
- **Only while Owner is in front:** Wireless debugging works only then. The phone's IP on the home Wi-Fi changes with the profile in front (one MAC address per profile). To keep adb across profile switches, connect through Wireless debugging, then run `adb tcpip 5555`: adb then keeps working across profile switches until a restart or `adb usb`.
- **Not over the tailnet directly:** only profile 20 is on it, and Wireless debugging needs Owner in front. Away from home, the phone dials out instead (next section).
- **Known bugs when driving profiles over adb**:
  - **Stuck lock screen after a profile switch.** After `am switch-user <ID>`, even a profile without a screen lock can stay behind the lock screen: `dumpsys window` shows `mCurrentFocus=... u0 NotificationShade` (or `isKeyguardShowing=true`) and swiping up does nothing. **Fix: turn the screen off and back on, then swipe up:** `adb shell input keyevent KEYCODE_SLEEP`, wait 2 s, `adb shell input keyevent KEYCODE_WAKEUP`, then `adb shell input swipe 540 2000 540 600 200`.
  - **adb drops after a profile switch.** The phone takes a new address with each profile (.30, .31, .32…) and takes about 20 s to join the Wi-Fi again. In a profile with Proton VPN's *Block connections without VPN* (Owner, 25 and most others), adb from the home network answers only some of the time: the address stays on the network but nothing reaches it, even port 5555, and a Wi-Fi off and on doesn't help. **Fix:** switch to profile 20 (Headscale, no Proton VPN), which has always answered, and work from there (`--user` reaches every profile); the VPN lock stays as it is. If port 5555 is closed (after a restart), in Owner turn **Wireless debugging** on and connect to the port it advertises (`adb mdns services`, `adb connect <IP>:<port>`), then `adb tcpip 5555`. The address Wireless debugging shows in Owner is Proton VPN's (`10.2.0.2`), not the Wi-Fi one: read that in Settings → Network & internet → Internet → the network.
  - **Screen timeout.** Every profile turns the screen off after 30 s, which brings the lock screen back mid-work: raise it while working in a profile and put it back after (`settings put --user <ID> system screen_off_timeout 600000`, then `30000`).
- Leave Wireless debugging off when it is not needed: while on, any computer on the home Wi-Fi can ask to pair (it still needs the code shown on the phone).

## adb Tunnel (the phone's adb on the desktop, by itself)

**adb Tunnel** (the app in `adb Tunnel/`, package `local.adbtunnel`, built here) puts the Pixel's adb on the desktop's `localhost:15555`, whatever profile is in front and wherever the phone is, with nothing typed: on the desktop, `adb connect localhost:15555`; from another computer, `ssh -fNL 15555:127.0.0.1:15555 desktop` first. It lives in **20 Headscale**, the only profile on the tailnet, which is allowed to run in the background (Owner → Settings → System → Multiple users → Headscale), so it stays up while another profile is in front. Plain adb can't do this: Proton VPN's lockdown keeps the home network out of the other profiles, and a VPN carries only its own profile's apps, so adbd (the system's) answers nothing that comes in through 20's Tailscale. The app reaches out instead: it keeps one TLS connection waiting at the desktop's relay (x86-64_setup's `config/app/adb Tunnel/adb_tunnel.py`, on `100.64.0.1:1767`, the tailnet only), and when the desktop's adb connects to `localhost:15555` it joins that connection to adbd on the phone's own loopback (`127.0.0.1:5555`). It starts when profile 20 starts and is unlocked, and after an update; a notification (minimised) says *Ready* or *Waiting for the desktop*. Behind Clipboard Sync's certificates (certificate `adb-phone-20`), accepted only while listed in the desktop's `~/app/adb Tunnel/devices`.

adb must still be listening on port 5555 (*adb without a cable* above): it closes at every restart, so after one, Wireless debugging from Owner, then `adb tcpip 5555`, as before. Measured 2026-12-12: about 0.9 MB/s through Tailscale's relay servers (a 20 MB pull in 21 s), plenty for commands and screenshots. After the desktop restarts, the app notices its connection is dead only when the relay's keepalives stop (3 minutes) and is back a few seconds later.

| What | How |
|---|---|
| Build | `JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35, build-tools;35.0.0> bash "adb Tunnel/build.sh"`; signed by `sign.sh` with RSA-3072; its keys in `adb Tunnel/secrets/` (git-ignored, keep them: another key can't update the app). Bundles Conscrypt and offers only `X25519MLKEM768`, as Clipboard Sync |
| Install | `adb install -r --user 20 "adb Tunnel/adbtunnel.apk"` (an update restarts it by itself) |
| Permissions | `pm grant --user 20 local.adbtunnel android.permission.POST_NOTIFICATIONS` and `... android.permission.ACCESS_LOCAL_NETWORK`; `dumpsys deviceidle whitelist +local.adbtunnel` and `... +com.tailscale.ipn` (their network in Doze: without Tailscale's, the phone leaves the tailnet whenever its screen is off, and the tunnel with it) |
| Configure | profile 20 running and unlocked, then `adb shell am broadcast --user 20 -f 0x20 -n local.adbtunnel/.ConfigReceiver --es hosts 100.64.0.1 --ei port 1767 --es pin <SHA-256 of the certificate> --es client "$(DEVICES="$HOME/app/adb Tunnel/devices" bash "config/app/Clipboard Sync/clipboard_sync_device_cert.sh" adb-phone-20)"` (on the desktop, from x86-64_setup; `openssl x509 -in /etc/x86-64-setup/clipboard_sync_tls.crt -outform der \| sha256sum`); only adb can send it (the receiver requires `DUMP`) |
| Start | the first time, `adb shell am start-foreground-service --user 20 -n local.adbtunnel/.TunnelService` (a broadcast may not start it; the service, too, only adb can start from outside) |
| Debug | `--ez debug true` to the same broadcast, then `adb logcat -s AdbTunnel`; the desktop's side: `journalctl --user -u x86-64-setup-adb-tunnel` |

## adb away from home (reverse tunnel from Acode)

The fallback when adb Tunnel can't help (its relay or app broken): the same port, so only while the relay is stopped (`systemctl --user stop x86-64-setup-adb-tunnel` on the desktop).

Tested including with the phone's Wi-Fi off (on mobile data). The phone opens an SSH connection to the desktop over the tailnet and carries its own adb port back with it, so nothing new is open to the internet: the port appears only on the desktop's localhost.

1. **Before leaving** (or on any Wi-Fi at home): adb must be listening on port 5555 (*adb without a cable* above: Wireless debugging from Owner, then `adb tcpip 5555`). It stays open off Wi-Fi and across profile switches, but closes at every restart, and reopening it needs the home Wi-Fi.
2. **On the phone:** profile 20 (Headscale) → Acode → *Terminal*, then `tunnel`. It is `/usr/local/bin/tunnel` in Acode's Alpine, made with:
   ```sh
   echo "while true; do ssh remote-adb; sleep 10; done" > /usr/local/bin/tunnel; chmod +x /usr/local/bin/tunnel
   ```
   It reconnects by itself when the network changes. It keeps running when another profile comes to the front (20 runs in the background). Close the terminal tab to stop it.
3. **On the desktop:** `adb connect localhost:15555`, then `adb -s localhost:15555 …`.

Limits:
- **Profile 20 runs in the background** (*Profile permissions and locks*), so Tailscale and the tunnel survive switching profiles; after a restart, open and unlock 20 once.
- **A dead connection** is dropped by the desktop after 90 s (x86-64_setup's `/etc/ssh/sshd_config.d/11-x86-64-setup-keepalive.conf`), which frees port 15555 for the next one. Until then a new one fails with *remote port forwarding failed for listen port 15555*; `sudo kill` the old `sshd-session` that holds it (`sudo ss -ltnp | grep 15555` on the desktop) to free it at once.
- **Host key verification failed**: the desktop's host key changed. In Acode, Ctrl+C, `ssh-keygen -R 100.64.0.1`, then `ssh desktop true` and accept the key only if its fingerprint is the desktop's (`ssh-keygen -lf /var/lib/x86-64-setup-ssh/ssh_host_ed25519_key.pub` there: `SHA256:ciWn/3nqeac8ziAhEAcu1+MJ0cvBXoZaFIjtP9KPstY`), then `tunnel` again.

## Not captured here (do these too)

- **Obtainium source URLs:** in each profile that has Obtainium, open Obtainium → Settings → Export, and keep the exported file. Importing it on a new phone re-adds every app with the same source.
- **Aurora Store:** installs from Google Play anonymously; reinstall the same apps by name.
- **Manual APKs:** note where each one came from; prefer switching them to Obtainium or Aurora so they can be rebuilt automatically.
- **App data and logins:** not stored here. Seedvault (Settings → System → Backup) can back up each profile.
- **Profile settings:** permissions per app (network, sensors, storage scopes), sandboxed Google Play toggles, notifications forwarding between profiles.

**PlayStation at normal speed (2026-12-10)**: R4's intro movie with the full Philips CRT read 60.2–60.4 (three readings over 1.5 min).
