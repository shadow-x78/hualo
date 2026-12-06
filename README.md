# Hualo

Hualo is a GMS/FCM compatibility project for Huawei devices without Google Mobile Services. The current product is a clean-room FCM/MCS core: no microG code is imported, linked or shipped.

## Status

The clean-room core runs as a normal user app. No root, unlocked bootloader or system-partition change is required. The Magisk module is optional.

Working on a Huawei PPA-LX2 (Android 10, EMUI 10.1.1) on 2026-12-05:

- `cleanroom-core` runs as `com.google.android.gms` with the original Hualo protocol code.
- A real Firebase client (`fcm-test-app`, Firebase Messaging 26) acquired a 142-character FCM token from Hualo Core.
- Hualo Core connected to Google MCS, received a real FCM HTTP v1 data message, and delivered it to the app.
- The app displayed the message and posted the notification.
- No microG source or APK is part of the clean-room module.

Evidence:

- `docs/evidence/cleanroom-fcm-delivered.png`
- `docs/evidence/cleanroom-fcm-notification.png`

Protocol tests: 20 offline tests and 5 gated live tests covering check-in, FIS, registration, MCS login and HTTP v1 send/receive.

## Per-app signature patch

For an app that enforces Google's signing certificate, the lightweight no-root route is to patch that app's own check. This was verified on a controlled test app: the unpatched build rejected the core, and the patched build accepted it, received a token and displayed a real FCM message. See `docs/signature-patch.md` and `docs/evidence/signature-patch.png`.

This is per-app, not universal. Re-signing a third-party app changes its certificate and may break its account or server-side signature checks. It does not bypass Play Integrity or SafetyNet.

## Notification relay for signature-checking apps

For apps that must run with real Google Play Services, Hualo Bridge includes a lightweight notification relay. The app runs on a GMS phone or emulator, and a small sender forwards its notifications to the Huawei phone over the local network. This needs no root, no system change and no heavy container; the Huawei side only listens and displays notifications. See `docs/notification-relay.md`.

## API level decision

`cleanroom-core` and `store-stub` target API 29 for the PPA-LX2 and its EMUI compatibility semantics. The `ExpiredTargetSdkVersion` lint rule is disabled in those two modules. They are not distributed through the Play Store; raising `targetSdk` would change foreground-service, notification and package behavior and is a separate compatibility project.

## Remaining work

- Firebase Messaging 26 first tries the newer bound `com.google.android.gms.cloudmessaging.service.START` interface (`ICloudMessagingService`), then falls back to the legacy `com.google.android.c2dm.intent.REGISTER` service. The fallback path works end to end in the tested app; the native `ICloudMessagingService` binder is not implemented for clients that require it without fallback.
- Battery/Doze hardening and a broader app/device matrix.
- Apps that verify Google's Play Services signature or require Play Integrity cannot be supported by any user-space app. They need root/system spoofing or per-app patching; this is a cryptographic boundary, not a missing core feature. Cisco Jabber is the empirical example: with the Store stub installed it moves from "Play Store missing" to "signature is invalid".

## Architecture

```
FCM backend
  -> Google MCS
  -> cleanroom-core (com.google.android.gms)
  -> C2DM receive broadcast
  -> Firebase Messaging service
  -> notification
```

The core performs check-in, forwards the app's Firebase Installation auth token to `register3`, returns the registration token, maintains MCS, and delivers data messages to the requesting package.

Hualo Bridge is a native companion for diagnostics, battery settings and the optional local C2DM bridge. The local bridge is available when Core, Bridge and Store share a signing key.

## Modules

| Module | Purpose |
| --- | --- |
| `cleanroom-fcm` | From-scratch protobuf, check-in, FIS, register3 and MCS library. No microG code. |
| `cleanroom-core` | Android `com.google.android.gms` core with token service, MCS and delivery. |
| `store-stub` | Lightweight `com.android.vending` package so apps that only check for a Play Store stop refusing. |
| `relay-sender` | Notification forwarder for a real GMS device/emulator; pairs with the Hualo Bridge relay. |
| `fcm-test-app` | Real Firebase client used to verify the core on device. |
| `core-contracts` | Pure Kotlin payload, token, delivery and retry logic. |
| `gmscore-fcm` | Detects the installed core and reports the FCM capability. |
| `transport-fcm` | Local C2DM dispatcher, encrypted token store and diagnostics. |
| `transport-hms` | HMS boundary; per-app only. |
| `control-app` | Native Hualo Bridge companion. |
| `test-app` | Controlled receiver for the local bridge. |
| `system-module` | Magisk packaging for the clean-room core and Hualo Bridge. |
| `third_party/gmscore` | Historical source-fork material; not part of the clean-room module. |

