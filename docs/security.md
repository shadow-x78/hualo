<div align="center">

# Security and privacy - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="security.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Assets](#assets)
- [Trust model](#trust-model)
- [Signing](#signing)
- [Permission ownership](#permission-ownership)
- [Local token storage](#local-token-storage)
- [Watchdog](#watchdog)
- [Backend rules](#backend-rules)
- [HMS rules](#hms-rules)
- [Device safety](#device-safety)
- [Reporting](#reporting)

---

> The clean-room core stores its check-in identity with AES-GCM in the Android Keystore and does not include microG code. See `docs/cleanroom-fcm.md`.

## Assets

- FCM registration tokens and Firebase project identities held by Hualo Core.
- Notification and data payloads delivered by applications' backends.
- Google account data if the user adds an account to Hualo Core.
- Local diagnostics, package names and token fingerprints.
- Backend credentials for future custom services, which must never ship in the APK.

## Trust model

Hualo Core and Hualo Store are built from this repository: the clean-room FCM/MCS implementation plus a lightweight store stub. No microG source is imported, linked or shipped.

Consequences:

- Hualo Core is not signed by Google.
- Apps that verify the Play Services signature or require Play Integrity remain unsupported. Hualo does not spoof signatures, forge attestations, or hide that limitation.
- Hualo Core is trusted to handle tokens and messages. Users who do not accept that trust boundary should not install the suite.
- Hualo Bridge cannot read Hualo Core's token store.

## Signing

For the verified build, Hualo Core, Hualo Store and Hualo Bridge are signed with the Android debug key. This is acceptable for a prepared test device and makes the matched-permission behavior reproducible, but it must not be used for a public release.

A production build must use a dedicated Hualo release key through:

- `HUALO_KEYSTORE`
- `HUALO_KEY_ALIAS`
- `HUALO_KEYSTORE_PASS`
- `HUALO_KEY_PASS`

All three APKs must be signed with the same production key, or Hualo Bridge loses the C2DM send permission.

## Permission ownership

Hualo Core owns the Google permission names:

- `com.google.android.c2dm.permission.SEND` (`privileged|signature`)
- `com.google.android.c2dm.permission.RECEIVE` (`normal`)

The matched-signing key is still used by the relay and the core update path. Local C2DM dispatch was removed on 2026-12-07.

## Local token storage

The removed local bridge used scoped token records in AES-256-GCM ciphertext with an Android Keystore key (`hualo.token.v1`). The relay uses the same Keystore-backed token discipline; raw tokens and payload values are never logged.

Hualo Core's own token storage follows the upstream implementation and is outside this store.

## Watchdog

Hualo Core schedules its own exact reconnect alarm and re-arms it on every fire; the alarm carries no payload or credentials.

The watchdog respects the core's Cloud Messaging setting: the normal reconnect action does not force-enable a disabled transport.

## Backend rules

For any future custom backend:

- Authenticate every endpoint and rotate credentials.
- Keep Google or Huawei credentials on the server, never in the APK.
- Do not log payload bodies by default.
- Enforce replay protection and per-user authorization.
- Separate production and test projects.

## HMS rules

HMS is opt-in per application. The core does not route FCM messages into HMS for arbitrary packages. Huawei credentials and server-side push calls stay on the backend. A package is listed as HMS-capable only when its own code registers for HMS.

## Device safety

- No root, Magisk module or system-partition change is required.
- Doze and background allowances are applied through ADB for the core and the bridge.
- Do not install two different builds that both claim `com.google.android.gms` unless their signatures match.

## Reporting

A useful diagnostic report contains:

- device model, Android release, API level and EMUI version;
- Hualo Core version and package name;
- whether Hualo Bridge holds the C2DM send permission;
- capability statuses;
- token fingerprints for the local store, never tokens;
- the exact dispatch outcome for a failing package.

The companion copies this report without message contents.