# Clean-room FCM/MCS core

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

`fcm-test-app` is a real Firebase client (`dev.hualo.fcmtest`, Firebase Messaging 26.0.2) configured with a real Firebase project. The 24 path was also tested; 26 falls back to the legacy registration service when the new binder is unavailable. On the PPA-LX2:

1. The app requested a token through the legacy GMS registration service.
2. Hualo Core performed check-in, used the app-provided Firebase Installation token, called `register3`, and returned a real 142-character FCM token.
3. Hualo Core connected to MCS and showed `Cloud messaging connected`.
4. A data message was sent with the FCM HTTP v1 API and a service account.
5. Hualo Core received it over MCS and delivered it to the app.
6. The app displayed the message and posted the notification.

Evidence:

- `docs/evidence/cleanroom-fcm-delivered.png`
- `docs/evidence/cleanroom-fcm-notification.png`

Limitation: Firebase Messaging 26 first attempts the newer bound `com.google.android.gms.cloudmessaging.service.START` interface (`ICloudMessagingService`). The clean-room core does not implement that binder, but Firebase 26 falls back to the legacy registration service in the tested app, and token + message delivery succeeded. Apps that require the new binder without fallback need that interface added next.

A lightweight `store-stub` module provides the `com.android.vending` package for apps that only check whether a Play Store exists. It is a normal app with no root requirement. Cisco Jabber moved past the "Play Store missing" check with it, then failed on Google's signature itself, confirming the cryptographic boundary.

The Android side runs as a normal user app: no root and no system modification. The package must be launched once (or installed as a system app) so it is not in Android's stopped state. The optional Magisk module only changes how it is installed.

Apps that verify the Google Play Services signing certificate cannot be satisfied locally by a user-space app. The no-root paths are a per-app patch or running the app on a real GMS device through `docs/gms-gateway.md`.

Live tests are opt-in and make real network requests. They are skipped in the normal test run. Real credentials live outside the repository and are supplied through `HUALO_GOOGLE_SERVICES` and `HUALO_SERVICE_ACCOUNT`; the `fcm-test-app/google-services.json` file in the tree is an ignored, non-secret placeholder. Host check-in and MCS login tests pass. Google currently rejects the host JVM `register3` call with HTTP 401; the on-device core registration path is the authoritative check and has been verified. `LiveSendOnlyTest` can be run with `HUALO_TARGET_TOKEN`.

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

- the newer Firebase 26 cloud-messaging binder service (`ICloudMessagingService`);
- battery/Doze hardening and a device matrix beyond the test app;
- signature-enforcement handling (apps that verify Google's certificate remain unsupported without root or system spoofing).

Live test inputs:

- `google-services.json` and a Firebase service-account JSON, kept locally and ignored by Git;
- enable a live test with its `HUALO_LIVE_*` environment variable.

The protocol library itself does not read or store those credentials at runtime.

## Milestone 3: GMS Binder surface

Firebase clients do not speak MCS directly. They bind to `com.google.android.gms` and request a token through Google's Binder interfaces. This milestone requires implementing:

- the GMS service broker binding action and Binder transaction layout;
- `GetServiceRequest`/`IGmsCallbacks` parcel handling;
- the GCM service registration and unregistration calls;
- the version/availability responses that Firebase checks;
- the Firebase Installations token path when the client requires it.

This is the largest reverse-engineering part. It will be implemented against the Firebase SDK's public client classes and verified with a clean test app before any third-party app is attempted.

## Milestone 4: delivery and integration

- Register the package as `com.google.android.gms`.
- Define the C2DM permissions owned by the core.
- Convert `DataMessageStanza` into the C2DM extras contract in `core-contracts/FcmPayloadCodec`.
- Deliver to allowlisted packages and integrate with `transport-fcm` policy.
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
