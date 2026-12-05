# cleanroom-fcm

A from-scratch FCM/MCS protocol library. It does not import or link microG code.

Milestone 1 contains:

- a dependency-free protobuf wire encoder and decoder;
- the MCS stream framing used by the mobile connection server;
- MCS message codecs for login, heartbeat, data messages and selective acks;
- a check-in request encoder and response parser;
- a GCM `register3` form request builder and response parser;
- an `McsClient` state machine with a pluggable transport;
- unit tests for the wire format and client state machine;
- opt-in live tests that verify Google check-in, MCS TLS login and FCM token registration.

On 2026-12-05 the live tests passed: a real Android ID/security token was obtained, an MCS `LoginResponse` was received from `mtalk.google.com:5228`, and a real FCM token was acquired through Firebase Installations and `register3`. A message was then sent through FCM HTTP v1 and received over the same MCS implementation.

The Android `cleanroom-core` package (`com.google.android.gms`) also served real Firebase 24 and 26 clients on the PPA-LX2: the app received a 142-character token, an FCM data message and a notification. Token values and service-account credentials are not recorded.

Protocol provenance:

- MCS framing and message fields follow Chromium's BSD-licensed `mcs.proto`.
- Check-in fields follow the Android check-in schema.
- Registration field names follow the publicly observed GCM `register3` form contract.

Real credentials for the live tests live outside the repository and are supplied through `HUALO_GOOGLE_SERVICES` and `HUALO_SERVICE_ACCOUNT`.

No microG source file is copied, linked or included as a dependency.

## Remaining

- The native Firebase 26 `ICloudMessagingService` binder; the tested Firebase 26 client uses the legacy fallback.
- A broader app/device matrix and battery hardening.
- Apps that enforce Google's Play Services signature; those require a per-app patch or system-level integration.

See `docs/cleanroom-fcm.md` for the protocol notes, device evidence and milestones.
