# Phone (Pixel 8): setup map

Snapshot taken 2026-11-23 over adb. GrapheneOS build 2026111301 (Android 17), security patch 2026-11-01, bootloader re-locked.

Use it to rebuild the phone after a loss: create the same profiles, then install each profile's apps from the source listed.

## How each profile was built

Every profile is set up the same way, in this order:

1. **Proton VPN first.** Download the APK from Proton VPN's GitHub releases. Use the same version for every profile during setup: install it once, then *Install in another user* for each new profile. Log in, turn the VPN on, and only then install anything else.
2. **Obtainium for open-source apps.** If the profile needs any open-source app, install Obtainium (APK from its GitHub releases) and add those apps through it. Proton VPN is added to Obtainium **only in the Proton profile (28)**; that one Obtainium keeps the shared Proton VPN APK up to date for all profiles.
3. **Google Play services + Google Play Store only where needed.** The two come as a pair (sandboxed, from the GrapheneOS App Store). Install them only in profiles where an app needs on-time notifications (push), map/location features or other Google APIs.
4. **Accrescent for Molly** (profile 22).
5. **Aurora Store** for every profile whose apps can be installed without a Google Play account (anonymous login).
6. **Play Store with a Google account** only where Aurora isn't enough:
   - **17 rednote:** Max's girlfriend's Google account.
   - **27 Google:** Max's own Google account.

### Known bug: profiles above ID 32

Profiles with a user ID **above 32** (here: 33) have storage problems. This is an upstream bug with an open issue thread on GitHub, expected to be fixed in the next AOSP release. Until then, use only profiles up to ID 32 for anything that needs storage, and don't delete and recreate profiles: freed IDs aren't reused, so a recreated profile gets an ID above 32. That's why unused profiles (18, 33) are kept and emptied instead of deleted.

## Profile permissions and locks

Read over adb on 2026-11-26 (`dumpsys user`, `dumpsys fingerprint`, `cmd lock_settings`). Set them in Owner → Settings → System → Multiple users → <profile> (background, calls/SMS) and inside each profile → Settings → Security (lock, fingerprint).

| # | Profile | Screen lock | Fingerprints | Run in background | Calls & SMS |
|---|---|---|---|---|---|
| 0 | Owner | yes | 2 | always | yes |
| 10 | Academia | none | – | no | no |
| 11 | Valve | none | – | no | no |
| 12 | Hisense | none | – | no | no |
| 13 | Discord | none | – | no | no |
| 14 | Communauto | none | – | no | no |
| 15 | Taxi/Courrier | none | – | no | no |
| 16 | Alibaba | none | – | no | no |
| 17 | rednote | none | – | no | no |
| 18 | 18 | none | – | no | no |
| 19 | Anthropic | none | – | no | no |
| 20 | 20 | none | – | no | no |
| 21 | Tailscale | none | – | no | no |
| 22 | Molly | none | – | **yes** | no |
| 23 | Brave | **yes** | 3 | **yes** | **yes** |
| 24 | ByteDance | none | – | no | no |
| 25 | 25 | none | – | **yes** (should be no, like 18 and 20) | no |
| 26 | Reddit | none | – | no | no |
| 27 | Google | none | – | no | no |
| 28 | Proton | **yes** | 2 | **yes** | **yes** |
| 29 | Meta | none | – | **yes** | no |
| 30 | D-BOX | none | – | no | no |
| 31 | Tencent | none | – | no | **yes** |
| 32 | Banking | **yes** | 2 | no | no |
| 33 | 33 | none | – | no | no |

Profiles without a screen lock still have their own encryption, but it unlocks without any input when you switch to them. GrapheneOS also blocks the microphone for profiles running in the background (`no_record_audio`); that is automatic, not a setting.

## Profiles

| # | Profile | Apps installed by you |
|---|---|---|
| 0 | Owner | 4 |
| 10 | Academia | 11 |
| 11 | Valve | 6 |
| 12 | Hisense | 3 |
| 13 | Discord | 8 |
| 14 | Communauto | 5 |
| 15 | Taxi/Courrier | 11 |
| 16 | Alibaba | 4 |
| 17 | rednote | 5 |
| 18 | 18 | 1 |
| 19 | Anthropic | 4 |
| 20 | 20 | 1 |
| 21 | Tailscale | 9 |
| 22 | Molly | 10 |
| 23 | Brave | 8 |
| 24 | ByteDance | 8 |
| 25 | 25 | 1 |
| 26 | Reddit | 7 |
| 27 | Google | 22 |
| 28 | Proton | 14 |
| 29 | Meta | 15 |
| 30 | D-BOX | 10 |
| 31 | Tencent | 11 |
| 32 | Banking | 6 |
| 33 | 33 | 0 |

