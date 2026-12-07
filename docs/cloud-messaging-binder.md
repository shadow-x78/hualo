<div align="center">

# Cloud-messaging binder contract - Hualo

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="cloud-messaging-binder.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Binding](#binding)
- [Requests](#requests)
- [Security](#security)
- [Verification (2026-12-06)](#verification-2026-12-06)
- [Limits](#limits)

---

Firebase Messaging 26 depends on `com.google.android.gms:play-services-cloud-messaging:17.4.0`. That client does not use a custom AIDL interface. It binds the GMS package and sends `android.os.Message` objects through Messenger IPC. This document records the contract Hualo Core implements and the evidence that it works without root or system modification.

## Binding

- Intent action: `com.google.android.c2dm.intent.REGISTER`
- Package: `com.google.android.gms`
- Service: `com.hualo.cleanroom.core.LegacyRegisterService` (exported)
- Binder descriptor returned by the service: `android.os.IMessenger`
- Client also accepts `com.google.android.gms.iid.IMessengerCompat`

The client chooses this path when the installed GMS version code is at least `12000000`. Hualo Core reports `252432036`, so newer transactions (message handled, proxied notifications) are also requested.

## Requests

Each request is a `Message`:

- `what`: transaction code
- `arg1`: request id (must be echoed in the reply)
- `replyTo`: client Messenger
- `data`:
  - `pkg`: claimed caller package (untrusted)
  - `oneWay`: whether the transaction has no meaningful result
  - `data`: the request bundle

| what | Name | Mode | Request bundle | Reply |
| ---: | --- | --- | --- | --- |
| 1 | register / delete token | two-way | `sender`, `subtype`, `scope`, `gmp_app_id`, `gmsv`, `osv`, `app_ver`, `app_ver_name`, `firebase-app-name-hash`, `Goog-Firebase-Installations-Auth`, optional `delete=1` | `data -> data -> registration_id` or `unregistered` or `error` |
| 3 | message handled | one-way | `google.message_id`, `google.product_id` | `ack=true` |
| 4 | retain proxied notifications | one-way | `retain_proxied_notifications` | `ack=true` |
| 5 | get proxied notification data | two-way | none | `data -> data` (empty when nothing is retained) |

Unknown transactions receive `unsupported=true`; the client maps that to `Not supported by GmsCore`.

Notification delegation is not used by Hualo Core: inbound messages are delivered as C2DM broadcasts, and the app posts its own notification. `what=5` therefore has nothing to return and answers with an empty data bundle.

## Security

- The package that receives a token is resolved from `Binder.getCallingUid()`. `getPackagesForUid` must contain the claimed `pkg`; otherwise the UID's own package is used and the claim is ignored.
- A request with no resolvable caller package gets `PHONE_REGISTRATION_ERROR` and no token.
- Tokens are never logged. The probe and the core log only package names.
- The service requires nothing beyond the normal app sandbox. There is no root, no signature spoofing and no system-partition change.

## Verification (2026-12-06)

The log excerpts below were recorded before the package rename later that day; the applications then used `dev.hualo.*` and now use `com.hualo.*`.

Device: `hualo-root` emulator, Android 11 (API 30), core installed as `com.google.android.gms` `0.3.18-cleanroom`.

The temporary probe (removed after the audit) exercised the four transactions and a forged `pkg` claim:

- `what=1`: reply `token=false error=INVALID_SENDER` for a deliberately invalid sender id; log line `resolved messenger package com.hualo.securityprobe` while the claim was `com.hualo.fcmtest`.
- `what=3`: reply `ack=true` (`docs/evidence/cloud-messaging-binder-ack.png`).
- `what=4`: reply `ack=true`.
- `what=5`: reply with an empty data bundle (`error=null`, `unsupported=false`).

The temporary Firebase 26 client, data cleared first:

- token acquired through the binder: log `resolved messenger package com.hualo.fcmtest`, 142-character token;
- live HTTP v1 data message accepted by Google (`projects/hualo-98333/messages/0:1796578258899371%1bf6fc52f9fd7ecd`);
- MCS delivered it to the app: log `HualoCoreDelivery: Delivered 4F1D63E8 to com.hualo.fcmtest`;
- the app posted its own notification and shows the payload (`docs/evidence/cloud-messaging-binder-delivery.png`).

## Limits

- Firebase clients older than the version gate use the direct `startService` / `PendingIntent` path. That path remains implemented and unchanged.
- Retained proxied notification data is not produced; the empty reply is the honest "nothing retained" answer.
- Apps that verify Google's signing certificate still fail before reaching this binder. That is a cryptographic boundary, not a transport gap. The no-root routes remain a per-app patch, notification relay, or the GMS Gateway on real GMS hardware.