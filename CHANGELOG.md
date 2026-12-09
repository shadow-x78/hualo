# Changelog

All notable changes to Hualo are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses a `core-version` badge rather than a single app version.

## [v0.9.0] - 2026-12-09

### Added

- Full FigCraft v2 design parity for Hualo, Hualo Core, Hualo Relay and Hualo Manager in light and dark, covering the 32 captured states: main, notifications, settings, connection details, diagnostics, app info, release notes, Core setup and dialogs, Relay and its forward-all dialog, Manager home and migration.
- Bundled Roboto Regular/Medium/SemiBold and Noto Sans Mono Regular so the rendered type matches the design on non-AOSP devices.
- Exported FigCraft icon vectors, the two-tone settings control, notched fields, custom segmented control, 44 x 26 switch, 320-wide dialogs and a warning hero.
- In-app App info and Release notes screens; Manager migration steps are actionable and the Home screen follows the reference structure.
- Theme-aware status/navigation bars and light/dark launch backgrounds for every app.

### Fixed

- Hero, section, row, tile and notification line heights now match the captures; quick actions, settings cards and the Relay sections align to the reference positions.
- Filled fields cut a clean label notch; dialog scrims are single-layer and dialogs sit at the reference top offset.
- Notification timestamps use the design's `min`/`hr` formatting.
- System Back now returns from control sub-screens to Settings and from Settings to Main.

### Changed

- Suite version is `0.9.0`; Core `252432048`; Hualo/Relay/Manager codes `12/12/8`; Store remains `40.2.28-hualo` (`84022638`).

## [v0.8.0] - 2026-12-08

### Security

- Pinned GitHub Actions to commit SHAs.
- Bounded identity-backup import to 64 KiB.
- Refused APK downgrades in Hualo Manager.
- Restricted the Core diagnostics provider to its registration path.
- Added the independent security review report.

### Changed

- Suite version is `0.8.0`; Core `252432047`; Bridge/Relay/Manager codes `11/11/7`.

## [v0.7.3] - 2026-12-08

### Changed

- Exact per-app bridge/core/store/relay/manager logos replace the generic app mark in every app bar and Manager list.
- Quick-action icons use the exported design vectors.
- Manager compares the latest release tag with the installed version and reports `Hualo is up to date` instead of showing install targets.
- Suite version is `0.7.3`; Core `252432046`; Bridge/Relay/Manager codes `10/10/6`.

## [v0.7.2] - 2026-12-08

### Changed

- Hualo, Hualo Core, Hualo Relay and Hualo Manager screens now follow the final mobile design: compact branded app bar, status pills, hero cards, quick-action tiles, grouped settings rows and the migration stepper.
- Notification Center uses the grouped notification list with a top-bar Clear action.
- Suite version is `0.7.2`; Core `252432045`; Bridge/Relay/Manager codes `9/9/5`.

## [v0.7.1] - 2026-12-08

### Added

- Manager diagnostics read the Core registration ledger (package names and timestamps only) through a signature-protected provider.
- Notification recovery runbook for stale tokens after a Core identity migration.

### Changed

- Suite version is `0.7.1`; Core `versionCode` 252432044; Bridge/Relay/Manager codes `8/8/4`.

## [v0.7.0] - 2026-12-08

### Changed

- Applied the new Hualo app-family artwork to Bridge, Core, Store, Relay and Manager launchers, adaptive icons and notification mark.
- Store is `40.2.28-hualo` (`versionCode` 84022638); suite is `0.7.0` with Core `252432043` and Bridge/Relay/Manager codes `7/7/3`.
- Updated the GitHub banner, social image and app-family artwork.

## [v0.6.1] - 2026-12-07

### Changed

- Hualo Store uses the new block-glyph launcher icon and moves to `40.2.27-hualo` (`versionCode` 84022637).
- Suite version is `0.6.1`; Core is `252432042`, Bridge/Relay/Manager are versionCode `6`/`6`/`2`.

## [v0.6.0] - 2026-12-07

### Added

- Hualo Manager (`com.hualo.manager`): device check, signed release browser, checksum and certificate verification, per-app install/update through PackageInstaller, debug-to-release migration guidance, relay shortcuts and redacted diagnostics.
- Manager self-update target and release-parser tests.