## Apps per profile

Source = the app that installed it (where to get it again). An app's APK is stored once per phone and its source is recorded per app, so "Obtainium" appears in profiles that don't have Obtainium. Obtainium itself is only in 21 Tailscale, 23 Brave and 28 Proton. Install an app once (from Obtainium or Aurora in some profile), then enable it in every other profile listed below with *Settings → Apps → <app> → Install in another user* or `adb shell pm install-existing --user <N> <package>`. An update made in any profile updates all of them.

### 0 – Owner

| App | Package | Version | Source |
|---|---|---|---|
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 10 – Academia

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Duo Mobile | `com.duosecurity.duomobile` | 4.122.0 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Nextcloud | `com.nextcloud.client` | 35.0.0 | Aurora Store |
| Outlook | `com.microsoft.office.outlook` | 5.2638.0 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Slack | `com.Slack` | 26.09.41.0 | Aurora Store |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 11 – Valve

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| GameNative | `app.gamenative` | 1.2.1 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Steam | `com.valvesoftware.android.steam.community` | 3.10.11 | Aurora Store |
| Steam Chat | `com.valvesoftware.android.steam.friendsui` | 1.1 | Aurora Store |
| Steam Link | `com.valvesoftware.steamlink` | 1.3.32 | Aurora Store |

### 12 – Hisense

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| ConnectLife (Hisense) | `com.hisense.juconnect.connectlife` | 2.17.1 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

### 13 – Discord

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Discord | `com.discord` | 347.12 - Stable | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 14 – Communauto

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Communauto | `com.communauto.reservauto` | 2.12.1 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

### 15 – Taxi/Courrier

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Bolt | `ee.mtakso.client` | CA.227.1 | Aurora Store |
| DiDi | `com.sdu.didi.psnger` | 8.0.14 | Aurora Store |
| DoorDash | `com.dd.doordash` | 15.295.4 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Lyft | `me.lyft.android` | 2026.37.3.1790148538 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| SkipTheDishes | `com.ncconsulting.skipthedishes_android` | 5.50.2 | Aurora Store |
| Uber | `com.ubercab` | 4.650.10003 | Aurora Store |
| Uber Eats | `com.ubercab.eats` | 6.342.10001 | Aurora Store |

### 16 – Alibaba

| App | Package | Version | Source |
|---|---|---|---|
| AliExpress | `com.alibaba.aliexpresshd` | 8.180.1 | Aurora Store |
| Alipay | `com.eg.android.AlipayGphone` | 12.12.16.7200 | Aurora Store |
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

### 17 – rednote

| App | Package | Version | Source |
|---|---|---|---|
| Gboard | `com.google.android.inputmethod.latin` | 18.6.3.1002251336-release-arm64-v8a | Play Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| RedNote (Xiaohongshu) | `com.xingin.xhs` | 9.55.1 | Play Store |

### 18 – 18

| App | Package | Version | Source |
|---|---|---|---|
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

### 19 – Anthropic

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Claude | `com.anthropic.claude` | 1.261002.20 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

### 20 – 20 (unused)

| App | Package | Version | Source |
|---|---|---|---|
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

Emptied on 2026-11-26 to match profile 18: every app except Proton VPN removed (with its data) and the shared storage cleared; the media index of its files matches 18's entry for entry. Renamed from its former purpose.

### 21 – Tailscale

| App | Package | Version | Source |
|---|---|---|---|
| Acode | `com.foxdebug.acode` | 1.13.5 | Obtainium |
| Artemis (Moonlight fork) | `com.limelight.noir` | 20.2.6 | Obtainium |
| Jellyfin | `org.jellyfin.mobile` | 2.7.3 | Obtainium |
| mpv | `is.xyz.mpv` | 2026-09-17-release | Obtainium |
| Obtainium | `dev.imranr.obtainium` | 1.7.4 | manual APK |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| RetroArch (AArch64) | `com.retroarch.aarch64` | 1.22.2_GIT | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 22 – Molly

| App | Package | Version | Source |
|---|---|---|---|
| Accrescent (app store) | `app.accrescent.client` | 0.29.1 | Accrescent |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Molly (Signal fork) | `im.molly.app` | v8.19.2-4 | Accrescent |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 23 – Brave

