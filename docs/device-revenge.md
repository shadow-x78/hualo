<div align="center">

# Revenge (Discord) on the PPA-LX2 - Hualo

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="device-revenge.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Target](#target)
- [Result](#result)
- [Duplicate delivery fix](#duplicate-delivery-fix)
- [Limits and what was closed](#limits-and-what-was-closed)

---

Date: 2026-12-06. Device: Huawei PPA-LX2, Android 10 (API 29), EMUI 10.1.1. No root, no system-partition change, no signature spoofing.

## Target

The package names in the log excerpts use the pre-rename `dev.hualo.*` identities; they map to the current `com.hualo.*` names.

- Package: `app.revenge`, version `355.10 - Stable`, targetSdk 36.
- Manifest declares `com.google.firebase.messaging.FirebaseMessagingService` and `com.google.firebase.iid.FirebaseInstanceIdReceiver` with `com.google.android.c2dm.intent.RECEIVE`.
- Its GMS dependency is `com.google.android.gms`, which is Hualo Core on this device. `com.revanced.android.gms` is installed separately (for ReVanced YouTube) and is not what Revenge targets.

## Result

- Firebase initializes in the app: `FirebaseApp: Device unlocked: initializing all Firebase APIs for app [DEFAULT]`.
- Hualo Core received and delivered live Discord FCM stanzas to `app.revenge`; the delivery log shows repeated `HualoCoreDelivery: Delivered <id> to app.revenge` on every MCS reconnect.
- Discord's own notification client processed them: `NotificationClient received Notification.`
- Active system notification records exist for the app: `pkg=app.revenge ... tag=MESSAGE_CREATE... importance=4`, channels `messages` (server messages) and `directMessages`.
- Direct background proof: with Revenge in the background, Hualo Core delivered a new stanza at 21:26:47, and a notification record that was not present before appeared for the app (`MESSAGE_CREATE...`, channel `directMessages`, importance 4). No app code was run by the test between those points.
- Both packages were added to the Doze whitelist through ADB (`cmd deviceidle whitelist +com.google.android.gms`, `+app.revenge`); Revenge Manager had already whitelisted `app.revenge.manager`.

## Duplicate delivery fix

The first runs exposed a core bug: without MCS acknowledgement, Google redelivered the whole queued set on every reconnect (17-25 stanzas, repeatedly). After adding `SelectiveAck` (extension 12), `StreamAck` (extension 13) and persisted `received_persistent_id` values on login, a reconnect stored 24 ids and the next login delivered 0 of them. This removes the repeated Discord payloads and notification churn.

## Limits and what was closed

- A controlled push to Revenge's token is not possible with Hualo's service account: the token belongs to Discord's Firebase project, and Google rejects sends from another project's sender (`SENDER_ID_MISMATCH`). Live Discord messages are the authoritative test, and they pass.
- Force-stop is not a blocker: the core broadcasts with `FLAG_INCLUDE_STOPPED_PACKAGES`, and a force-stopped Firebase client is woken by `FirebaseInstanceIdReceiver`. Verified with `com.hualo.fcmtest` on this device (`docs/evidence/controlled-push-doze.txt`).
- Doze is not a blocker when the core is whitelisted: with `mState=IDLE`, screen off and the target force-stopped, a controlled FCM message was delivered and the app posted its notification in 6.36 s.
- The controlled pipeline test used the now-removed test sender and temporary client; live Discord pushes remain the authoritative check. Tokens were never logged.
- No signature-enforcement failure was observed for this build. Apps that do verify Google's certificate still fail before the transport, as documented in the compatibility matrix.