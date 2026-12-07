<div align="center">

# Hualo Emulator Performance - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="performance-emulator.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Environment](#environment)
- [Commands](#commands)
- [Cold start](#cold-start)
- [Registration and delivery](#registration-and-delivery)
- [TLS relay](#tls-relay)
- [Memory](#memory)
- [Changes made from the measurements](#changes-made-from-the-measurements)
- [Observations](#observations)
- [Root boundary](#root-boundary)

---

## Environment

- AOSP Android 11 (API 30), `x86_64`, 4 vCPU, 4 GB RAM, KVM.
- Clean AOSP image: no preinstalled Google Play Services.
- Root available through `adb root`; Hualo still installed and exercised as a normal user app. Root was not required for the product path.
- Release/debug APKs are debug builds; timings include debug runtime overhead.
- FCM tests used the real Firebase project and a test app built with the external configuration.

## Commands

```
adb root
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
adb install -r relay-sender/build/outputs/apk/debug/relay-sender-debug.apk
```

The FCM test app was built with the external `google-services.json` only for the benchmark run, then the tree was restored to the ignored placeholder.

## Cold start

`am start -W` after `am force-stop`, three runs each:

| App | Runs (ms) | Median |
| --- | ---: | ---: |
| Hualo Core setup | 509, 479, 573 | 509 |
| Firebase test app | 603, 599, 521 | 599 |
| Hualo Bridge | 683, 726, 668 | 683 |
| Relay Sender | 519, 541, 481 | 519 |

Warm launches return to the existing activity and were not counted.

## Registration and delivery

- First token after `pm clear com.hualo.fcmtest`: 4.17 s, 4.34 s, 4.59 s; median 4.34 s. This includes app startup, FIS and `register3`.
- Token length: 142 characters.
- FCM HTTP v1 send: 338-430 ms.
- End-to-end send to `onMessageReceived`: 358-454 ms; median 406 ms.
- Three consecutive messages were delivered; no retry.

## TLS relay

- TLS 1.3 negotiated with `TLS_AES_256_GCM_SHA384`.
- Certificate pin matched between Bridge display and `openssl` output.
- The sender posted a notification over TLS and Bridge posted it on the relay channel.
- Loopback `openssl s_time` completed 1,935 handshakes in 1.14 s (about 0.59 ms per handshake); this measures local emulator CPU, not Wi-Fi latency.

## Memory

Android `dumpsys meminfo` total PSS:

| Process | PSS |
| --- | ---: |
| `com.google.android.gms` (Hualo Core) | 30.8 MB |
| Hualo Bridge | 37.2 MB |
| Relay Sender | 30.7 MB |
| Firebase test app | 40.4 MB |

## Changes made from the measurements

- `RelayTlsClient` now caches one `SSLSocketFactory` per normalized pin instead of rebuilding an `SSLContext` for every notification. This also preserves the TLS session cache for repeated sends.
- The relay no longer logs a stack trace for expected `SocketException` or `SSLException` when a scanner or client aborts a connection. Invalid application requests still log and return an error.
- The Firebase test app declares package visibility for `com.google.android.gms` and `com.android.vending`. Without it, API 30 rejects the Firebase check with `NameNotFoundException` even though Hualo Core is installed.
- No HTTP keep-alive was added: with four relay workers, idle keep-alive connections could occupy all workers. A persistent connection is only worth adding with a dedicated connection/queue design.

## Observations

- FCM delivery is network-bound and already sub-0.5 s on the emulator.
- First registration is dominated by app startup and the FIS/registration round trips; subsequent tokens are cached by the app.
- TLS is not the relay bottleneck. The self-signed certificate is generated once per install and reused.
- Debug APK size is dominated by Firebase test dependencies and Bouncy Castle TLS certificate generation. A release build should enable R8/resource shrinking; the current measurements are debug builds.

## Root boundary

The Huawei PPA-LX2 remains locked; no root, Magisk or system modification is assumed there. The root emulator is a test environment only. Hualo's normal user-space path does not need root, and the performance numbers above were collected with Hualo installed as a normal app.