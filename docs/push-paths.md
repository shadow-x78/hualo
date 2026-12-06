# Push paths for games and other apps

## Short answer

Hualo Core does not invent notifications. It replaces the Google Play Services transport that normally carries them. Whether an app receives a notification depends on the transport it uses and on any extra checks it makes.

There are five practical paths:

1. **Legacy FCM through Hualo Core**: the app has a `com.google.android.c2dm.intent.RECEIVE` receiver and/or a `FirebaseMessagingService`. Hualo Core registers the token and receives MCS messages, then delivers the normal C2DM broadcast. The app posts its own notification. This works for many games, chat apps, Outlook, Moodle and similar apps.
2. **New Firebase 26 binder**: the app uses `com.google.android.gms.cloudmessaging.service.START` / `ICloudMessagingService` without a legacy fallback. Hualo Core does not implement that binder yet. Token registration can fail even though the rest of the path exists.
3. **Play Games / Play Integrity / signature checks**: the notification transport may be FCM and may work, but the app can refuse to sign in, load or operate. A local user-space shim cannot satisfy Google's signature or server-side integrity. Use the GMS Gateway (`docs/gms-gateway.md`) or a per-app patch; a patch still cannot fix Play Integrity.
4. **Huawei Push / HMS**: the app talks to Huawei's push service. It works natively on the Huawei phone and does not need Hualo Core.
5. **Own push / WebSocket / polling**: the app runs its own connection or polls a server. It works if the app and its servers work without Google; Hualo is not involved.

## How an FCM notification reaches the app

```
app calls Hualo Core
  -> legacy registration
  -> token
  -> MCS connection in Hualo Core
  -> com.google.android.c2dm.intent.RECEIVE
  -> app's Firebase receiver / FirebaseMessagingService
  -> app posts the notification
```

The final step belongs to the app. A data-only message can arrive successfully and still produce no visible notification if the app does not post one or is not running.

When the app runs locally, its notification is genuinely owned by the original app. When it runs only on a GMS device, the relay copies the title, body, icon, color and channel; Android attributes the posting package to Hualo Bridge unless a generated notification shell owns the original package name on Huawei. The shell changes the visible package identity without root; it does not run the original app or carry its signature. See `docs/notification-shell.md`.

## What the scanner found on the PPA-LX2

Command:

```
python3 tools/classify-push-apps.py --serial <huawei-serial>
```

The scanner uses installed package metadata, not runtime behavior:

- **Hualo FCM transport present:** 21 apps.
- **Hualo FCM + Play Games gate:** 1 app (`com.activision.callofduty.shooter`).
- **HMS native:** 4 apps.
- **Own push / no Google FCM:** 38 apps.

Examples:

| Package | Transport | Note |
| --- | --- | --- |
| `com.microsoft.office.outlook` | FCM | Legacy receiver present; Hualo can carry the transport. |
| `com.moodle.moodlemobile` | FCM | Legacy receiver present. |
| `com.activision.callofduty.shooter` | FCM + Play Games | Play Games is an additional gate; FCM alone is not enough if the game insists on it. |
| `com.cisco.im` | FCM | Transport is present, but Cisco is the known signature-check failure. Transport classification is not a runtime guarantee. |
| `com.deepseek.chat` | No Google FCM | Uses its own connection/service. |
| `com.orbiscreen.android` | No Google FCM | Local app; no Google push transport. |

The scanner cannot see every runtime signature check or server-side gate; treat the route as the first filter, not a promise.

## Games specifically

- A game that uses legacy FCM for offers, energy or event alerts can receive those notifications through Hualo Core while it is signed in and has registered.
- A game that requires Play Games sign-in, Play Integrity or server attestation may run partially or refuse to run. For those, the reliable no-root path is the GMS Gateway on a real GMS device.
- The relay sender can capture notifications on the GMS device for allowlisted games. It only sees notifications the game posts; a data-only message that produces no notification cannot be captured.
- Competitive or anti-cheat games should run on the unmodified GMS device, not in a patched or virtualized local environment. This is a compatibility and account-integrity boundary.

## Other ideas

- **Add the native `ICloudMessagingService` binder** for Firebase 26 games and apps that do not fall back.
- **Use a spare GMS phone as a notification hub**: install the game there, keep it signed in, forward only its notifications with `relay-sender`.
- **Use the GMS Gateway** when the game needs its full interface, not only notifications. It runs the real app on real GMS hardware.
- **Use the Huawei AppGallery/HMS build** when the developer publishes one.
- **Use a per-app patch** only for local signature checks; it does not fix Play Integrity and may break anti-cheat.
- **Use the app's own web/email/SMS notifications** where available.
- **Use a cloud Android device** as a remote GMS hub if no spare phone is available; this is the same gateway model with more latency.
- **Use a virtual Android container** for apps that only need GMS presence; it is heavier, slower and less reliable than a real GMS device.

## Current boundary

The clean-room core is strongest for FCM apps that tolerate a non-Google-signed GMS package. Apps that require Google's signing certificate, Play Games or Play Integrity are not solved locally by any user-space app; the honest no-root answer is remote execution on a real GMS device, with notification forwarding or the browser gateway.
