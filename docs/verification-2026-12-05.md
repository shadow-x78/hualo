<div align="center">

# Device verification: 2026-12-05 - Hualo

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="verification-2026-12-05.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Environment](#environment)
- [Run 1: local C2DM pipeline](#run-1-local-c2dm-pipeline)
- [Run 2: prebuilt microG baseline](#run-2-prebuilt-microg-baseline)
- [Run 3: Hualo Core built from source](#run-3-hualo-core-built-from-source)
- [Run 4: clean-room core on device](#run-4-clean-room-core-on-device)
- [Not verified](#not-verified)
- [Privacy note](#privacy-note)
- [Configuration changed during testing](#configuration-changed-during-testing)

---

## Environment

- Device: Huawei PPA-LX2, product PPAH-L22
- Android 10 (API 29), EMUI 10.1.1
- Root: no `su` binary
- Magisk: not installed
- ADB: authorized; the user unlocked the device for installations

## Run 1: local C2DM pipeline

- 34 unit tests passed in `core-contracts`.
- The local dispatcher delivered the exact payload to `com.hualo.test`.
- The system posted the expected notification.
- Delivery still worked after `am force-stop com.hualo.test`.

This run validated the payload contract, TTL/duplicate/collapse logic and the receiver path.

## Run 2: prebuilt microG baseline

- Installed the official microG Huawei APK and verified its checksum.
- Cloud Messaging connected and eventually listed 8 registered apps.
- Logs showed that many other apps reject the core with `signature is invalid`, `SERVICE_INVALID` or `Invalid GmsCore APK`.
- This run was superseded because the product must not depend on the prebuilt microG app.

Diagnostics: `docs/push-diagnostics-2026-12-05.md`.

## Run 3: Hualo Core built from source

### Build

- Source: microG GmsCore tag `v0.3.18.252432`.
- Source archive SHA-256: `239c32f2ac7ff66f10aece0cc55efe96c53e795460619dd190e01488faf873f6`.
- Variants: `vtmHuaweiRelease` for the core, `huaweiRelease` for the store.
- Branding: Hualo Core, Hualo Store, Hualo Settings; all locale labels replaced.
- Version: core `0.3.18.252432-hualo` (`252432036`); store `40.2.26.84022636-hualo` (`84022636`).
- Release APKs are not debuggable and were signed with the Hualo debug key for this test.

### Registration

A debug core build first proved the source build could connect and register Brave. The final release build then registered:

- Brave
- Call of Duty
- EnhanceFox
- Hualo Core
- Moodle
- Sahm
- Windows App

The core showed `Unregistered apps: None`. Apps that had never obtained a token from another core (Remote Desktop, Moodle, Call of Duty, Sahm, EnhanceFox) registered successfully with `completeRegisterRequest error: null`.

The final Cloud Messaging screen showed `Connected since 16 minutes ago`.

Screenshot: `docs/evidence/hualo-core-registered-apps.png`.

### EMUI process kill and recovery

- EMUI killed the core's persistent process with `SIGKILL` during a batch of app launches.
- Android scheduled a service restart after more than 18 minutes, and Cloud Messaging showed `Disconnected`.
- Adding Hualo Core and Hualo Store to the Doze allowlist and setting `RUN_IN_BACKGROUND` restored the connection.
- The final core stayed connected while registering apps.
- Hualo Bridge now schedules a reconnect alarm every 15 minutes and on boot, with `FLAG_INCLUDE_STOPPED_PACKAGES`.
- A force-stop test leaves the app in Android's stopped state, where an explicit broadcast is not guaranteed to start it; the watchdog is designed for normal OEM kills, and the boot receiver covers reboot.

### Local bridge

- Hualo Bridge, Hualo Core and Hualo Store share the same signing key.
- Hualo Bridge therefore holds `com.google.android.c2dm.permission.SEND`.
- With `com.hualo.test` allowlisted and the local transport enabled, the receiver stored:

```
Hualo test
This message was routed through the Hualo compatibility layer.
ID: fce6dc84-9511-4f26-a469-3ba70111b32b · from: hualo-control · HIGH
```

- The payload included TTL 120, `source=hualo-control`, the notification title/body and the `hualo_test_default` channel.
- This proves the matched-signing local bridge works without root.

### Hualo Store

- Built and installed as `com.android.vending` with the same key.
- Labels are Hualo Store in every locale.
- It satisfies the Play Store package check; signature checks against Google remain unsupported.

### Final artifacts

| Artifact | SHA-256 |
| --- | --- |
| `build/hualo-core/hualo-core.apk` | `302ee559442628ceda70c855d0510cd9b07f432f52171f26b1d029c831ddacbd` |
| `build/hualo-store/hualo-store.apk` | `3425068f11f7ae28be9b14c876c4ea0d1a5fa41e83e15ce3488c80bcc06777f4` |
| `control-app/build/outputs/apk/debug/control-app-debug.apk` | `f9e7d932ab29e31068c72411d5e07ef9cf8ce7d6933b9e50f19483efa8e8cbbf` |
| `build/hualo_gms_bridge-v0.1.0-poc.zip` | `115a82ada47eab381793e24a04676b2a210d90ce215bd9ea9d820dc3d84b6483` |

The module contains Hualo Core, Hualo Store, Hualo Bridge, the Apache license and the upstream notice. It was not flashed because Magisk is absent.

## Run 4: clean-room core on device

This run replaces the source-fork suite with `cleanroom-core`, built from the original `cleanroom-fcm` protocol implementation.

### Core

- Package `com.google.android.gms`, version `0.3.18-cleanroom`, versionCode 252432036.
- Token request receiver `com.google.iid.TOKEN_REQUEST`.
- Legacy GMS registration service `com.google.android.c2dm.intent.REGISTER`/`UNREGISTER`.
- Foreground MCS service, boot receiver and setup launcher.
- Check-in identity stored with AES-GCM under the Android Keystore, with `androidId` and `securityToken` serialized as strings to avoid JSON double precision loss.
- Network work runs off the main thread.

### Real Firebase client

`fcm-test-app` is a real Firebase client (`com.hualo.fcmtest`) configured from a real Firebase project. Both Firebase Messaging 24 and 26 were tested; 26 falls back to the legacy registration service when the new binder is unavailable.

1. The app requested a token through the legacy GMS service.
2. Hualo Core performed check-in and used the app-provided Firebase Installations auth token in `register3`.
3. The app received a 142-character FCM token.
4. Hualo Core showed `Cloud messaging connected`.
5. A data message was sent through FCM HTTP v1 with a service account.
6. Hualo Core received it over MCS and delivered it to `com.hualo.fcmtest`:

```
Hualo Core message
Delivered by the clean-room core
6F68D9A9
hualo_delivery=1, body=Delivered by the clean-room core, title=Hualo Core message
```

7. The app displayed the message and posted the notification. The same path was verified with Firebase 26 (message `7029E534`).

Evidence:

- `docs/evidence/cleanroom-fcm-delivered.png`
- `docs/evidence/cleanroom-fcm-notification.png`

### Clean-room artifacts

| Artifact | SHA-256 |
| --- | --- |
| `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` | `1e1ca3f8bfadd2e5e0cd3874e54a1e1ef24398d3bff8dfde237f482f11f34cfc` |
| `fcm-test-app/build/outputs/apk/debug/fcm-test-app-debug.apk` | `e1609b521f4b8f79b3abf6caa480664fb7a90b242bdbab4bd5fb77abf97341e0` |
| `build/hualo_gms_bridge-v0.1.0-poc.zip` | `d43d5155ae6d419a03cae9784740e9492a1f3153b22f1d98464998fe68c5fe95` |

### Per-app signature patch proof

A controlled test app was made to reject the core unless the installed GMS signer matched an expected value.

- Unpatched: `GMS signature rejected`, no token.
- Patched APK: the boolean check was forced to `true`; the app acquired a 142-character token and received message `5406F9FE`.
- The patched APK was re-signed with the same debug certificate, so it could update in place.

Evidence: `docs/evidence/signature-patch.png` and `docs/signature-patch.md`.

### Notification relay

- Hualo Bridge started the relay foreground service with a token.
- Historical pre-TLS result: a token-authenticated POST to `http://127.0.0.1:8787/notify` returned `{"status":"ok"}` and Android recorded the notification on the `hualo_relay` channel. The current relay is TLS-only on port 8788.
- The relay sender captured notifications and completed POSTs to the bridge; a loop through the bridge's own relay notification was found and excluded.
- A full second-device run remains for a GMS phone/emulator.

The clean-room Magisk module contains only Hualo Core and Hualo Bridge. It was not flashed because Magisk is absent.

## Not verified

- Firebase Messaging 26's new `ICloudMessagingService` binder path.
- A broader app matrix and signature-enforcing apps.
- Full reboot persistence on this device.
- Magisk module boot and rollback.
- A transparent FCM-to-HMS relay, which is not technically possible without per-app integration.

## Privacy note

Diagnostic logs were used only to identify registration failures. Token values, account details and message contents were not copied into the repository. Temporary log files live outside the project and are not part of the delivered artifacts.

## Configuration changed during testing

- `system screen_off_timeout` was temporarily raised and restored.
- `svc power stayon` was temporarily enabled and restored.
- Hualo Core, Hualo Store and Hualo Bridge were added to the Doze allowlist and `RUN_IN_BACKGROUND` was allowed; this is required for push reliability and is applied by `tools/tune-device.sh`.
- Older prebuilt microG and microG Companion packages were uninstalled and replaced by Hualo Core and Hualo Store.