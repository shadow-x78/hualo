# Hualo

Hualo is a GMS/FCM compatibility project for Huawei devices without Google Mobile Services. The current product is a clean-room FCM/MCS core: no microG code is imported, linked or shipped.

## Status

The clean-room core runs as a normal user app. No root, unlocked bootloader or system-partition change is required. The Magisk module is optional.

Working on a Huawei PPA-LX2 (Android 10, EMUI 10.1.1) on 2026-12-05:

- `cleanroom-core` runs as `com.google.android.gms` with the original Hualo protocol code.
- A real Firebase client (`fcm-test-app`, Firebase Messaging 26) acquired a 142-character FCM token from Hualo Core.
- Hualo Core connected to Google MCS, received a real FCM HTTP v1 data message, and delivered it to the app.
- The app displayed the message and posted the notification.
- Revenge (`app.revenge` 355.10) received live Discord FCM messages through the core and posted its `MESSAGE_CREATE` notification (2026-12-06, `docs/device-revenge.md`).
- MCS stanzas are acknowledged (`SelectiveAck` + `StreamAck`) and persistent ids are replayed on login; a reconnect no longer duplicates the queued messages.
- No microG source or APK is part of the clean-room module.

Evidence:

- `docs/evidence/cleanroom-fcm-delivered.png`
- `docs/evidence/cleanroom-fcm-notification.png`

Protocol tests: 21 offline tests and 5 gated live tests covering check-in, FIS, registration, MCS login and HTTP v1 send/receive.

## Per-app signature patch

For an app that enforces Google's signing certificate, the lightweight no-root route is to patch that app's own check. This was verified on a controlled test app: the unpatched build rejected the core, and the patched build accepted it, received a token and displayed a real FCM message. See `docs/signature-patch.md` and `docs/evidence/signature-patch.png`.

This is per-app, not universal. Re-signing a third-party app changes its certificate and may break its account or server-side signature checks. It does not bypass Play Integrity or SafetyNet.

## Notification relay for signature-checking apps

For apps that must run with real Google Play Services, Hualo Bridge includes a lightweight notification relay. The app runs on a GMS phone or emulator, and a small sender forwards its notifications to the Huawei phone over the local network. This needs no root, no system change and no heavy container; the Huawei side only listens and displays notifications. The relay uses TLS 1.2/1.3 with a pinned self-signed certificate, an inner HMAC-SHA256 and AES-GCM envelope, Keystore-protected tokens and TLS keys, and a per-package sender allowlist. Relayed notifications keep the original title, body, icon, color and channel in the Hualo Notification Center; Android still attributes the posting package to Hualo Bridge unless the app runs locally. For apps that need their full interface, the GMS Gateway runs them on a real GMS device and mirrors screen and input to the Huawei browser. See `docs/notification-relay.md` and `docs/gms-gateway.md`.

## API level decision

`cleanroom-core` and `store-stub` target API 29 for the PPA-LX2 and its EMUI compatibility semantics. The `ExpiredTargetSdkVersion` lint rule is disabled in those two modules. They are not distributed through the Play Store; raising `targetSdk` would change foreground-service, notification and package behavior and is a separate compatibility project.

## Remaining work

