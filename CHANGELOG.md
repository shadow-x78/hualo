# Changelog

All notable changes to Hualo are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses a `core-version` badge rather than a single app version.

## [Unreleased]

### Added

- Clean-room Google check-in, Firebase Installations, `register3`, MCS and C2DM delivery.
- Firebase Messaging 26 binder contract and MCS acknowledgement with persistent-id replay.
- Material 3 Expressive apps: Hualo, Notification Center, Relay and Core settings.
- Signed notification relay with all-app default forwarding, selected-app mode and exclusions.
- Hualo brand icons, adaptive launcher assets and the notification mark.

### Changed

- Owned packages and application IDs renamed to `com.hualo.*`; compatibility IDs `com.google.android.gms` and `com.android.vending` are fixed.
- Core watchdog now schedules a two-hour safety alarm while connected and a 15-minute retry only on failure.
- Removed the local C2DM bridge, its allowlist and the HMS probe row.

### Fixed

- MCS reconnect no longer replays the queued messages.
- Force-stopped and Doze-restricted apps wake for a valid FCM delivery.
- Orphan translations and unused Bridge resources removed; lint is clean.

### Removed

- Test-only Firebase and security probe applications.
- Legacy microG source fork, Magisk packaging and the local bridge modules.

## [0.3.18] - 2026-12-07

### Added

- Cloud-messaging binder, acknowledgement and persistent-id replay.
- Verified live FCM registration, HTTP v1 delivery, reboot persistence, Doze delivery and force-stop wake.
- Material 3 Expressive UI and the Hualo icon family.

### Changed

- Version name is `0.3.18` (no suffix).

[Unreleased]: https://github.com/shadow-x78/hualo/compare/v0.3.18...HEAD
[0.3.18]: https://github.com/shadow-x78/hualo/releases/tag/v0.3.18
