# Architecture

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

Hualo Core is compiled from the pinned Apache-2.0 microG GmsCore source with a branding and version patch. It is not the prebuilt microG APK. Keeping the package name `com.google.android.gms` is required because Firebase clients bind to it.

Hualo Store (`com.android.vending`) is built from the same source and signed with the same key. It satisfies applications that check for a Play Store package.

Hualo Bridge (`dev.hualo.core`) is the native companion:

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
| `transport-fcm` | Local C2DM dispatch, allowlist, encrypted token store and policy tests. |
| `transport-hms` | Explicit per-app HMS boundary. |
| `system-module` | Installs all three APKs through Magisk. |

## Permission ownership and signing

Hualo Core defines:

- `com.google.android.c2dm.permission.SEND` with `protectionLevel="privileged|signature"`
- `com.google.android.c2dm.permission.RECEIVE` with `protectionLevel="normal"`

Hualo Core, Hualo Store and Hualo Bridge are signed with the same Hualo key. This has an important consequence:

- Hualo Bridge can hold the C2DM send permission without root.
- The local C2DM bridge works for any allowlisted application that exposes a compatible receiver.
- If the companion and the core were signed with different keys, the companion would be denied and the local bridge UI would hide.

The core must own the permission names. Hualo must never define them in a second package.

## Watchdog and Huawei power management

EMUI can kill the core's persistent process with `SIGKILL`, after which Android may delay the service restart. The suite mitigates this with:

- Doze allowlisting for Hualo Core, Hualo Store and Hualo Bridge (`tools/tune-device.sh` and the module's `service.sh`).
- `RUN_IN_BACKGROUND` app-op allowance.
- A 15-minute inexact alarm in Hualo Bridge that sends an explicit `org.microg.gms.gcm.RECONNECT` broadcast to the core, with `FLAG_INCLUDE_STOPPED_PACKAGES`.
- A boot receiver that schedules the watchdog and triggers a reconnect after boot.

A user-level app cannot completely prevent an OEM killer, so the UI also links to battery settings and the docs require auto-start to be enabled manually.

## Local C2DM fallback

`transport-fcm` remains available for controlled tests and matched-signing deployments:

```
FcmMessage
  -> FcmPayloadCodec.validate
  -> allowlist
  -> DeliveryPlanner (TTL, duplicate, collapse)
  -> FcmBroadcastDispatcher
  -> com.google.android.c2dm.intent.RECEIVE
  -> authorized receiver
```

It requires the caller to hold `com.google.android.c2dm.permission.SEND`, which the matched Hualo signing provides. The test receiver validates the exact payload and notification path.

## Deployment modes

### Verified user installation

- Hualo Core and Hualo Store installed as user apps.
- Hualo Bridge installed as a user app.
- Doze and background allowances applied through ADB.
- No root required.
- Seven apps registered in the final run.

### Magisk module

- All three APKs are placed under `system/app` by Magisk's overlay.
- `service.sh` applies Doze/appop settings and sends a reconnect broadcast.
- The stock framework and SELinux policy are untouched.
- Removing the module removes the system copies.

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
- Local bridge without the C2DM permission: `PERMISSION_DENIED`; the UI hides the path.