| App | Package | Version | Source |
|---|---|---|---|
| Brave | `com.brave.browser` | 1.97.59 | Obtainium |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Obtainium | `dev.imranr.obtainium` | 1.7.4 | manual APK |
| Proton Pass | `proton.android.pass` | 1.41.5 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 24 – ByteDance

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Mobile Legends | `com.mobile.legends` | 2.2.16.12322 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |
| TikTok | `com.zhiliaoapp.musically` | 47.1.4 | Aurora Store |

### 25 – 25 (unused)

| App | Package | Version | Source |
|---|---|---|---|
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |

Emptied on 2026-11-26 to match profile 18: every app except Proton VPN removed (with its data) and the shared storage cleared; the media index of its files matches 18's entry for entry. Renamed from its former purpose.

### 26 – Reddit

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Reddit | `com.reddit.frontpage` | 2026.38.0 | Aurora Store |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 27 – Google

| App | Package | Version | Source |
|---|---|---|---|
| Android Auto | `com.google.android.projection.gearhead` | 17.6.663454-release | GrapheneOS App Store |
| Chargemap | `com.chargemap_beta.android` | 4.64.5 | Play Store |
| Chrome | `com.android.chrome` | 156.0.8078.79 | Play Store |
| Gboard | `com.google.android.inputmethod.latin` | 18.6.3.1002251336-release-arm64-v8a | Play Store |
| Gemini | `com.google.android.apps.bard` | 1.0.995038376 | Play Store |
| Gmail | `com.google.android.gm` | 2026.10.26.1012468012.Release | Play Store |
| Google app | `com.google.android.googlequicksearchbox` | 17.70.11.ve.arm64 | Play Store |
| Google Calendar | `com.google.android.calendar` | 2026.42.1-1011997444-release | Play Store |
| Google Docs | `com.google.android.apps.docs.editors.docs` | 1.26.441.05.90 | Play Store |
| Google Drive | `com.google.android.apps.docs` | 2.26.437.0.all.alldpi | Play Store |
| Google Earth | `com.google.earth` | 10.121.84.00 | Play Store |
| Google Maps | `com.google.android.apps.maps` | 26.45.00.1011720968 | Play Store |
| Google Meet | `com.google.android.apps.tachyon` | 383.0.1007082291.duo.android_20261026.02_p0 | Play Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| Google Sheets | `com.google.android.apps.docs.editors.sheets` | 1.26.441.03.90 | Play Store |
| Google Slides | `com.google.android.apps.docs.editors.slides` | 1.26.441.02.90 | Play Store |
| Google Translate | `com.google.android.apps.translate` | 10.41.74.1009988391.3-release | Play Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Waze | `com.waze` | 5.26.5.0 | Play Store |
| YouTube | `com.google.android.youtube` | 21.44.534 | Play Store |
| YouTube Music | `com.google.android.apps.youtube.music` | 9.44.52 | Play Store |

### 28 – Proton

| App | Package | Version | Source |
|---|---|---|---|
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Obtainium | `dev.imranr.obtainium` | 1.7.4 | manual APK |
| Proton Calendar | `me.proton.android.calendar` | 2.34.1 | Obtainium |
| Proton Drive | `me.proton.android.drive` | 3.3.1 | Obtainium |
| Proton Lumo | `me.proton.android.lumo` | 2.2.0-nogms | Obtainium |
| Proton Mail | `ch.protonmail.android` | 7.12.1 | Obtainium |
| Proton Meet | `proton.android.meet` | 1.2.2 | Obtainium |
| Proton Pass | `proton.android.pass` | 1.41.5 | Obtainium |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Proton Wallet | `me.proton.wallet.android` | 1.3.5 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |

### 29 – Meta

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Facebook | `com.facebook.katana` | 580.0.0.51.74 | Aurora Store |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Instagram | `com.instagram.android` | 449.0.0.52.84 | Aurora Store |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| Messenger | `com.facebook.orca` | 580.0.0.49.91 | Aurora Store |
| Meta AI / Meta View | `com.facebook.stella` | 290.1.0.42.163 | Aurora Store |
| Meta Quest (Horizon) | `com.oculus.twilight` | 391.0.0.20.229 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |
| Threads | `com.instagram.barcelona` | 449.0.0.54.82 | Aurora Store |
| WhatsApp | `com.whatsapp` | 2.26.37.73 | Aurora Store |

