<div align="center">

# Compatibility matrix - Hualo

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="compatibility-matrix.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Clean-room core (current)](#clean-room-core-current)
- [Legacy source-fork status (historical)](#legacy-source-fork-status-historical)
- [Target device](#target-device)
- [Registered apps in the final run](#registered-apps-in-the-final-run)
- [Known incompatibilities](#known-incompatibilities)
- [Acceptance criteria](#acceptance-criteria)

---

## Clean-room core (current)

| Capability | Status | Evidence |
| --- | --- | --- |
| GMS package identity | Supported | `cleanroom-core` installed as `com.google.android.gms` (`0.3.18-cleanroom`). |
| Token request receiver | Supported | `com.google.iid.TOKEN_REQUEST` implemented. |
| Legacy GMS registration service | Supported | `com.google.android.c2dm.intent.REGISTER` / `UNREGISTER`, Messenger contract. |
| Firebase client token acquisition | Supported on the Firebase 26 binder path | A real Firebase client received a 142-character token; the verification harness was removed after the audit. |
| FCM data message delivery | Supported on Firebase 24 and 26 fallback paths | Real HTTP v1 messages received over MCS and delivered to the app. |
| Notification display | Supported | The test app posted the delivered message, including a controlled FCM notification. |
| Force-stopped target app | Supported | `FLAG_INCLUDE_STOPPED_PACKAGES` wakes the Firebase receiver; verified on the PPA-LX2. |
| Doze / forced idle | Supported with core whitelisted | Controlled high-priority FCM delivered in 6.36 s at `mState=IDLE`; target force-stopped. |
| Check-in and MCS | Supported | Live Google check-in and MCS login. |
| Firebase 26 cloud-messaging binder | Supported | Messenger IPC contract on `com.google.android.c2dm.intent.REGISTER` (what 1/3/4/5) implemented; real Firebase 26 token + HTTP v1 delivery verified 2026-12-06 (`docs/cloud-messaging-binder.md`). |
| Play Store package presence | Supported by Hualo Store Stub | Lightweight `com.android.vending` package; Cisco moved past the Play Store check. |
| Signature-enforcing apps (core) | Unsupported | Cisco failed with `signature is invalid`; the core does not spoof Google. |
| Signature-enforcing apps (per-app patch) | Verified on a controlled app | The app check was patched; token and message delivery succeeded. Third-party re-signing caveats apply. |
| Signature-enforcing apps (notification relay) | Implemented | Apps run on a GMS device/emulator; a lightweight sender forwards notifications to Hualo Bridge. No root on Huawei. |
| HMS relay | Per-app only | No transparent relay. |

## Legacy source-fork status (historical)

| Capability | Status | Evidence / notes |
| --- | --- | --- |
| GMS core identity | Supported by Hualo Core | `com.google.android.gms` `0.3.18.252432-hualo` (`252432036`), source-built and signed. |
| Play Store identity | Supported by Hualo Store | `com.android.vending` `40.2.26.84022636-hualo`, same signing key. |
| FCM network registration | Supported | 7 apps registered and no unregistered apps in the final run. |
| FCM transport connection | Supported | Cloud Messaging connected; MCS and foreground services verified in `dumpsys`. |
| Clean-token registration | Supported | Apps launched without a prior token (Remote Desktop, Moodle, Call of Duty, Sahm, EnhanceFox) registered successfully. |
| EMUI process-kill recovery | Supported with tuning | Doze allowlist plus background app-op restored the connection; watchdog reconnects every 15 minutes. |
| Local C2DM broadcast bridge | Supported | Verified end to end; Hualo Bridge holds C2DM send because of the matched signing key. |
| Encrypted local token storage | Supported | AES-256-GCM with Android Keystore. |
| Diagnostics | Supported | Redacted JSON; includes the core capability. |
| HMS Push Kit delivery | Per-app only | The target app must integrate HMS; no transparent FCM relay. |
| Apps that verify the Google signature | Unsupported | Logs show `GooglePlayServicesUtil: ... signature is invalid`; no unsigned core can satisfy this. |
| Play Integrity / SafetyNet | Unsupported | Not forged or bypassed. |
| Google Maps (native) | Unsupported | Maps 26.49 opens with a blank canvas. The Maps process asks for the missing `com.google.settings` GServices provider and expects the Google-signed Maps SDK. See [google-maps-analysis.md](google-maps-analysis.md). |
| Google Sign-In, Billing | Not verified / out of scope | Hualo does not claim these APIs. |

## Target device

| Property | Value |
| --- | --- |
| Model | PPA-LX2 |
| Product | PPAH-L22 |
| Android release | 10 |
| API level | 29 |
| EMUI | EmotionUI_10.1.1 |
| Root at testing time | No `su` binary |
| Magisk at testing time | Not installed |
| Verified path | User-installed Hualo Core + Hualo Store + Hualo Bridge |

## Registered apps in the final run

| App | Package | Registered |
| --- | --- | --- |
| Brave | `com.brave.browser` | Yes |
| Call of Duty | `com.activision.callofduty.shooter` | Yes |
| EnhanceFox | `com.changpeng.enhancefox` | Yes |
| Hualo Core | `com.google.android.gms` | Yes (self) |
| Moodle | `com.moodle.moodlemobile` | Yes |
| Sahm | `com.vcfc.alsahm` | Yes |
| Windows App | `com.microsoft.rdc.androidx` | Yes |

The core reported `Unregistered apps: None` and a connected Cloud Messaging session.

## Known incompatibilities

| Package / class | Observation | Result |
| --- | --- | --- |
| Apps enforcing GMS signature | `signature is invalid`, `SERVICE_INVALID`, `Invalid GmsCore APK` | Unsupported without privilege or per-app patching. |
| Google Maps (native) | `Failed to find provider info for com.google.settings`; blank map canvas | Unsupported; use the browser or a native GMS device. See [google-maps-analysis.md](google-maps-analysis.md). |
| Apps with cached tokens from a previous core | Did not request a new token immediately | May require Firebase state refresh or app reinstall. |
| Outlook, Cisco, GitHub, OneDrive, TeraBox | Registered with the earlier microG build; not all re-registered after the core switch | Cached-token migration, not a transport failure. |
| Telegram | Did not appear in the registration list | Uses its own push or did not request FCM in this run. |

## Acceptance criteria

### Achieved

1. Hualo Core builds from the clean-room source and reports its Hualo version.
2. Hualo Core and Hualo Store share the Hualo signing key.
3. Cloud Messaging connects and survives with Doze/background tuning.
4. Seven apps registered, including fresh apps with no prior token.
6. Diagnostics report capabilities without claiming signature-enforcing apps work.

### Completed after the second audit

1. Real third-party notification observed: Revenge received live Discord FCM messages and posted `MESSAGE_CREATE` notifications (2026-12-06).
2. Reboot persistence verified on the PPA-LX2 (2026-12-07): after a reboot the core started its foreground MCS service without being opened; a controlled HTTP v1 message was delivered and the app posted its notification.
3. Second device verified on the Android 11 `hualo-root` emulator: the renamed core installed, launched and ran the foreground MCS service with the renamed components.
4. Signature-enforcing apps classified in `docs/signature-apps.md`.

### Pending

1. Repeat the install on a second physical device.
2. Re-test the historical app list on the clean-room build.