### Changed

- Suite version moved to `0.6.0`; Core `versionCode` is `252432041`; Bridge/Relay `versionCode` are `5`.

### Security

- Manager pins the release certificate and per-file SHA-256, requires user consent, and never installs silently.

### Known limits

- The production gates for battery/Doze soak, multi-device matrix and external security review remain open; this is a pre-production Manager release.

## [v0.4.2] - 2026-12-07

### Added

- Read-only GitHub release check in Hualo, throttled to once per 24 hours, with a link to the signed release page.

### Security

- Updates remain user-approved; Android enforces the signing certificate and Hualo never installs silently.

## [v0.4.1] - 2026-12-07

### Added

- Android CI that runs JVM tests, debug builds, lint and the OSV audit.
- Tag-only release job that restores the offline keystore from GitHub secrets, builds signed APKs, verifies certificates and publishes checksums.

## [v0.4.0] - 2026-12-07

### Added

- Release signing configuration through an offline keystore outside the repository.
- R8 shrinking for all apps, explicit `debuggable=false`, and signed release APKs.

### Changed

- Suite version is now `0.4.0`; Hualo-owned app version names follow the suite.
- Core `versionCode` is `252432038`; Bridge and Relay `versionCode` are `2`.

## [v0.3.19] - 2026-12-07

### Added

- Encrypted check-in identity export and import through the system document picker, with PBKDF2-HMAC-SHA256 and AES-GCM.

### Verified

- JVM round-trip, wrong-passphrase and tamper tests for the backup format.

## [v0.3.18] - 2026-12-07

### Added

- Clean-room Google check-in, Firebase Installations, `register3`, MCS and C2DM delivery.
- Firebase Messaging 26 binder contract and MCS acknowledgement with persistent-id replay.
- Material 3 Expressive apps: Hualo, Notification Center, Relay and Core settings.
- Signed notification relay with all-app default forwarding, selected-app mode and exclusions.
- Hualo brand icons, adaptive launcher assets and the notification mark.
- Verified live FCM registration, HTTP v1 delivery, reboot persistence, Doze delivery and force-stop wake.

### Changed

- Owned packages and application IDs renamed to `com.hualo.*`; the compatibility IDs `com.google.android.gms` and `com.android.vending` are fixed.
- Core watchdog now schedules a two-hour safety alarm while connected and a 15-minute retry only on failure.
- Version name is `0.3.18` (no suffix).

### Fixed

- MCS reconnect no longer replays the queued messages.
- Force-stopped and Doze-restricted apps wake for a valid FCM delivery.
- Orphan translations and unused Bridge resources removed; lint is clean.

### Removed

- Test-only Firebase and security probe applications.
- Legacy microG source fork, Magisk packaging and the local bridge modules.

[v0.9.0]: https://github.com/shadow-x78/hualo/releases/tag/v0.9.0
[v0.8.0]: https://github.com/shadow-x78/hualo/releases/tag/v0.8.0
[v0.7.3]: https://github.com/shadow-x78/hualo/releases/tag/v0.7.3
[v0.7.2]: https://github.com/shadow-x78/hualo/releases/tag/v0.7.2
[v0.7.1]: https://github.com/shadow-x78/hualo/releases/tag/v0.7.1
[v0.7.0]: https://github.com/shadow-x78/hualo/releases/tag/v0.7.0
[v0.6.1]: https://github.com/shadow-x78/hualo/releases/tag/v0.6.1
[v0.6.0]: https://github.com/shadow-x78/hualo/releases/tag/v0.6.0
[v0.4.2]: https://github.com/shadow-x78/hualo/releases/tag/v0.4.2
[v0.4.1]: https://github.com/shadow-x78/hualo/releases/tag/v0.4.1
[v0.4.0]: https://github.com/shadow-x78/hualo/releases/tag/v0.4.0
[v0.3.19]: https://github.com/shadow-x78/hualo/releases/tag/v0.3.19
[v0.3.18]: https://github.com/shadow-x78/hualo/releases/tag/v0.3.18
