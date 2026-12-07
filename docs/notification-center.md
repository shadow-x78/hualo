<div align="center">

# Hualo notification center - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="notification-center.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Purpose](#purpose)
- [Flow](#flow)
- [Use](#use)
- [Relationship to other modes](#relationship-to-other-modes)
- [Why this is not a clone](#why-this-is-not-a-clone)

---

## Purpose

The original app runs on a GMS device and posts its notification there. Android on the Huawei phone cannot accept that notification under the original UID, and no user-space app can change system attribution. The notification center is the functional alternative: it displays the notification that the **original app posted**, with the original app label, icon, title, body, channel and timestamp, without creating or signing a copy of the app.

## Flow

```
Original app posts notification on GMS device
  -> Hualo Relay Sender captures the full notification
  -> TLS + HMAC + AES-GCM to Hualo Bridge
  -> Bridge stores the original metadata in its private history
  -> Bridge still shows its compact relay notification
  -> Hualo Notification Center displays the original notification surface
```

The center is a separate surface, not the Android system shade. The system shade cannot carry another package's UID without root or a system hook.

## Use

Open Hualo Bridge, scroll to the relay card and press **Open notification center**. Entries show:

- original app label and small icon;
- original title and body;
- original color and channel;
- received time;
- a tap action that opens the original app if it is installed locally, otherwise explains that the app runs on the GMS device.

History is private app data, keeps the most recent 30 entries, and has a clear action.

## Relationship to other modes

- **App runs locally:** it posts its own notification; do not relay it. The system shade shows the real app.
- **App runs on GMS and you need its full interface:** use `docs/gms-gateway.md`.
- **App runs on GMS and you need its notifications:** use the relay and the notification center.
- **App needs Play Integrity or the original signature:** no local user-space method can make it post on Huawei. Use the original app on a real GMS device or a patched original app if the app tolerates it.

## Why this is not a clone

Hualo does not install a package with the original name, does not sign a copy, and does not execute copied app code. The notification is captured after the original app posted it. The center is a viewer of that original notification, with the fields preserved.