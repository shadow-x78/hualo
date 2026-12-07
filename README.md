# Hualo

Hualo is a GMS/FCM compatibility project for Huawei devices without Google Mobile Services. The current product is a clean-room FCM/MCS core: no microG code is imported, linked or shipped.

## UI

Hualo Bridge, Notification Center, Relay Sender and Hualo Core settings use Material 3 Expressive (Jetpack Compose BOM 2025.12.00, Material3 1.5.0, expressive motion and shapes). The build uses Kotlin 2.4.21, AGP 9.3.1, Gradle 9.5.0 and compileSdk 37; Material3 1.5 needs compileSdk 37, and AGP 9 runs here with the legacy DSL and external Kotlin flags until the DSL migration is scheduled. Per-app launcher icons come from `Projects/Designs/Logos/Apps/Hualo/exports/apps/{bridge,core,relay,store}` (48-192 px launcher icons and 108-432 px adaptive foregrounds); the base white notification mark is `exports/hualo-notification.svg`, and each app's `ic_notification.xml` adds its role glyph. The bridge mark is shared, with a role glyph: amber dot (Bridge), frost diamond (Core), blue arrow (Relay), muted block (Store). Screenshots: `docs/evidence/m3-bridge-dark.png`, `docs/evidence/m3-relay-sender.png`, `docs/evidence/m3-core-setup.png`, `docs/evidence/m3-notification-center.png`.

## Status

The clean-room core runs as a normal user app. No root, unlocked bootloader or system-partition change is required.

Working on a Huawei PPA-LX2 (Android 10, EMUI 10.1.1) on 2026-12-05:

- `cleanroom-core` runs as `com.google.android.gms` with the original Hualo protocol code.
- A real Firebase client built for verification (removed after the audit) acquired a 142-character FCM token from Hualo Core.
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

For apps that must run with real Google Play Services, Hualo Bridge includes a lightweight notification relay. The app runs on a GMS phone or emulator, and a small sender forwards its notifications to the Huawei phone over the local network. This needs no root, no system change and no heavy container; the Huawei side only listens and displays notifications. The relay uses TLS 1.2/1.3 with a pinned self-signed certificate, an inner HMAC-SHA256 and AES-GCM envelope, Keystore-protected tokens and TLS keys, and a default all-app forwarding mode with optional per-package exclusions (or a selected-app allowlist). Relayed notifications keep the original title, body, icon, color and channel in the Hualo Notification Center; Android still attributes the posting package to Hualo Bridge unless the app runs locally. For apps that need their full interface, the GMS Gateway runs them on a real GMS device and mirrors screen and input to the Huawei browser. See `docs/notification-relay.md` and `docs/gms-gateway.md`.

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
| `core-contracts` | Pure Kotlin payload, token, delivery and retry logic. |
| `hualo-ui` | Material 3 Expressive Compose theme and shared components for the Hualo apps. |
| `gmscore-fcm` | Detects the installed core and reports the FCM capability. |
| `transport-fcm` | Local C2DM dispatcher, encrypted token store and diagnostics. |
| `transport-hms` | HMS boundary; per-app only. |
| `control-app` | Native Hualo Bridge companion. |

## Build

Requirements: JDK 17, Android SDK platform 37, Gradle wrapper 9.5.0.

```
./gradlew :cleanroom-fcm:test :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:assembleDebug :store-stub:assembleDebug
./gradlew :control-app:assembleDebug
```

## Install

1. Install `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` first.
2. Install `store-stub/build/outputs/apk/debug/store-stub-debug.apk` if an app requires the Play Store package.
3. Open the Hualo Core launcher once so Android does not keep the package stopped.
4. Run `tools/tune-device.sh` to add the core and bridge to the Doze allowlist.
5. Install an app on the supported Firebase path.
6. Install `control-app-debug.apk` for Hualo Bridge (optional).
7. Launch the app and request a token. Hualo Core receives the request, registers the token and starts MCS.

`google-services.json` and a Firebase service account are required only for the live test harness, not for the core runtime. They live outside the repository and are supplied through `HUALO_GOOGLE_SERVICES` and `HUALO_SERVICE_ACCOUNT`; the tracked test app uses an ignored, non-secret placeholder config for compilation.

## Verified artifacts

| Artifact | SHA-256 |
| --- | --- |
| `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk` | `e85f6f9a66addc926ca6a18174bb521dc83d07063ebd382cdedc25ebf14bc8d9` |
| `store-stub/build/outputs/apk/debug/store-stub-debug.apk` | `014ec2caba881489c2c580c4fe7b159f6dacc74cc019a1bfe4e2bc3fcc4dded7` |
| `control-app/build/outputs/apk/debug/control-app-debug.apk` | `2253e0862fc1b07127206062e6b86d56edb1b1b88e4a07d732a30b609d572196` |
| `relay-sender/build/outputs/apk/debug/relay-sender-debug.apk` | `6a4823d73ba894903bdf3c9f019aea3f2740c38f3f84fe155f3c5afc7d62bc2b` |

## Removed legacy suite

The earlier microG source-fork build and its Magisk packaging were removed on 2026-12-06; the clean-room engine is the only product. The removal is recorded in `cleanup-log.md`.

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
- `docs/signature-apps.md`: per-app signature behaviour and the no-root route for each class.
- `tools/audit-dependencies.py`: resolves the Gradle runtime classpaths and checks the Maven coordinates against OSV.

## Licensing

The clean-room code in `cleanroom-fcm` and `cleanroom-core` is Hualo's original implementation. Protocol compatibility constants are based on Chromium's BSD-licensed MCS definition and the Android check-in schema; no microG source is included in the clean-room module. The relay TLS identity uses Bouncy Castle (MIT); its license file is packaged in the APK. The clean-room protocol notice is kept at `NOTICE-cleanroom.txt`.