### 30 – D-BOX

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Claude | `com.anthropic.claude` | 1.261002.20 | Aurora Store |
| Confluence | `com.atlassian.android.confluence.core` | 5.22.2.6 | Aurora Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Jira | `com.atlassian.android.jira.core` | 2026.19.7 | Aurora Store |
| OneNote | `com.microsoft.office.onenote` | 16.0.20326.20108 | Aurora Store |
| Outlook | `com.microsoft.office.outlook` | 5.2638.0 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Teams | `com.microsoft.teams` | 1416/1.0.0.2026173602 | Aurora Store |
| Trello | `com.trello` | 2026.20.3.86722 | Aurora Store |

### 31 – Tencent

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| Google Play services (sandboxed) | `com.google.android.gms` | 26.40.32 (260400-995630914) | GrapheneOS App Store |
| Google Play Store | `com.android.vending` | 53.5.48-34 [0] [PR] 995634172 | GrapheneOS App Store |
| HeliBoard | `helium314.keyboard` | 4.2 | Obtainium |
| Clip Send | `local.clipsend` | 1.0 | built here (`clipsend/`) |
| KDE Connect | `org.kde.kdeconnect_tp` | 1.37.3 | manual APK (F-Droid) |
| League of Legends (Riot Mobile) | `com.riotgames.mobile.leagueconnect` | 5.8.1 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| Syncthing-Fork | `com.github.catfriend1.syncthingfork` | 2.1.7.1 | Obtainium |
| Tailscale | `com.tailscale.ipn` | 1.104.7 | Obtainium |
| WeChat | `com.tencent.mm` | 8.0.72 | Aurora Store |

### 32 – Banking

| App | Package | Version | Source |
|---|---|---|---|
| Aurora Store | `com.aurora.store` | 4.8.4 | manual APK |
| BMO | `com.bmo.mobile` | 6.34.0 | Aurora Store |
| PayPal | `com.paypal.android.p2pmobile` | 10.20.1 | Aurora Store |
| Proton VPN | `ch.protonvpn.android` | 5.20.98.0 | Obtainium |
| RBC | `com.rbc.mobile.android` | 4.68.1 | Aurora Store |
| Wise | `com.transferwise.android` | 9.48.2 | Aurora Store |

### 33 – 33

_No apps installed beyond the system ones._

## Apps by source

- **Accrescent**: Accrescent (app store), Molly (Signal fork)
- **Aurora Store**: AliExpress, Alipay, BMO, Bolt, Claude, Communauto, Confluence, ConnectLife (Hisense), DiDi, Discord, DoorDash, Duo Mobile, Facebook, GameNative, Instagram, Jira, League of Legends (Riot Mobile), Lyft, Messenger, Meta AI / Meta View, Meta Quest (Horizon), Mobile Legends, Nextcloud, OneNote, Outlook, PayPal, RBC, Reddit, SkipTheDishes, Slack, Steam, Steam Chat, Steam Link, Teams, Threads, TikTok, Trello, Uber, Uber Eats, WeChat, WhatsApp, Wise
- **GrapheneOS App Store**: Android Auto, Google Play Store, Google Play services (sandboxed)
- **Obtainium**: Acode, Artemis (Moonlight fork), Brave, HeliBoard, Jellyfin, Proton Calendar, Proton Drive, Proton Lumo, Proton Mail, Proton Meet, Proton Pass, Proton VPN, Proton Wallet, RetroArch (AArch64), Syncthing-Fork, Tailscale, mpv
- **Play Store**: Chargemap, Chrome, Gboard, Gemini, Gmail, Google Calendar, Google Docs, Google Drive, Google Earth, Google Maps, Google Meet, Google Sheets, Google Slides, Google Translate, Google app, RedNote (Xiaohongshu), Waze, YouTube, YouTube Music
- **manual APK**: Aurora Store, Obtainium
- **manual APK (F-Droid)**: KDE Connect
- **built here** (`clipsend/`): Clip Send

## Syncthing-Fork (profile 21 Tailscale)

Set up on 2026-11-26 (it used to live in the Dropbox profile, now emptied). The desktop side is in the `x86-64_setup` repository (`config/syncthing/syncthing_configure.py`; device IDs in its git-ignored `secrets/syncthing_devices.json`, where this phone is `phone`). A new install has a new device ID: put it there and re-run the desktop's `x86-64-setup-syncthing-configure`.

1. Grant it all-files access and notifications, and exempt it from battery optimisation:
   ```sh
   adb shell appops set --user 21 com.github.catfriend1.syncthingfork MANAGE_EXTERNAL_STORAGE allow
   adb shell pm grant --user 21 com.github.catfriend1.syncthingfork android.permission.POST_NOTIFICATIONS
   adb shell dumpsys deviceidle whitelist +com.github.catfriend1.syncthingfork
   ```
