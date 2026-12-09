<div align="center">

# Notification Recovery - Hualo

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)

</div>

---

## Language

<a href="notification-recovery.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Symptom

The app is installed, Firebase starts, but no notification arrives and Hualo Core has no registration request for the app.

## Check

```bash
adb shell dumpsys activity services com.google.android.gms
adb shell dumpsys notification --noredact
adb shell logcat -d -s HualoCoreMcs HualoCoreLegacy HualoCoreDelivery
adb shell dumpsys package <package>
```

Expected healthy state:

- `McsService` is foreground and the notification says `Cloud messaging connected`.
- The app's Firebase process starts, then a `resolved messenger package <package>` line appears when it requests a token.
- A later `Delivered <id> to <package>` line means Hualo Core received and forwarded the message.

## Fresh identity after a Core reinstall

Removing Hualo Core deletes its server-issued check-in identity. A fresh install gets a new identity; any FCM token cached inside another app belongs to the old identity and is no longer addressed to this device.

There is no rootless way for Hualo Core to rewrite another app's private token store. The affected app must request one new token:

- Use the app's own logout/login once, or clear its data and sign in.
- Or update the app when its developer rotates the Firebase Installation token.
- Or run the app on a real GMS device and use Hualo Relay.

Hualo Manager can install updates and guide the identity backup, but it cannot force a foreign app to refresh its token.

## Evidence

On 2026-12-08 the signed Core was running and connected, Revenge 356.11 initialized Firebase (`FirebaseApp: Device unlocked`) but produced no `resolved messenger package` request; no delivery line followed. That is the stale-token case, not an MCS transport failure.

After clearing Revenge's data and signing in again on 2026-12-08 at 22:43, Hualo Core logged:

`HualoCoreLegacy: resolved messenger package app.revenge`

That confirms the app requested a fresh token and the registration repaired itself. A later Discord event should therefore be delivered; the missing step was the app-side token refresh, not the Core transport.
