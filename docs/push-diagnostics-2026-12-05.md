<div align="center">

# Push diagnostics: 2026-12-05 - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="push-diagnostics-2026-12-05.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Why this run](#why-this-run)
- [Method](#method)
- [Findings](#findings)
- [Interpretation](#interpretation)
- [Consequence for the product](#consequence-for-the-product)
- [Recommendation](#recommendation)

---

> Historical note: this run used the prebuilt microG APK. The product later replaced it with Hualo Core built from the same source, which registered 7 apps in the final run. The signature and trust findings below still apply.

## Why this run

The microG-based installation was registering apps, but the user reported that most apps still did not show notifications. The goal was to distinguish an FCM transport failure from app-side trust checks before deciding whether a custom core could help.

## Method

1. Enumerated installed third-party packages with a `com.google.android.c2dm.intent.RECEIVE` receiver using `tools/find-push-apps.sh`.
2. Force-stopped and launched a representative set of FCM apps.
3. Captured `logcat` during the launches.
4. Opened microG Cloud Messaging and the full registered-app list.

## Findings

### Apps with a C2DM receiver

22 installed packages expose the receiver, including Teams, TikTok, Telegram, GitHub, Cisco Jabber, Adobe Reader, Brave, TeraBox, OneDrive, Outlook and TikTok.

### Registered with microG

After the launch batch, microG listed **8 registered apps**:

- Brave
- Cisco Jabber
- GitHub
- Huawei Health
- microG Services
- OneDrive
- Outlook
- TeraBox

The MCS connection remained active (`Connected since 1 hour ago`). Registration requests for Brave, TeraBox and OneDrive completed with `completeRegisterRequest error: null`, and tokens were returned. Token values are deliberately not recorded here.

This proves the FCM registration and transport path works for a significant subset of apps. It is not merely a local simulation.

### App-side failures

The logs show why other apps refuse or degrade push:

- `GooglePlayServicesUtil: <app> requires Google Play services, but their signature is invalid.`
- `GoogleApiManager: ... SERVICE_INVALID`
- `DynamiteModule: Invalid GmsCore APK, remote loading disabled.`
- `cr_PlayServicesChecker: Disabling Background Sync because Play Services is not up to date.`

Before installing microG Companion (Vending), the message was:

- `GooglePlayServicesUtil: <app> requires the Google Play Store, but it is missing.`

Installing Vending changed that specific message to the signature-invalid message, but did not change the underlying trust problem.

## Interpretation

1. The MCS/FCM transport is not the primary blocker for the apps that fail.
2. Apps compare the GMS or Play Store signature/availability against Google's. An unsigned replacement, whether microG or a custom Hualo core, cannot satisfy that check.
3. Signature spoofing requires a privileged or system-level mechanism, or per-app hooking such as LSPatch. A normal APK cannot do it.
4. Some apps still register and can receive pushes despite logging the warning. Others disable push or refuse the core.
5. A from-scratch MCS implementation would take months and would still fail the same signature checks without system-level spoofing.

## Consequence for the product

A universal "complete" GMS/FCM replacement for every app on this specific device is not achievable at the user-app level. The realistic paths are:

- **Privileged custom core**: root or an unlocked bootloader, platform-level signature spoofing, and a custom system core. This is the only universal route, and the PPA-LX2 bootloader is locked.
- **Custom per-app notification gateway**: use each app's own API (for example Microsoft Graph for Outlook/Teams) to receive events and post notifications. This bypasses GMS entirely and can be guaranteed for supported apps, but it is per-app and requires account authorization.
- **Per-app hooking**: patch selected apps with LSPatch and a compatibility module to bypass their GMS signature checks. This is per-app, invasive and must be evaluated against each app's integrity checks.

## Recommendation

Do not claim that a single unsigned APK can fix every app. Choose the path based on the apps that matter and whether the device can be unlocked or rooted.

Keep the measured registration data and use it to validate any future core: registration alone is not enough evidence; a real backend event must be observed.