2. **(Max)** Open RetroArch (AArch64) once in this profile so it creates `/storage/emulated/21/RetroArch/{saves,states,…}`.
3. Syncthing-Fork → *Devices* → add **desktop** (its device ID: Syncthing on the desktop → *Show ID*).
4. *Folders* → *Add Folder*, one per folder (folder ID = label, shared with desktop):

| Folder ID | Path | Type |
|---|---|---|
| `consume#play#digital#content` | `/storage/emulated/21/consume#play#digital#content` (create it in the picker) | Receive Only |
| `consume#play#digital#self#RetroArch#saves` | `/storage/emulated/21/RetroArch/saves` | Send & Receive |
| `consume#play#digital#self#RetroArch#states` | `/storage/emulated/21/RetroArch/states` | Send & Receive |

5. Settings → Behaviour → **Autostart: on**.

Profile 21 may **not run in the background** (see the permissions table), so Syncthing only syncs while this profile is in front. While this profile's active VPN is Proton VPN, the connection to the desktop goes through a public relay (slow); it is direct once the profile uses Tailscale (Headscale) instead.

## Tailscale, Syncthing and KDE Connect in ten profiles (phone-<ID>)

Profiles **0 Owner, 10 Academia, 13 Discord, 22 Molly, 23 Brave, 24 ByteDance, 26 Reddit, 28 Proton, 29 Meta, 31 Tencent** get the same setup as the S9, S10 and tablet, without RetroArch: Tailscale with the desktop as exit node, Syncthing-Fork with only the `Syncthing` folder, and KDE Connect (clipboard only). The aim is copy in one profile, paste in another: Android keeps one clipboard per profile, so the copy goes profile → desktop → every paired device (including the other profiles, the S9, S10, tablet and TV).

Each profile is its own device everywhere, named **`phone-<profile ID>`** (`phone-0`, `phone-10`, …): Headscale node, Syncthing device, KDE Connect device. (Profile 21 stays `phone` in Syncthing.)

**Done over adb on 2026-11-26:**
```sh
# KDE Connect was on no profile: F-Droid APK (same source as the other devices)
adb install --user 0 org.kde.kdeconnect_tp_13703.apk
P="0 10 13 22 23 24 26 28 29 31"
for u in $P; do for p in org.kde.kdeconnect_tp com.tailscale.ipn com.github.catfriend1.syncthingfork; do
  adb shell pm install-existing --user $u $p; done; done
for p in org.kde.kdeconnect_tp com.github.catfriend1.syncthingfork; do adb shell dumpsys deviceidle whitelist +$p; done
for u in $P; do
  adb shell pm grant --user $u org.kde.kdeconnect_tp android.permission.POST_NOTIFICATIONS
  adb shell pm grant --user $u org.kde.kdeconnect_tp android.permission.READ_LOGS
  adb shell appops set --user $u org.kde.kdeconnect_tp SYSTEM_ALERT_WINDOW allow
  adb shell pm grant --user $u com.github.catfriend1.syncthingfork android.permission.POST_NOTIFICATIONS
  adb shell appops set --user $u com.github.catfriend1.syncthingfork MANAGE_EXTERNAL_STORAGE allow
  adb shell pm grant --user $u com.tailscale.ipn android.permission.POST_NOTIFICATIONS
done
```
KDE Connect is not yet tracked by Obtainium: **(Max)** add it in profile 21's Obtainium (F-Droid source, as on the S9) so updates come from there.

**Per profile (done over adb and the desktop on 2026-11-26 for 0, 10, 13, 22, 24, 26, 29, 31; 23 and 28 need their PIN):**

| Profile | Headscale node | Tailnet IP | Syncthing listen / GUI port |
|---|---|---|---|
| 10 Academia | phone-10 | 100.64.0.8 | 22110 / 8410 |
| 13 Discord | phone-13 | 100.64.0.9 | 22113 / 8413 |
| 22 Molly | phone-22 | 100.64.0.10 | 22122 / 8422 |
| 31 Tencent | phone-31 | 100.64.0.11 | 22131 / 8431 |
| 24 ByteDance | phone-24 | 100.64.0.12 | 22124 / 8424 |
| 26 Reddit | phone-26 | 100.64.0.13 | 22126 / 8426 |
| 29 Meta | phone-29 | 100.64.0.14 | 22129 / 8429 |
| 0 Owner | phone-0 | 100.64.0.15 | 22100 / 8400 |

