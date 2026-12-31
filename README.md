# CTLink

[English](README.md) | [简体中文](README.zh-CN.md)

Android → Cadillac CT5 OEM head unit wireless screen-mirroring bridge.

CTLink is an independent community project that connects an Android phone (Xiaomi / HyperOS, through CarWith's local
CarLife channels) to a wireless CarPlay receiver as the CarPlay *phone* side. It is developed and tested against the
Cadillac CT5 OEM head unit. It is not affiliated with, endorsed by, or an official part of any upstream project.

> This is an experimental project. Only the single vehicle / phone combination listed below has been verified; do not
> assume other models, head-unit firmware versions or phones work.

## Supported scope

CTLink is **not** a universal CarPlay bridge. Only this combination has been verified:

- **Head unit:** 2024 Cadillac CT5 OEM head unit (General Motors **A2LL**, 33-inch curved display).
- **Phone:** Xiaomi / Redmi on HyperOS with CarWith installed.
- **First-time setup:** enter **this phone's own** real Bluetooth MAC in the app, then pair and authorize this phone in
  the head unit's wireless CarPlay menu (remove the old phone first when switching phones).

Other vehicles — including other Cadillac models such as CT6 (O1SL_2) — other head-unit firmware versions, and other
phone brands are **not supported**; they typically fail at `0x4300`/`0x4301` or AirPlay `SETUP`. Adding another head unit
requires real-vehicle logs and a dedicated compatibility profile; see [Reporting problems](#reporting-problems).

## Goals

- Connect an Android phone to a Cadillac CT5 OEM head unit over wireless CarPlay.
- Complete Bluetooth iAP2 pairing and protocol exchange.
- Join the head unit's Wi-Fi network and establish the CarWith / CarLife session.
- Show navigation video on the head unit with touch input and audio.
- Keep the first-connection flow simple: **no automatic reconnect** (the app does not loop on disconnects).
- Improve session stability and screen fitting across phone and head-unit resolutions.

## Architecture

```text
Android Phone
     |
     | Bluetooth (iAP2 / RFCOMM)
     v
Wi-Fi transport (app-private network)
     |
     v
CarWith / CarLife + AirPlay protocol bridge
     |
     v
Video / Audio / HID
     |
     v
Cadillac CT5 OEM Head Unit
```

## Upstream projects and credits

CTLink is derived from the following open-source projects:

| Project | Repository | Upstream license |
| --- | --- | --- |
| CT5-CarWith-Bridge (direct baseline, also packaged as `mcarplay-ct5-source`) | https://github.com/liuuuuug/CT5-CarWith-Bridge | Whole-tree baseline @ `0205884`; lineage recorded in `NOTICE` |
| mcarplay (and its ancestor CarDeck) | https://github.com/wangxso/mcarplay | MIT |
| DroidCar (merged protocol implementation) | https://github.com/ezn24/DroidCar | GPL-3.0-or-later (relicensed as GPL-3.0-only under §13) |

Thanks to the original authors and the open-source community. Upstream copyright and permission notices are preserved.
See [LICENSE](LICENSE), [NOTICE](NOTICE), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and
[DISCLAIMER.md](DISCLAIMER.md) for details.

## Test environment

| Item | Configuration |
| --- | --- |
| Vehicle | 2024 Cadillac CT5 (GM A2LL head unit, software 6.0, 1896×554 curved screen) |
| Phone | Redmi Turbo 5 Pro |
| Android | Android 17 |
| System | HyperOS 4.0.5 |
| Head unit side | OEM wireless CarPlay + CarWith / Baidu CarLife+ |

This is the only verified real-vehicle combination; other baseline combinations are listed in
[DISCLAIMER.md](DISCLAIMER.md). It does not imply compatibility with every CT5 configuration, head-unit firmware or any
other vehicle.

## Features and status

**Status:** experimental, current release `v1.0.3`.

| Feature | Status |
| --- | --- |
| Bluetooth device link / iAP2 protocol | Implemented; the phone's own Bluetooth address must be entered manually |
| Wi-Fi app-private network | Implemented; the app asks to join the head unit's hotspot |
| CarWith / AirPlay session | Implemented |
| Navigation video and touch | Implemented; taps work (verified with Amap) |
| Video transport | Implemented; 30 FPS on both ends is recommended |
| Audio choice | Choose "audio on" or "video only (smoother)" when connecting |
| Continuous projection | Verified on the real vehicle for 5+ minutes; long-duration testing continues |
| Automatic reconnect | **Disabled**; reconnect manually after a disconnect |
| UI | Two pages (Connect, Settings) with three themes (system / light / dark) |
| Update check | Fixed source: GitHub Releases of `liuuuuug/CTLink` |
| Diagnostic logs | Export as redacted or unredacted; the running log only covers the current process |

## Recommended configuration (verified on the vehicle)

1. **Head-unit screen calibration:** on the head unit open
   `Settings → More connections → CarWith → My car → Baidu CarLife+ → projection screen calibration`.
2. **Head-unit frame rate:** in CarWith settings change the default **20 FPS to 30 FPS** (temporarily move the ruler if it
   covers the option).
3. **Screen ruler:** after changing the frame rate, restore the recommended values **top 0, bottom 100, left 0, right 100**.
4. **Phone-side frame rate:** `Settings → Car display → Display → target frame rate` to **30 FPS**. **Both ends must be
   set to 30 FPS**; changing only one side has no effect.
5. **Audio:** "video only (smoother)" is more stable; "audio on" requires the "screen projection" permission.
6. **Why 30 FPS:** at 60 FPS the picture stutters more often in practice, so 30 FPS on both ends is the current recommendation.

### Connection and network notes

- **Local Bluetooth address:** Android 11+ does not allow reading the real MAC address. Copy **this phone's** Bluetooth
  address from system settings and enter it in the app; do not reuse an old phone's or someone else's address. Otherwise
  the CT5 will not acknowledge `0x4300` or deliver `0x4301` endpoint information. When switching phones, first remove
  the old phone from the head unit, then pair and authorize the new phone under Mobile devices → Add new device → Apple
  CarPlay (Wireless).
- **Wi-Fi:** the app joins the head unit hotspot through an app-private network request (confirm the system dialog).
  **Do not keep the phone manually connected** to the head unit's internet-less hotspot: manual connection can cut the
  phone off from the internet. Projection traffic stays on the local link; public traffic keeps using mobile data.
- **Permissions:** grant notifications, location, microphone, nearby devices, background pop-up and overlay permissions
  as guided in the app, and set the battery policy to unrestricted.
- Step-by-step illustrated instructions are in the project docs.

## Known issues

1. The head unit occasionally borrows the main display (native UI, voice or media pop-up). After it returns, the next
   key frame is needed, which can cause a 0.6–1.1 s pause.
2. At 60 FPS the source can periodically drop frames; 30 FPS on both ends with "video only" is preferred.
3. Phone calls and call audio have not been thoroughly tested.
4. Only the test configuration above has been verified; other phones, vehicles and head-unit firmware are not guaranteed.

These issues are being investigated with real-vehicle logs and protocol analysis.

## Download and install

Download the APK for the version you want from GitHub Releases. Make sure the phone allows installing apps from that
source. If an older debug build is installed, uninstall it before installing the release-signed APK; later releases share
the same signing key and update in place (in-app updates are available from the Connect screen).

## Reporting problems

When reporting connection failures, black screens or unexpected disconnects, please include:

- Phone model and Android version.
- Vehicle model and head-unit software version.
- App version.
- The stage where the failure happens.
- A **redacted** diagnostic log.
- Steps that reproduce the problem.

Always export the **redacted** log before sharing it. Never publish real Bluetooth MAC addresses, Wi-Fi passwords,
authentication keys or unredacted device information.

## Documentation

- [docs/README.md](docs/README.md) — documentation index (architecture, protocol, development, history)
- [BUILD.md](BUILD.md) — toolchain, build, signing and release
- [CONTRIBUTING.md](CONTRIBUTING.md) — pull requests, formatting, tests and licensing
- [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) (Chinese) — baseline, locked scope and roadmap
- [CHANGELOG.md](CHANGELOG.md) — release notes

## License

CTLink as a whole is licensed under the GNU General Public License v3.0 only (GPL-3.0-only). Copyright notices and
licenses of upstream projects and third-party components remain in force. See [LICENSE](LICENSE), [NOTICE](NOTICE) and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Disclaimer

This is an independent open-source research and experimental project. It is not authorized, endorsed or sponsored by
Apple, Cadillac, General Motors, Xiaomi or Baidu. CarPlay, AirPlay, Cadillac, CT5, Xiaomi / CarWith and Baidu CarLife are
trademarks of their respective owners and are used here only descriptively; the app icon is original vector artwork drawn
for this project and is not an official logo of any of them. See [DISCLAIMER.md](DISCLAIMER.md).

Compatibility with all vehicles, head-unit firmware or Android devices is not guaranteed. Install, connect and test only
while the vehicle is safely parked. Do not operate the app while driving.
