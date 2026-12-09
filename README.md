<div align="center">

<a href="https://github.com/shadow-x78/hualo">
  <img src="https://raw.githubusercontent.com/shadow-x78/hualo/main/assets/logo/github-banner-1600x400.png" alt="Hualo banner" width="100%" />
</a>

# Hualo

GMS/FCM compatibility for Huawei devices without Google Mobile Services.

[![Version](https://img.shields.io/badge/version-0.9.0-2563eb?style=for-the-badge&logo=semver)](CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=for-the-badge&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=for-the-badge&logo=kotlin)

</div>

---

## Language

<a href="README.md">🇬🇧 English</a> · <a href="README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Overview](#overview)
- [Comparison](#comparison)
- [Use cases](#use-cases)
- [Features](#features)
- [Supported apps](#supported-apps)
- [Installation](#installation)
- [Usage](#usage)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [FAQ](#faq)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

---

<a id="overview"></a>
## Overview

Hualo replaces the Google Mobile Services push core on a Huawei phone with a clean-room Android app. It installs as `com.google.android.gms`, performs Google check-in, obtains Firebase Installation auth tokens, registers FCM tokens through `register3`, maintains the MCS connection, and delivers each message to the app that owns it.

It runs without root, an unlocked bootloader, Magisk, signature spoofing or a system-partition change. That is possible because the GMS package name is free on a Huawei device that ships without real Google services.

<a id="comparison"></a>
## Comparison

| Capability | microG | Native GMS | **Hualo** |
| :--- | :---: | :---: | :---: |
| Runs without root or system patch | ⚠️ often needs signature spoofing | ✅ stock firmware | ✅ user app |
| GMS package name | ⚠️ spoofed | ✅ Google-signed | ✅ free package name |
| FCM check-in, FIS, `register3`, MCS | ✅ | ✅ | ✅ clean-room |
| Google signature checks | ❌ | ✅ | ❌ boundary |
| Play Integrity | ❌ | ✅ | ❌ boundary |
| Huawei-friendly install | ⚠️ | ❌ GMS absent | ✅ one APK install |
| UI | plain | Google | Material 3 Expressive |
| Notification relay for signed apps | ❌ | N/A | ✅ optional |

<a id="use-cases"></a>
## Use cases

- Restore FCM push on a Huawei phone that has no Google services and cannot be rooted.
- Keep a signed app such as a banking or enterprise app on a real GMS device and forward its notifications to the Huawei phone.
- Replace a microG setup that needs signature spoofing with a normal user app.
- Diagnose FCM registration and MCS delivery without a Google account on the device.

<a id="features"></a>
## Features

- Clean-room Google check-in and Firebase Installation auth
- Firebase Messaging 26 binder: register/delete, message handled and retained proxied data
- MCS over TLS with `SelectiveAck`, `StreamAck` and persistent-id replay
- C2DM delivery to force-stopped and Doze-restricted apps
- Foreground core service with a two-hour safety alarm and a 15-minute retry on failure
- Material 3 Expressive UI with a branded light and dark theme
- Signed relay with TLS pinning, HMAC-SHA256 and AES-GCM
- All-app relay forwarding by default, selected-app mode and per-package exclusions
- Notification Center preserving title, body, icon, color and channel
- No root, system modification or Google-signed binary

<a id="supported-apps"></a>
## Supported apps

| App | Package | Role |
| :--- | :--- | :--- |
| **Hualo** | `com.hualo.core` | Main companion: core status, relay, diagnostics and Notification Center |
| **Hualo Core** | `com.google.android.gms` | Push engine: check-in, FIS, registration, MCS and C2DM delivery |
| **Hualo Store** | `com.android.vending` | Lightweight availability stub for Play Store checks |
| **Hualo Relay** | `com.hualo.relaysender` | Optional sender for a real GMS device |
| **Hualo Manager** | `com.hualo.manager` | Signed installer and lifecycle manager for the suite |

`Hualo Core` and `Hualo Store` keep the compatibility package names. `Hualo` and `Hualo Relay` use Hualo-owned IDs.

<a id="installation"></a>
## Installation

Requirements: Android 10+, JDK 17, Android SDK platform 37, Gradle wrapper 9.5.0, Kotlin 2.4.21 and AGP 9.3.1.

```bash
./gradlew :cleanroom-core:assembleDebug \
  :store-stub:assembleDebug \
  :control-app:assembleDebug \
  :relay-sender:assembleDebug

adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
tools/tune-device.sh
```

Then open **Hualo Core**, disable battery optimization and allow auto-start. Update Hualo Core with `adb install -r`; uninstalling it resets the server-issued check-in identity and cached app tokens.

Unit tests, lint and dependency audit:

```bash
./gradlew :cleanroom-fcm:test :core-contracts:test \
  :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:lintDebug :control-app:lintDebug \
  :relay-sender:lintDebug :store-stub:lintDebug
python3 tools/audit-dependencies.py
```

<a id="usage"></a>
## Usage

- **Local FCM:** install the app normally. Hualo Core registers its token, and FCM wakes the app when a message arrives, even if the app is closed or force-stopped.
- **Relay:** enable the relay in Hualo, copy the URL, token and TLS pin, then pair Hualo Relay on a second GMS device. All-app forwarding is the default; selected-app mode and exclusions are available for sensitive notifications.
- **Notification Center:** shows relayed notifications with the original title, body, icon, color and channel.
- **Signature-checking apps:** patch the app's own local check, run it on a real GMS device with the relay, or use the browser GMS Gateway.
- **HMS apps:** Huawei Push Kit delivers their notifications natively; Hualo does not proxy HMS.
- **Google Maps:** the native app needs the Google-signed Maps SDK and GServices; it shows a blank map with Hualo Core. Use `maps.google.com`, Petal Maps/HERE, or a real GMS device. See [the analysis](docs/google-maps-analysis.md).

<a id="architecture"></a>
## Architecture

```text
Firebase backend
  -> Google MCS
  -> Hualo Core (com.google.android.gms)
  -> C2DM receive broadcast
  -> Firebase Messaging service
  -> app notification
```

| Component | Responsibility |
| :--- | :--- |
| `cleanroom-core` | GMS-compatible app, foreground MCS service and local C2DM delivery |
| `cleanroom-fcm` | Check-in, FIS, `register3`, MCS, protobuf and TLS transport |
| `core-contracts` | Shared FCM payload, capability and JSON types |
| `control-app` | Hualo companion, relay receiver, Notification Center and diagnostics |
| `relay-sender`, `relay-protocol`, `relay-tls` | Optional relay sender, envelope and pinned crypto |
| `secure-prefs` | Keystore-backed encrypted preferences |

<a id="project-structure"></a>
## Project structure

```
hualo/
├── cleanroom-core/     # app installed as com.google.android.gms
├── cleanroom-fcm/      # check-in, FIS, register3, MCS, TLS
├── core-contracts/     # shared FCM and capability types
├── control-app/        # Hualo companion and Notification Center
├── hualo-manager/      # signed installer and lifecycle manager
├── relay-sender/       # optional sender for a GMS device
├── relay-protocol/     # relay envelope and policy
├── relay-tls/          # pinned TLS and crypto
├── secure-prefs/       # Keystore-backed preferences
├── gmscore-fcm/        # core status and registration gateway
├── store-stub/         # com.android.vending availability stub
├── hualo-ui/           # Material 3 Expressive theme
├── assets/logo/        # banners and app family
├── docs/               # guides and dated evidence
└── tools/              # install, tuning and audit scripts
```

<a id="faq"></a>
## FAQ

<details>
<summary><b>Does Hualo need root?</b></summary>
<br>
No. It installs as a normal app because the GMS package name is free on a GMS-free Huawei device.
</details>

<details>
<summary><b>Will every app get notifications?</b></summary>
<br>
Apps that use FCM and do not verify Google's signature work through Hualo Core. Signature and Play Integrity checks are cryptographic boundaries; those apps need a patch, a real GMS device with relay, or the GMS Gateway.
</details>

<details>
<summary><b>Why did notifications stop after reinstalling Hualo Core?</b></summary>
<br>
The check-in identity is server-issued and lost on uninstall. Cached FCM tokens need one app-side refresh; future updates must use <code>adb install -r</code>.
</details>

<details>
<summary><b>What is Hualo Store?</b></summary>
<br>
A package-presence stub for apps that check for Play Store. It does not provide downloads, billing or Google's certificate.
</details>

<details>
<summary><b>Does the app need to stay open for notifications?</b></summary>
<br>
No. FCM wakes a force-stopped app through the C2DM broadcast once its token is valid.
</details>

<a id="documentation"></a>
## Documentation

The guides are kept in [`docs/`](docs/) and versioned with the source.

| Document | Description |
|----------|-------------|
| [ARCHITECTURE.md](docs/architecture.md) | System topology, components and failure surfaces |
| [CLEANROOM FCM](docs/cleanroom-fcm.md) | Check-in, FIS, register3, MCS and delivery |
| [CLOUD MESSAGING BINDER](docs/cloud-messaging-binder.md) | Messenger transaction contract and evidence |
| [NOTIFICATION RELAY](docs/notification-relay.md) | Pairing, forwarding modes and TLS envelope |
| [SIGNATURE APPS](docs/signature-apps.md) | Per-app signature behaviour and no-root routes |
| [COMPATIBILITY MATRIX](docs/compatibility-matrix.md) | Verified apps, devices and limits |
| [SECURITY MODEL](docs/security.md) | Trust boundaries, secrets and logging rules |
| [HUALO MANAGER](docs/hualo-manager.md) | Install, update, migration and relay shortcuts |
| [UPDATE](docs/update.md) | Signed update check and install rules |
| [NOTIFICATION RECOVERY](docs/notification-recovery.md) | Diagnose stale tokens after a Core reinstall |
| [DESIGN PARITY](docs/design-parity-v0.9.0.md) | FigCraft v2 tokens, screens, icons and state coverage |
| [GOOGLE MAPS](docs/google-maps-analysis.md) | Why native Maps shows a blank canvas and what to use instead |

<a id="contributing"></a>
## Privacy

See [PRIVACY.md](PRIVACY.md) for data handling.

## Contributing

1. Fork the repository and create a branch (`feature/`, `fix/`, `docs/`, `chore/`).
2. Keep the JVM tests, `assembleDebug` and `lintDebug` green.
3. Add a `CHANGELOG.md` entry and update the docs the change invalidates.
4. Commit as `hualo | <type>: <description>` and open a pull request against `main`.

Read the [Contributing Guidelines](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Report problems through [GitHub Issues](https://github.com/shadow-x78/hualo/issues).

<a id="license"></a>
## License

Distributed under the [GPL-3.0 License](LICENSE).

---

<div align="center">

Built by <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[Changelog](CHANGELOG.md) ·
[Security](SECURITY.md)

<sub>&copy; 2026 Hualo</sub>

</div>