- Firebase Messaging 26's cloud-messaging binder is now implemented and verified: clients bind `com.google.android.c2dm.intent.REGISTER` and speak the `android.os.IMessenger` transaction set (what 1/3/4/5). A cleared Firebase 26 client registered through this path and received a live HTTP v1 message on 2026-12-06. See `docs/cloud-messaging-binder.md`.
- Battery/Doze hardening has an exact-alarm reconnect chain. On the PPA-LX2, forced Doze (`mState=IDLE`) with the target force-stopped delivered a controlled FCM notification in 6.36 s; force-stopped clients are woken through `FLAG_INCLUDE_STOPPED_PACKAGES` (`docs/evidence/controlled-push-doze.txt`). A broader device matrix is still open.
- Apps that verify Google's Play Services signature or require Play Integrity cannot be made to pass locally by any user-space app; that is a cryptographic boundary. The no-root paths are a per-app patch, or running the app on a real GMS device through the browser-based GMS Gateway in `docs/gms-gateway.md`. Cisco Jabber is the empirical local example: with the Store stub installed it moves from "Play Store missing" to "signature is invalid".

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
| `relay-protocol` | HMAC-SHA256 and AES-GCM envelope shared by the relay sender and receiver. |
| `relay-tls` | Self-signed TLS identity and pinned client/server contexts for the relay. |
| `secure-prefs` | Android Keystore-backed encrypted preference storage. |
| `security-probe-app` | Test-only forged-package probe for the legacy and Messenger registration paths. |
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
./gradlew :cleanroom-fcm:test :relay-protocol:test :relay-tls:test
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
| `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` | `232a7f0e0687bbff6bb71cb54a16f2f643f65d91b99629947a9aa50113eb0a0d` |
| `fcm-test-app/build/outputs/apk/debug/fcm-test-app-debug.apk` | `9c5f14fc124f57243f32ce00895f6bab1f001b1321650b11f8bf6f23ccf6d438` |
| `store-stub/build/outputs/apk/debug/store-stub-debug.apk` | `f3e6bb2f88c939b1a9fe627f67ba5cfb6e9142ccef23975c44fb9ce97a99db90` |
| `control-app/build/outputs/apk/debug/control-app-debug.apk` | `4c8226485347cc60ebf8440bb74457bd4b0849935616fde6270ccf2aa4622879` |
| `relay-sender/build/outputs/apk/debug/relay-sender-debug.apk` | `047441a091a56cb7c9da2814cbe4bfc4bd43dfdedbcfd73d5d53e5713d00eed8` |
| `security-probe-app/build/outputs/apk/debug/security-probe-app-debug.apk` | `3e0b7953faf37847d55871194705a4a4005edaa18c4658f3c885cb7e3fe0de7b` |
| `build/hualo_gms_bridge-v0.1.0-poc.zip` | `789bd901f163ba842784712f91ca377f852f55edd606a17f16ac72a2b33697b2` |

## Legacy source-fork suite

The earlier Hualo Core/Store built from microG source remains in the repository for history and reference. It is not included in the clean-room module. Its results are in the older verification notes and do not represent the clean-room engine.

## Documentation

- `docs/cleanroom-fcm.md`: protocol, Android core, live results and remaining milestones.
- `docs/signature-patch.md`: per-app no-root patch method, proof and caveats.
- `docs/notification-relay.md`: GMS-device notification relay, TLS pinning, setup and limits.
- `docs/gms-gateway.md`: browser-based screen and input gateway for apps that require real GMS.
- `docs/performance-emulator.md`: rootable-emulator startup, registration, FCM and TLS measurements.
- `docs/push-paths.md`: how games and other apps receive notifications, and which transport they use.
- `docs/notification-center.md`: the remote notification surface that preserves original app metadata without a clone.
- `docs/architecture.md`: compatibility-layer architecture.
- `docs/security.md`: trust, token and permission boundaries.
- `docs/compatibility-matrix.md`
- `docs/device-ppalx2.md`
- `docs/verification-2026-12-05.md`
- `docs/device-revenge.md`
- `tools/send-fcm-test-push.py`: controlled HTTP v1 test message for a token from the Hualo project.

## Licensing

The clean-room code in `cleanroom-fcm` and `cleanroom-core` is Hualo's original implementation. Protocol compatibility constants are based on Chromium's BSD-licensed MCS definition and the Android check-in schema; no microG source is included in the clean-room module. The relay TLS identity uses Bouncy Castle (MIT); its license file is packaged in the APK. The historical `third_party/gmscore` material remains under its upstream Apache-2.0 license and is not shipped in the clean-room APK.
