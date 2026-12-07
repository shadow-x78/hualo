<div align="center">

# Architecture - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="architecture.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Objective](#objective)
- [Final data flow](#final-data-flow)
- [Component responsibilities](#component-responsibilities)
- [Permission ownership and signing](#permission-ownership-and-signing)
- [Watchdog and Huawei power management](#watchdog-and-huawei-power-management)
- [Local C2DM fallback](#local-c2dm-fallback)
- [Deployment modes](#deployment-modes)
- [Failure surfaces](#failure-surfaces)

---

> Current implementation: the clean-room core in `cleanroom-core` and `cleanroom-fcm` supersedes the source-fork architecture described below. See `docs/cleanroom-fcm.md` for the working design and device results.

## Objective

Deliver working FCM notification compatibility on Huawei devices without Google Mobile Services, using a GMS core that Hualo builds and signs itself. The suite must stay honest about apps that enforce Google signatures or Play Integrity.

## Final data flow

```
FCM backend
  -> Google MCS endpoint
  -> Hualo Core (com.google.android.gms)
  -> C2DM receive broadcast to the registered app
  -> app messaging service
  -> notification
```

Hualo Core is the clean-room implementation in this repository. Keeping the package name `com.google.android.gms` is required because Firebase clients bind to it.

Hualo Store (`com.android.vending`, module `store-stub`) is a lightweight availability stub signed with the same key. It satisfies applications that only check for a Play Store package.

Hualo Bridge (`com.hualo.core`) is the native companion:

```
Hualo Bridge
  -> detects Hualo Core and its version
  -> opens Hualo settings and Cloud Messaging
  -> opens battery and app details
  -> schedules a reconnect watchdog
  -> exports redacted diagnostics
  -> optionally dispatches local C2DM test messages
```

HMS remains a separate, per-app path:

```
application-owned HMS adapter
  -> HMS Push Kit
  -> application callback or notification
```

## Component responsibilities

| Component | Responsibility |
| --- | --- |
| Hualo Core | GMS package identity, device registration, MCS connection, token registration and push delivery. |
| Hualo Store | Play Store package identity for availability checks. |
| Hualo Bridge | Status, settings shortcuts, watchdog, local C2DM bridge, diagnostics. |
| `gmscore-fcm` | Detects the core and exposes the FCM registration capability. |

## Permission ownership and signing

Hualo Core defines:

- `com.google.android.c2dm.permission.SEND` with `protectionLevel="privileged|signature"`
- `com.google.android.c2dm.permission.RECEIVE` with `protectionLevel="normal"`

Hualo Core, Hualo Store and Hualo Bridge are signed with the same Hualo key. This has an important consequence:

- Hualo Bridge can hold the C2DM send permission without root.

The core must own the permission names. Hualo must never define them in a second package.

## Watchdog and Huawei power management

EMUI can kill the core's persistent process with `SIGKILL`, after which Android may delay the service restart. The suite mitigates this with:

- Doze allowlisting for Hualo Core, Hualo Store and Hualo Bridge (`tools/tune-device.sh` and the module's `service.sh`).
- `RUN_IN_BACKGROUND` app-op allowance.
- A 15-minute exact alarm in Hualo Core that re-arms itself and restarts the MCS connection when needed.
- A boot receiver that schedules the watchdog and triggers a reconnect after boot.

A user-level app cannot completely prevent an OEM killer, so the UI also links to battery settings and the docs require auto-start to be enabled manually.

## Local C2DM fallback

The local C2DM dispatcher and its allowlist were removed with the legacy bridge path. Local apps receive push directly from Hualo Core; the relay is only for a second GMS device.

## Deployment modes

### Verified user installation

- Hualo Core and Hualo Store installed as user apps.
- Hualo Bridge installed as a user app.
- Doze and background allowances applied through ADB.
- No root required.
- Seven apps registered in the final run.

### Optional privileged integration

A platform-signed or privileged build could additionally spoof signatures for apps that enforce Google's certificate. That is outside the current product and must be explicit in the compatibility matrix.

## Failure surfaces

- Core not installed: the FCM registration capability is `NOT_INSTALLED`.
- Cloud Messaging disabled: the companion links to the relevant screen and does not claim success.
- Core process killed: the watchdog and Doze settings reconnect it.
- App verifies the Google signature: unsupported; logs show `GooglePlayServicesUtil: ... signature is invalid`.
- App has a cached token from another core: it may stay unregistered until its Firebase state is refreshed.
- App has no FCM integration: no push path exists.
- HMS-only app: requires its own HMS integration.