## Build

Requirements: JDK 17, Android SDK platform 34, build-tools 34.0.0.

```
./gradlew :cleanroom-fcm:test
./gradlew :cleanroom-core:assembleDebug :store-stub:assembleDebug :fcm-test-app:assembleDebug
./gradlew :control-app:assembleDebug
tools/package-magisk-module.sh
```

The Magisk module contains only Hualo Core and Hualo Bridge. It is written to `build/hualo_gms_bridge-v0.1.0-poc.zip`.

## Install without Magisk

1. Install `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` first.
2. Install `store-stub/build/outputs/apk/debug/store-stub-debug.apk` if an app requires the Play Store package.
3. Open the Hualo Core launcher once so Android does not keep the package stopped.
4. Run `tools/tune-device.sh` to add the core and bridge to the Doze allowlist.
5. Install `fcm-test-app` or an app on the supported Firebase path.
6. Install `control-app-debug.apk` for Hualo Bridge (optional).
7. Launch the app and request a token. Hualo Core receives the request, registers the token and starts MCS.

`google-services.json` and a Firebase service account are required only for the live test harness, not for the core runtime. They live outside the repository and are supplied through `HUALO_GOOGLE_SERVICES` and `HUALO_SERVICE_ACCOUNT`; the tracked test app uses an ignored, non-secret placeholder config for compilation.

## Verified artifacts

| Artifact | SHA-256 |
| --- | --- |
| `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` | `1e1ca3f8bfadd2e5e0cd3874e54a1e1ef24398d3bff8dfde237f482f11f34cfc` |
| `fcm-test-app/build/outputs/apk/debug/fcm-test-app-debug.apk` | `e1609b521f4b8f79b3abf6caa480664fb7a90b242bdbab4bd5fb77abf97341e0` |
| `store-stub/build/outputs/apk/debug/store-stub-debug.apk` | `5afd90ac3a0b8ed2e3fd85843fb367b12b150cf952e6699dfedde2562eb9e401` |
| `control-app/build/outputs/apk/debug/control-app-debug.apk` | `d501a14d2940edc8daa27722339c029a8cd06bc0f1da95dc5b9747290a248d68` |
| `relay-sender/build/outputs/apk/debug/relay-sender-debug.apk` | `e714ecadf3c8c0f1c28d53ac83cbe2dfbb42c7a8e0f28298534c06cd0e7d67dc` |
| `build/hualo_gms_bridge-v0.1.0-poc.zip` | `d43d5155ae6d419a03cae9784740e9492a1f3153b22f1d98464998fe68c5fe95` |

## Legacy source-fork suite

The earlier Hualo Core/Store built from microG source remains in the repository for history and reference. It is not included in the clean-room module. Its results are in the older verification notes and do not represent the clean-room engine.

## Documentation

- `docs/cleanroom-fcm.md`: protocol, Android core, live results and remaining milestones.
- `docs/signature-patch.md`: per-app no-root patch method, proof and caveats.
- `docs/notification-relay.md`: GMS-device notification relay, setup and limits.
- `docs/architecture.md`: compatibility-layer architecture.
- `docs/security.md`: trust, token and permission boundaries.
- `docs/compatibility-matrix.md`
- `docs/device-ppalx2.md`
- `docs/verification-2026-12-05.md`

## Licensing

The clean-room code in `cleanroom-fcm` and `cleanroom-core` is Hualo's original implementation. Protocol compatibility constants are based on Chromium's BSD-licensed MCS definition and the Android check-in schema; no microG source is included in the clean-room module. The historical `third_party/gmscore` material remains under its upstream Apache-2.0 license and is not shipped in the clean-room APK.