1. **VPN: Proton VPN by default, Tailscale away from home.** At home every profile uses its own Proton VPN connection (always-on, *Block connections without VPN*), so the profiles don't share an exit. Away, switch the profile to Tailscale with the desktop as exit node: Settings → Network & internet → VPN → Tailscale (gear) → *Always-on VPN* (*Replace*), *Block connections without VPN*; back home, the same with Proton VPN. Over adb, for a stopped profile (applies when it next starts; a running one needs `am stop-user`):
   ```sh
   adb shell settings put --user <ID> secure always_on_vpn_app ch.protonvpn.android   # or com.tailscale.ipn
   adb shell settings put --user <ID> secure always_on_vpn_lockdown 1
   adb shell appops set --user <ID> com.tailscale.ipn ACTIVATE_VPN allow   # once, for Tailscale
   ```
   Set 2026-11-27: Proton VPN in 10, 13, 22, 23, 24, 26, 28, 29, 31. Owner has no Proton VPN app and stays on Tailscale (desktop as exit node); when the desktop is off, Owner has no internet until lockdown is turned off.
2. **Tailscale:** *Get Started* → Settings → Accounts → ⋮ → *Use an alternate server* → `https://headscale.maximilien.leclei.net:8443` → *Add account*. Under lockdown the browser cannot open the login page; the registration ID is read from the activity stack instead (`adb shell dumpsys activity activities | grep -o 'hskey-authreq-[A-Za-z0-9_-]*'`). On the desktop: `sudo headscale auth register --auth-id <id> --user max`, `sudo headscale nodes rename -i <node> phone-<ID>`, `sudo headscale nodes tag -i <node> -t tag:limited`. Then *Exit node* → **desktop** (*Allow LAN access* off).
3. **Syncthing-Fork:** first run: location *not* granted, local network granted (`pm grant --user <ID> com.github.catfriend1.syncthingfork android.permission.ACCESS_LOCAL_NETWORK`). Behaviour → **Autostart** on. The rest through its REST API (key in Settings → Syncthing Options; `adb forward` to its GUI port): device name `phone-<ID>`, **listen address `tcp://:<22100+ID>`, `quic://:<22100+ID>`** and relays, **GUI address `127.0.0.1:<8400+ID>`**, desktop added at `tcp://100.64.0.1:22000, dynamic`, folder `Syncthing` at `/storage/emulated/<ID>/Syncthing` (send & receive). On the desktop: `phone-<ID>` in `secrets/syncthing_devices.json`, its IP in `TAILNET` of `config/syncthing/syncthing_configure.py` (which dials `phone-<ID>` at port 22100+ID and offers it only the `Syncthing` folder), then `x86-64-setup-syncthing-configure`.
   **Why own ports:** all profiles share the phone's network ports. The first Syncthing to start takes 22000 and 8384; a profile whose config holds the same ports then cannot start Syncthing at all (seen on 10, 13 and 31 while Molly's ran in the background).
4. **KDE Connect:** Settings → *Device name* `phone-<ID>`; *Add devices by IP* `100.64.0.1`; desktop → *Request pairing*; on the desktop `kdeconnect-cli -d <id> --pair`, then every plugin off except `kdeconnect_clipboard` (same set as the S9). KDE Connect picks the next free port in 1714–1764 by itself.

**Clipboard: Clip Send** (the app in `clipsend/`, built here, no store). Copy text, formatted text, an image or files in any of these profiles or on the desktop; paste in all of them. KDE Connect can't do it here: it sends only text, and notices a copy only if it may read the system log, whose permission prompt Android shows in Owner whatever the profile (hidden there, then dropped). KDE Connect's clipboard is therefore off for the `phone-<ID>` devices (on the desktop: `setPluginEnabled kdeconnect_clipboard false`), and `READ_LOGS` revoked from it in every profile but Owner. KDE Connect keeps the clipboard of the tablet, S9, S10, TV and computers (text only).

How it works, the desktop being the hub (`x86-64-setup-clipsend`, x86-64_setup `config/clipsend/`):

