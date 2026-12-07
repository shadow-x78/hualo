<div align="center">

<a href="https://github.com/shadow-x78/hualo">
  <img src="assets/logo/hualo-banner.png" alt="Hualo banner" width="100%" />
</a>

# Hualo

GMS/FCM compatibility for Huawei devices without Google Mobile Services.

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=for-the-badge&logo=semver)](CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=for-the-badge&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=for-the-badge&logo=kotlin)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750a4?style=for-the-badge)
![No root](https://img.shields.io/badge/root-not%20required-dc2626?style=for-the-badge)

</div>

---

## Language

<a href="README.md">🇬🇧 English</a> · <a href="README_AR.md">🇸🇦 العربية</a>


---

**Website:** [shadow-x78.github.io/hualo](https://shadow-x78.github.io/hualo/)

---

## Table of Contents

- [Overview](#overview)
- [Why Hualo](#why-hualo)
- [Features](#features)
- [Apps](#apps)
- [How it works](#how-it-works)
- [Requirements](#requirements)
- [Build](#build)
- [Install](#install)
- [Notifications and relay](#notifications-and-relay)
- [Compatibility and limits](#compatibility-and-limits)
- [Verification](#verification)
- [Project structure](#project-structure)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [Security](#security)
- [Licensing](#licensing)

---

<a id="overview"></a>
## Overview

Hualo replaces the Google Mobile Services push core with a clean-room Android app. It runs as `com.google.android.gms` on a Huawei phone that has no real GMS, performs Google check-in, obtains Firebase Installation tokens, registers FCM tokens through `register3`, keeps the MCS connection, and delivers messages to the app that requested them.

No root, unlocked bootloader, Magisk module, signature spoofing or system-partition change is required. Hualo is a normal user app because the GMS package name is free on GMS-free Huawei devices.

---

<a id="why-hualo"></a>
## Why Hualo

| Problem | Hualo approach |
| :--- | :--- |
| Huawei phones ship without GMS, so FCM apps get no push | Clean-room check-in, FIS, `register3`, MCS and C2DM delivery |
| microG needs signature spoofing or a system patch | Hualo is installed as a normal app under the free GMS package name |
| Push dies after reboot or Doze | Foreground MCS service, boot receiver, 2-hour safety alarm and 15-minute retry on failure |
| Reconnects duplicate queued messages | `SelectiveAck`, `StreamAck` and persisted `received_persistent_id` values |
| Signature-checking apps cannot run locally | Per-app patch, notification relay from a real GMS device, or the browser GMS Gateway |
| Google UI language on every screen | Hualo apps use Material 3 Expressive with a branded light and dark theme |

---

<a id="features"></a>
## Features

- Clean-room Google check-in and Firebase Installation token flow
- Firebase Messaging 26 binder contract: register/delete, message handled, retained proxied data
- MCS transport over TLS with acknowledgment and persistent-id replay
- C2DM delivery to force-stopped and Doze-restricted apps
- Material 3 Expressive UI for Hualo, Notification Center, Relay and Core settings
- Signed notification relay with TLS pinning, HMAC-SHA256 and AES-GCM
- All-app relay forwarding by default, with selected-app mode and per-package exclusions
- Notification Center preserving title, body, icon, color and channel
- No root, no system modification and no Google-signed binary

---

<a id="apps"></a>
## Apps

| App | Package | Role |
| :--- | :--- | :--- |
| **Hualo** | `com.hualo.core` | Main companion: core status, relay, diagnostics and notification center |
| **Hualo Core** | `com.google.android.gms` | Push engine: check-in, FIS, registration, MCS and C2DM delivery |
| **Hualo Store** | `com.android.vending` | Lightweight availability stub for apps that check for Play Store |
| **Hualo Relay** | `com.hualo.relaysender` | Optional sender for a second device with real Google services |

`Hualo Core` and `Hualo Store` keep the compatibility package names. `Hualo` and `Hualo Relay` use Hualo-owned IDs.

---

<a id="how-it-works"></a>
## How it works

```text
Firebase backend
  -> Google MCS
  -> Hualo Core (com.google.android.gms)
  -> C2DM receive broadcast
  -> Firebase Messaging service
  -> app notification
```

For apps that verify Google's certificate, run them on a GMS device and forward their notifications through Hualo Relay to Hualo's Notification Center.

---

<a id="requirements"></a>
## Requirements

- Huawei device without Google Mobile Services and with the `com.google.android.gms` package free
- Android 10 or newer
- JDK 17
- Android SDK platform 37 for the current Material 3 1.5 build
- Gradle wrapper 9.5.0, Kotlin 2.4.21 and AGP 9.3.1

---

<a id="build"></a>
## Build

```bash
./gradlew :cleanroom-core:assembleDebug \
  :store-stub:assembleDebug \
  :control-app:assembleDebug \
  :relay-sender:assembleDebug
```

Unit tests and lint:

```bash
./gradlew :cleanroom-fcm:test :core-contracts:test \
  :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:lintDebug :control-app:lintDebug \
  :relay-sender:lintDebug :store-stub:lintDebug
```

Dependency audit:

```bash
python3 tools/audit-dependencies.py
```

---

<a id="install"></a>
## Install

```bash
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
tools/tune-device.sh
```

Then open **Hualo Core**, disable battery optimization and allow auto-start. Updates to Hualo Core must use `adb install -r`; uninstalling it resets the server-issued check-in identity and cached app tokens.

---

<a id="notifications-and-relay"></a>
## Notifications and relay

- Apps that use FCM and run locally receive push through Hualo Core. They do not need to stay open; FCM wakes force-stopped apps through the C2DM broadcast.
- Apps that verify the Google signature cannot pass that check locally. Options: patch the app's own check, run it on a real GMS device with relay, or use the GMS Gateway.
- Relay is optional. It is off until a second GMS device is paired with the URL, token and TLS pin shown in Hualo.
- All-app forwarding is the default. Selected-app mode and exclusions are available for sensitive notifications.

See [Notification relay](docs/notification-relay.md), [GMS Gateway](docs/gms-gateway.md), and [Signature apps](docs/signature-apps.md).

---

<a id="compatibility-and-limits"></a>
## Compatibility and limits

- Google signature enforcement and Play Integrity are cryptographic boundaries; no user-space core can pass them.
- HMS-only apps receive notifications from Huawei Push Kit; Hualo does not proxy HMS.
- Existing cached FCM tokens from a previous Hualo Core install need one app-side token refresh after a full core reinstall.
- The Store stub supplies package presence only. It does not provide billing, downloads or Google's signing certificate.

Full matrix: [`docs/compatibility-matrix.md`](docs/compatibility-matrix.md).

---

<a id="verification"></a>
## Verification

- 57 JVM tests pass, 0 fail, 5 gated live tests skipped
- All app lint tasks pass with no `UnusedResources` or owned `ObsoleteSdkInt` findings
- Firebase 26 token registration, live HTTP v1 delivery, Doze delivery, reboot persistence and forced-stop wake were verified on a Huawei PPA-LX2
- Evidence and dated device notes: [`docs/evidence/`](docs/evidence/), [`docs/device-revenge.md`](docs/device-revenge.md)

---

<a id="project-structure"></a>
## Project structure

| Path | Purpose |
| :--- | :--- |
| `cleanroom-core` | The GMS-compatible Android app and foreground MCS service |
| `cleanroom-fcm` | Check-in, FIS, registration, MCS, protobuf and TLS transport |
| `core-contracts` | Shared FCM payload, capability and JSON types |
| `control-app` | Hualo companion, relay receiver, Notification Center and diagnostics |
| `relay-sender` | Optional sender for a GMS device |
| `relay-protocol`, `relay-tls` | Relay envelope, pinning and crypto |
| `secure-prefs` | Keystore-backed encrypted preferences |
| `gmscore-fcm` | Core status and registration gateway |
| `store-stub`, `hualo-ui` | Play Store stub and the Material 3 Expressive theme |
| `docs/`, `tools/` | Runbooks, evidence and maintenance scripts |

---

<a id="documentation"></a>
## Documentation

- [Clean-room FCM](docs/cleanroom-fcm.md)
- [Cloud Messaging binder](docs/cloud-messaging-binder.md)
- [Notification relay](docs/notification-relay.md)
- [Signature apps](docs/signature-apps.md)
- [Compatibility matrix](docs/compatibility-matrix.md)
- [Architecture](docs/architecture.md)
- [Security model](docs/security.md)

---

<a id="contributing"></a>
## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md). Work branches use `feature/`, `fix/`, `docs/` or `chore/`; commits use `hualo | <type>: <description>`.

---

<a id="security"></a>
## Security

Report vulnerabilities through GitHub's private security advisories. See [SECURITY.md](SECURITY.md) for the trust model, supported versions and the signature boundary.

---

<a id="licensing"></a>
## License

Hualo is free software under the GNU General Public License v3.0 or later. See [LICENSE](LICENSE).

The clean-room code in `cleanroom-fcm` and `cleanroom-core` is Hualo's original implementation. Protocol compatibility constants follow Chromium's BSD-licensed MCS definition and the Android check-in schema; no microG source is included. The relay TLS identity uses Bouncy Castle (MIT); the clean-room protocol notice is kept at [NOTICE-cleanroom.txt](NOTICE-cleanroom.txt).

---

<div align="center">

Built by <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[Documentation](docs/) ·
[Security](SECURITY.md) ·
[Contributing](CONTRIBUTING.md)

</div>
