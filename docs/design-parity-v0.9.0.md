<div align="center">

# Hualo Design Parity - v0.9.0

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Scope

`v0.9.0` ports the FigCraft v2 family design to every app in the suite:

| App | Screens / states |
|---|---|
| Hualo | Main, notifications (empty / populated), settings, connection details, diagnostics, app info, release notes |
| Hualo Core | Setup, export dialog, import dialog, replace dialog |
| Hualo Relay | Sender screen, forward-all dialog |
| Hualo Manager | Home, migration |

Every screen was implemented in light and dark. The reference set is the 32 PNG captures in
`/home/shadow-x7/Projects/Designs/Apps/Mobile/Hualo/captures/`; the Relay captures are
full-scroll images at 393 x 1104, the rest are 393 x 873.

## Design contract

- Light background `#F5FAF7`, surface `#FFFFFF`, card `#EDF6F1`, tile `#E5F1EA`.
- Dark background `#06100D`, surface `#0B1612`, card `#101D18`, tile `#14241E`.
- Primary `#006B52` light / `#56E0B0` dark; success, warning, info and neutral chip
  containers follow the FigCraft foundations.
- Roboto Regular/Medium/SemiBold and Noto Sans Mono Regular are bundled, so the type does
  not fall back to the OEM sans on Huawei devices.
- Shared metrics: 20 dp page side padding, 16 dp page gaps, 24 dp section headers, 20 dp
  cards, 12 dp list padding, 52/44/48 dp row variants, 44 dp buttons, 48/64 dp fields,
  40 dp segmented control, 88 dp quick tiles, 80 dp notification rows and 320 dp dialogs.
- Icons are exported from the FigCraft vector layers instead of using Material glyphs.

## What changed

- `hualo-ui` now owns the v2 token set, typography, shapes, icon vectors, top bar, cards,
  rows, chips, buttons, fields, segmented control, switch, notification row and dialog.
- Hualo adds in-app App info and Release notes screens and wires System Back through the
  sub-screen stack.
- Hualo Core uses the designed setup page and custom export/import/replace dialogs.
- Hualo Relay uses the designed three-field server card, forwarding card, access card and
  test section; its confirmation dialog is the designed 320-wide dialog.
- Hualo Manager follows the designed Home structure (latest release, compatibility names,
  four installed apps) and the actionable migration stepper.
- Fields draw the floating label notch over the border; dialogs use a single custom scrim
  and sit at the reference top offset.

## Verification

- `./gradlew assembleDebug test assembleRelease lintDebug` succeeds.
- The screens were installed on a 1080 x 2400 / 440 dpi emulator (393 x 873 dp) and
  compared against the captured frames in both `night yes` and `night no` modes.
- Dynamic values remain live: suite/core versions, device and Android release, relay URL
  and pin state, notification timestamps and notification contents. The sample values in
  the design file (`0.6.1`, `HUAWEI PPA-LX2`, `192.168.1.100:8788`, ...) are illustrative.
- The shipped UI copy is the design's English copy. The existing Arabic string resources
  are kept and RTL remains enabled, but the v2 copy is not translated in this release.

## Related

- [Architecture](architecture.md)
- [Notification Center](notification-center.md)
- [Update path](update.md)