1. Android writes a line to the system log, shared by all profiles, each time it keeps an app of profile N from a new clipboard. Clip Send registers a clipboard listener only to produce that line.
2. Clip Send in **Owner** reads the log (it may: the prompt shows there) and tells the hub "profile N copied". It runs as a foreground service ("Sending the other profiles' copies"), because Android runs accessibility services only in the profile on screen.
3. Clip Send in profile N waits on the hub, which answers "read": an invisible window comes to the front for a moment (the only way Android lets an app read the clipboard), and the clip goes to the hub.
4. The hub makes it the current clip: on the desktop clipboard, and for every other profile, which downloads it and writes it to its own clipboard (allowed from the background). A profile not running gets it when opened, once Clip Send connects (a few seconds).
5. A copy on the desktop (or one KDE Connect brings in) becomes the current clip the same way.
6. Ten minutes after a copy (files: an hour), the hub replaces it with a single space everywhere, so a copy (a password) does not linger: copy again right before pasting if more time passed.

Images and files on the phone: the clipboard holds them as files of Clip Send, which pasting apps read (most messengers paste images; fewer paste other files). **Attach / Choose file → Clip Send** (the file picker's side menu) shows the last copied image or files, which works in every app. Android file managers don't put files on the clipboard: to copy a file, photo or anything else from an app, **Share → Copy everywhere**. On the desktop, files paste where Dolphin's own do (Dolphin, chat apps) and images paste as PNG, the one image type Chromium-based apps (WhatsApp, Discord) take; so a GIF arrives still, and formatted text arrives plain (wl-copy offers one type at a time). Up to 1 GB per copy.

Not sent back: a profile writing a clip it received is a copy too for Android; the hub ignores that profile's notices from the moment it hands the clip over until 3 s after the profile comes back waiting (once the clip is written), and one copy logged twice is read once. Clip Send never sends a clip it wrote itself (its label is "Clip Send").

The hub is reached at `headscale.maximilien.leclei.net:1765` (the router forwards port 1765, as 8443 for Headscale), whatever the VPN: a profile behind Proton VPN goes out through Proton and comes back to the home address (Android's lockdown keeps it from the home network itself, even with Proton's *LAN connections* on); one on Tailscale can also use the tailnet address, `100.64.0.1`, tried next. Anyone can try the port, so: HTTPS with the hub's own certificate (`x86-64_setup/secrets/clipsend_tls.crt`), whose SHA-256 the app pins; **each device has its own client certificate**, named after its Headscale node (`phone-<ID>`, `s9`...), issued by `x86-64_setup/config/clipsend/clipsend_device_cert.sh <name>` from the authority in `x86-64_setup/secrets/clipsend_ca.*`; a connection without one is refused in the TLS handshake, and a certificate is accepted only while its Headscale node exists. **Revoking a lost device: `sudo headscale nodes delete -i <id>`** cuts its tailnet and its Clip Send access within a minute (x86-64-setup-clipsend-nodes publishes the node names every minute). A device acts only under its own name, and a token derived from a shared key (`x86-64_setup/secrets/clipboard_push_key`) is checked too. The hub runs sandboxed (it can write only its cache).

What you see: after each copy, Android's "Clip Send pasted from your clipboard" message and, if the keyboard is open, a short flicker. **After each restart (and each Clip Send update), unlock Owner and tap *Allow*** on the log-access prompt; without it, copies are not noticed (received ones still arrive).

| | |
|---|---|
| Installed | Owner and 10, 13, 22, 24, 26, 28, 29, 31 (accessibility service *Clip Send* on). 23: to do, with its PIN |
| Build | `JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35, build-tools;35.0.0> bash clipsend/build.sh`; signing key in `clipsend/secrets/` (git-ignored, keep it: another key can't update the app) |
| Install | `adb install -r --user <ID> clipsend/clipsend.apk` (**always with `--user`**: without it, every profile gets it; an update reaches every profile that has it), or `pm install-existing --user <ID> local.clipsend` once one profile has it |
| Configure | profile running (`am start-user -w <ID>`), then `adb shell am broadcast --user <ID> -f 0x20 -n local.clipsend/.ConfigReceiver --es hosts headscale.maximilien.leclei.net,100.64.0.1 --ei port 1765 --es key <key> --es pin <SHA-256 of the certificate> --es client "$(config/clipsend/clipsend_device_cert.sh phone-<ID>)"` (`openssl x509 -in secrets/clipsend_tls.crt -outform der \| sha256sum`; `--es name <name>` for a device other than phone-<ID>); only adb can send it (the receiver requires `DUMP`) |
| Permissions | `pm grant --user <ID> local.clipsend android.permission.ACCESS_LOCAL_NETWORK` |
| Turn on | `adb shell settings put --user <ID> secure enabled_accessibility_services local.clipsend/local.clipsend.ClipService` and `... secure accessibility_enabled 1`; Owner also `pm grant --user 0 local.clipsend android.permission.READ_LOGS` |
| Debug | `--ez debug true` to the same broadcast: logs (tag `ClipSend`) what happens; Owner's watcher then logs every line it reads |

Switching profiles over adb sometimes leaves an empty password-like screen: turning the screen off and on again gets past it.


**Privacy:** whatever is copied anywhere (a password from Proton Pass included, images and files too) reaches the clipboard of every one of these profiles, where the foreground app can read it, and the latest image or files are in every profile's file picker: TikTok, WeChat, Meta's apps, Discord, Reddit. Files in the `Syncthing` folder are likewise readable by apps with storage or media access in these profiles.

## Removed and disabled system apps

Checked 2026-11-25 over adb (system packages only, profile by profile). GrapheneOS ships almost no bloat, and nothing was debloated by hand beyond the choices below.

**GrapheneOS defaults, nothing to redo:**
- Every secondary profile (10–33) lacks the same 16 system packages, which GrapheneOS installs only for Owner: SIM/eSIM/carrier and virtualization parts (`com.google.euiccpixel*`, `com.google.android.iwlan`, `com.google.android.rilextension`, `com.android.qns`, `com.android.rkpdapp`, `com.android.DeviceAsWebcam`, `com.android.pacprocessor`, `com.android.proxyhandler`, `com.android.statementservice`, `com.android.appsearch.*`, `com.android.compos.payload`, `com.android.microdroid.empty_payload`, `com.android.privatespace`).
- Disabled in every profile after setup: `app.grapheneos.setupwizard`, `com.android.devicelockcontroller`, `com.android.virtualization.terminal`; in secondary profiles also `app.seamlessupdate.client`, `com.android.stk`, `com.google.android.euicc`.
- Owner: `com.android.privatespace` not installed (Private Space unused).

**Choices to redo:**
- AOSP keyboard (`com.android.inputmethod.latin`) **disabled** in the profiles that use HeliBoard or Gboard instead: 10 Academia, 13 Discord, 17 rednote, 19 Anthropic, 22 Molly, 23 Brave, 27 Google, 28 Proton, 29 Meta, 30 D-BOX, 31 Tencent. Do it after the replacement keyboard is installed and selected:
  ```sh
  for u in 10 13 17 19 22 23 27 28 29 30 31; do adb shell pm disable-user --user $u com.android.inputmethod.latin; done
  ```
- `app.grapheneos.gmscompat.config` **disabled** in 30 D-BOX:
  ```sh
  adb shell pm disable-user --user 30 app.grapheneos.gmscompat.config
  ```

Profile numbers come from creation order; after a rebuild, check them with `adb shell pm list users` and adjust.

## adb without a cable (Wireless debugging, home Wi-Fi only)

Paired with the desktop on 2026-11-26. GrapheneOS has no root here, so the port cannot be fixed: Wireless debugging picks a new port each time it starts, and the desktop finds it by mDNS.

- **Turn on:** Owner → Settings → System → Developer options → **Wireless debugging** (or its quick settings tile: Developer options → *Quick settings developer tiles*). Android turns it off after a restart and when the phone leaves the home Wi-Fi.
- **Connect:** nothing to type. adb sees the phone on the LAN and connects by itself; `adb devices` lists it as `adb-39191FDJH003JE-8fGNet._adb-tls-connect._tcp` (model `Pixel_8`). Use that name with `adb -s`. If it does not show up: `adb mdns services`, then `adb connect <IP>:<port>` with the `_adb-tls-connect` line.
- **Pair again** (new desktop, or after *Revoke USB debugging authorisations*): Wireless debugging → *Pair device with pairing code*, then `adb pair <IP>:<pairing port> <code>` on the desktop.
- **Not over the tailnet:** Tailscale runs only in profile 21, and adbd runs outside it, so the phone's tailnet address does not carry adb.
- Leave Wireless debugging off when it is not needed: while on, any computer on the home Wi-Fi can ask to pair (it still needs the code shown on the phone).

## Not captured here (do these too)

- **Obtainium source URLs:** in each profile that has Obtainium, open Obtainium → Settings → Export, and keep the exported file. Importing it on a new phone re-adds every app with the same source.
- **Aurora Store:** installs from Google Play anonymously; reinstall the same apps by name.
- **Manual APKs:** note where each one came from; prefer switching them to Obtainium or Aurora so they can be rebuilt automatically.
- **App data and logins:** not stored here. Seedvault (Settings → System → Backup) can back up each profile.
- **Profile settings:** permissions per app (network, sensors, storage scopes), sandboxed Google Play toggles, notifications forwarding between profiles.
