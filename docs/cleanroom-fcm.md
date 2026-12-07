<div align="center">

# Clean-room FCM/MCS core - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="cleanroom-fcm.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Goal](#goal)
- [Milestone 1: protocol and transport foundations](#milestone-1-protocol-and-transport-foundations)
- [Live verification (2026-12-05)](#live-verification-2026-12-05)
- [On-device Android result (2026-12-05)](#on-device-android-result-2026-12-05)
- [Protocol provenance](#protocol-provenance)
- [Milestone 2: live check-in, registration and MCS](#milestone-2-live-check-in-registration-and-mcs)
- [Milestone 3: cloud-messaging binder (complete)](#milestone-3-cloud-messaging-binder-complete)
- [Message acknowledgement](#message-acknowledgement)
- [Milestone 4: delivery and integration](#milestone-4-delivery-and-integration)
- [Milestone 5: device matrix](#milestone-5-device-matrix)
- [Hard constraints](#hard-constraints)

---

## Goal

Build a GMS/FCM-compatible core without importing, linking or copying microG code. The core must eventually provide the package identity and Binder services that Firebase clients expect, maintain an MCS connection, and deliver messages through the C2DM broadcast contract.

This is a multi-stage project. The current repository contains milestone 1.

## Milestone 1: protocol and transport foundations

Implemented in `cleanroom-fcm` (pure Kotlin, no Android dependency):

- `ProtoWriter` and `ProtoReader`: dependency-free protobuf varint, fixed64, string, bytes and nested-message codec.
- MCS stream framing: the stream starts with version byte `41`; every frame is a one-byte tag, a varint length and a protobuf payload.
- MCS message codecs:
  - `LoginRequest` (fields 1-18 as used by GCM)
  - `LoginResponse` (including error and settings)
  - `HeartbeatPing` / `HeartbeatAck`
  - `DataMessageStanza` (app data, collapse key, TTL, persistent id)
  - `SelectiveAck` and the IQ extension
- Check-in:
  - request encoder with build, locale, timezone, logging id, security token, protocol version and fragment fields;
  - response parser for Android ID, security token, digest and settings;
  - `CheckinHttpClient` with gzip handling.
- Firebase Installations (FIS):
  - installation creation against `firebaseinstallations.googleapis.com`;
  - gzip JSON request, `X-Android-Package`, `X-Android-Cert` and `x-goog-api-key` headers;
  - auth-token extraction for `register3`.
- Registration:
  - `register3` form builder with app, cert, app version, sender, device, target SDK, delete flag and extra `X-` parameters;
  - `Authorization: AidLogin <androidId>:<securityToken>` and `Android-GCM/1.5` headers;
  - Android package/cert headers;
  - `RegisterHttpClient` and response parser.
- `McsClient`:
  - version/login handshake;
  - heartbeat ping/ack;
  - data-message dispatch;
  - pluggable `McsTransport`, including an `SSLSocket` transport for `mtalk.google.com:5228`;
  - no Android APIs, so it is unit-testable on the JVM.

Tests: 21 offline tests pass, including a local HTTP contract server that validates check-in and registration requests end to end without Google or microG. Five additional live tests are gated by environment variables.

## Live verification (2026-12-05)

The clean-room client was tested against Google's real endpoints from the PPA-LX2 build identity:

- `HUALO_LIVE_CHECKIN=1`: the check-in request was accepted and returned a non-zero Android ID and security token. Token values were not recorded.
- `HUALO_LIVE_MCS=1`: the client performed a fresh check-in, opened a TLS connection to `mtalk.google.com:5228` with hostname verification, sent an MCS `LoginRequest`, received a `LoginResponse` without an error, and sent a heartbeat.
- `HUALO_LIVE_REGISTER=1`: using a real `google-services.json`, the client created a Firebase Installation, received a FIS auth token, sent the full `register3` request (scope, sender, app ID, GMS/OS versions, FIS auth, installation ID, client version, package/cert headers) and received a real FCM registration token.
- `HUALO_LIVE_MESSAGE=1`: the client checked in, created an installation, registered a token, logged in to MCS, sent a data message through the FCM HTTP v1 API with a Firebase service account, and received the message over its own MCS connection. The received stanza carried the expected package and `hualo_cleanroom=1` data key.

The token and service-account credentials were not written to disk or logs. This is a complete live protocol path: check-in -> FIS -> `register3` -> MCS login -> HTTP v1 send -> MCS receive.

## On-device Android result (2026-12-05)

`cleanroom-core` is the Android package `com.google.android.gms`, built from the clean-room library with no microG code. It provides:

- a `com.google.iid.TOKEN_REQUEST` receiver;
- the legacy `com.google.android.c2dm.intent.REGISTER`/`UNREGISTER` bound service with a Messenger handler;
- check-in with encrypted identity storage;
- MCS login, heartbeat and reconnect;
- C2DM delivery to the requesting app;
- a setup launcher, boot receiver and foreground service.

The verification harness was a real Firebase client (Firebase Messaging 26.0.2) configured with a real Firebase project; it was removed after the audit. The 24 path was also tested; 26 falls back to the legacy registration service when the new binder is unavailable. On the PPA-LX2:

1. The app requested a token through the legacy GMS registration service.
2. Hualo Core performed check-in, used the app-provided Firebase Installation token, called `register3`, and returned a real 142-character FCM token.
3. Hualo Core connected to MCS and showed `Cloud messaging connected`.
4. A data message was sent with the FCM HTTP v1 API and a service account.
5. Hualo Core received it over MCS and delivered it to the app.
6. The app displayed the message and posted the notification.

Evidence:

- `docs/evidence/cleanroom-fcm-delivered.png`
- `docs/evidence/cleanroom-fcm-notification.png`

Limitation: Firebase Messaging 26 uses the bound `com.google.android.c2dm.intent.REGISTER` service and the Messenger IPC transaction set (what 1/3/4/5) after a GMS version gate. The clean-room core implements that contract; a cleared Firebase 26 client registered a real 142-character token through it and received a live HTTP v1 message on 2026-12-06. `docs/cloud-messaging-binder.md` records the wire contract and the probe evidence.

A lightweight `store-stub` module provides the `com.android.vending` package for apps that only check whether a Play Store exists. It is a normal app with no root requirement. Cisco Jabber moved past the "Play Store missing" check with it, then failed on Google's signature itself, confirming the cryptographic boundary.

The Android side runs as a normal user app: no root and no system modification. The package must be launched once (or installed as a system app) so it is not in Android's stopped state. The optional Magisk module only changes how it is installed.

Apps that verify the Google Play Services signing certificate cannot be satisfied locally by a user-space app. The no-root paths are a per-app patch or running the app on a real GMS device through `docs/gms-gateway.md`.

Live tests are opt-in and make real network requests. They are skipped in the normal test run. Real credentials live outside the repository and are supplied through `HUALO_GOOGLE_SERVICES` and `HUALO_SERVICE_ACCOUNT`; the removed test app used an ignored, non-secret placeholder. Host check-in and MCS login tests pass. Google currently rejects the host JVM `register3` call with HTTP 401; the on-device core registration path is the authoritative check and has been verified. `LiveSendOnlyTest` can be run with `HUALO_TARGET_TOKEN`.

## Protocol provenance

- MCS framing and field numbers follow Chromium's BSD-licensed `mcs.proto` (the MCS protocol used by Chrome for mobile connection).
- Check-in fields follow the Android check-in schema.
- Registration field names and headers follow the publicly observed GCM `register3` form contract.

No microG source file is copied, linked or declared as a dependency. The library is original code written against the protocol contract.

## Milestone 2: live check-in, registration and MCS

Completed:

- live check-in to obtain `androidId` and `securityToken`;
- TLS login to `mtalk.google.com:5228`;
- MCS login response and heartbeat;
- live Firebase Installations auth token;
- live `register3` FCM registration token;
- live end-to-end message delivery: FCM HTTP v1 send -> MCS receive.

Completed for a user-facing core:

- the `com.google.android.gms` Android package and service declarations;
- the legacy GMS registration service and token-request receiver;
- C2DM delivery into app receivers;
- on-device token acquisition, message delivery and notification.

Remaining:

- battery/Doze hardening on a broader device matrix (the reconnect chain now uses an exact one-shot alarm and re-arms itself);
- signature-enforcement handling (apps that verify Google's certificate remain unsupported without root or system spoofing).

Live test inputs:

- `google-services.json` and a Firebase service-account JSON, kept locally and ignored by Git;
- enable a live test with its `HUALO_LIVE_*` environment variable.

The protocol library itself does not read or store those credentials at runtime.

## Milestone 3: cloud-messaging binder (complete)

Firebase clients do not speak MCS directly. Play Services Cloud Messaging 17.4 binds the service `com.google.android.gms` with action `com.google.android.c2dm.intent.REGISTER` and sends `android.os.Message` objects over Messenger IPC. The interface descriptor is `android.os.IMessenger` (the older `com.google.android.gms.iid.IMessengerCompat` is also accepted by the client). The core implements:

- `what=1` token register/delete, two-way, reply `data."data"` carrying `registration_id`, `unregistered` or `error`;
- `what=3` message handled and `what=4` retain proxied notifications, one-way, reply `ack=true`;
- `what=5` get proxied notification data, two-way, empty `data` bundle when nothing is retained;
- `unsupported=true` for any unknown transaction;
- caller package resolution from the UID, never from the bundle claim (`pkg`).

Files: `cleanroom-core/.../LegacyRegisterService.kt` and `TokenRegistrar.kt`. Wire contract, security notes and verification evidence: `docs/cloud-messaging-binder.md`.

## Message acknowledgement

The MCS server keeps a persistent queue per device. Hualo now acknowledges every data stanza and never sees it again after a reconnect:

- `SelectiveAck` (IQ extension 12) with the stanza's persistent id (or message id) after the app dispatch;
- `StreamAck` (IQ extension 13) with the last received stream id;
- the last 128 persistent ids are stored in core preferences and sent as `received_persistent_id` on the next login.

Verified on the PPA-LX2 on 2026-12-06: a reconnect after the fix stored 24 ids and delivered 0 of the previously queued 24 on the following login, where older builds redelivered the whole queue every reconnect. Tests: `McsClientTest`, `McsCodecTest`.

## Milestone 4: delivery and integration

- Register the package as `com.google.android.gms`.
- Define the C2DM permissions owned by the core.
- Convert `DataMessageStanza` into the C2DM extras contract in `core-contracts/FcmPayloadCodec`.
- Add diagnostics and capability reporting.

## Milestone 5: device matrix

- Clean test app on the PPA-LX2.
- Apps that do not verify Google signatures.
- Apps that verify signatures: record as unsupported unless a privileged/rooted integration is explicitly approved.
- Battery, Doze and reboot behavior.

## Hard constraints

- Google does not publish the FCM/MCS protocol. The implementation relies on reverse-engineered compatibility facts.
- Apps that verify the Google Play Services signature or require Play Integrity will reject any core not signed by Google. Root or a system-level signature-spoofing integration is required for those apps; otherwise they must be recorded as unsupported.
- A live registration test requires a Firebase project. No sender ID means no token and no live message.
- Do not log tokens, account data or payload bodies.
- Do not include IMEI, MAC addresses or other unnecessary identifiers in check-in requests.