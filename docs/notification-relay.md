<div align="center">

# Hualo Notification Relay - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="notification-relay.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Purpose](#purpose)
- [Architecture](#architecture)
- [Request envelope](#request-envelope)
- [Setup](#setup)
- [Notification identity](#notification-identity)
- [Security](#security)
- [Verified during development](#verified-during-development)
- [Limits](#limits)

---

## Purpose

Some applications refuse to run unless they can verify Google's Play Services signing certificate. No normal app on the Huawei phone can satisfy that check without root, a system patch, or patching the target app. The relay avoids the check entirely:

- the signature-checking app runs on a device or emulator with real Google Play Services;
- a lightweight sender reads its notifications and forwards them to Hualo Bridge on the Huawei phone;
- Hualo Bridge displays them as normal notifications.

No root, no container, no system modification and no constant CPU load on the Huawei phone. For apps that need full interactive use, `docs/gms-gateway.md` adds a remote screen and input gateway.

## Architecture

```
GMS device / emulator
  app -> Android notification
       -> Hualo Relay Sender (NotificationListenerService)
       -> TLS 1.2/1.3, pinned self-signed server certificate
            -> HMAC-SHA256 + AES-GCM envelope
                 -> Hualo Bridge on Huawei
                 -> notification
```

## Request envelope

- The relay listens on TLS 1.2/1.3 only; cleartext traffic is disabled in both apps.
- The sender pins the SHA-256 fingerprint of the server certificate. A wrong certificate aborts the handshake.
- The certificate and EC private key are generated on the Huawei phone and stored with Android Keystore AES-GCM.
- The shared relay token is never sent over the network.
- Keys are derived from the token with HMAC-SHA256 labels.
- The notification JSON is encrypted with AES-256-GCM.
- The request carries timestamp, nonce, ciphertext and an HMAC-SHA256 signature.
- The receiver rejects requests older than five minutes, bad signatures, undecryptable bodies and replayed nonces.
- Relay tokens are stored with Android Keystore AES-GCM on both apps.

The TLS layer protects the URL, headers, timing and payload metadata. The HMAC + AEAD envelope remains as a second layer and prevents replay or spoofing if the pinned endpoint is misconfigured. Do not expose port 8788 to the internet.

## Setup

### Huawei phone

1. Install Hualo Bridge (`control-app-debug.apk`).
2. Open Hualo Bridge and enable **Notification relay**.
3. Note the server URL, for example `https://192.168.1.23:8788`.
4. Copy the relay token and the TLS SHA-256 pin.
5. Keep both devices on the same trusted Wi-Fi network.

### GMS device or emulator

1. Install `relay-sender-debug.apk`.
2. Open Hualo Relay Sender.
3. Enter the Huawei server URL with `https://` and port `8788`.
4. Enter the relay token.
5. Enter the TLS SHA-256 pin exactly as shown by Hualo Bridge, with or without colons.
6. Choose **All apps** (default) to forward every notification the sender can read, or **Selected apps** and enter an allowlist such as `com.microsoft.office.outlook, com.microsoft.teams`. In all-apps mode, use exclusions for packages that must not leave the GMS device.
7. Save, then grant notification access to Hualo Relay Sender.
8. Open the sender once after every install/update so it can request a listener rebind and start its foreground service.
9. Use **Send test notification** to verify the link.
10. Run the signature-checking apps on this device. In all-apps mode every visible notification is forwarded except Hualo packages, system UI and the exclusions.

If the TLS pin is wrong, the sender reports a handshake failure and nothing is posted. If the relay sender is reinstalled, open it once; otherwise Huawei may not rebind the notification listener until a reboot. Existing configurations with a non-empty allowlist migrate to selected-apps mode; empty configurations start in all-apps mode.

## Notification identity

The sender copies the original notification's title, body, big text, subtext, color, timestamp, category, number, channel name and small/large icon. Hualo Bridge creates a per-app relay channel and posts the notification with the original icon and content. This removes the generic "Hualo Bridge" icon from the notification itself.

Android still attributes the posting package to Hualo Bridge, because notification ownership is enforced by UID. No normal user-space app can change the system header to another package without root/system modification. A notification relay therefore cannot make the shade say "Game X" under Google's rules.

To see the original app's own header, the app has to post the notification itself. That happens when the app runs locally and receives FCM through Hualo Core; in that case do not put the package in the relay allowlist. For an app that only runs on the GMS device, the honest options are the original notification on that device, the GMS Gateway screen, or a patched/system environment. The relay preserves the visible content and icon but not the system attribution.

The relay sender also runs a low-importance foreground service. This keeps the notification listener process alive on aggressive devices; open the sender once after installation so the listener rebind is requested.

## Security

- The sender reads the notifications the user grants through listener access. All-apps mode forwards everything except Hualo packages, system UI and user exclusions; selected-apps mode forwards only the allowlist.
- The receiver accepts TLS 1.2/1.3 connections only; cleartext HTTP is disabled.
- The sender pins the server certificate's SHA-256 fingerprint and fails closed on mismatch.
- The receiver authenticates and decrypts every request before posting.
- Tokens and the TLS private key are encrypted at rest with the Android Keystore.
- The sender and receiver skip their own packages to avoid feedback loops.
- No FCM tokens or Google credentials are stored by the relay.
- Restrict the phone and sender to a trusted network or VPN.

## Verified during development

- HMAC + AES-GCM envelope tested with unit tests for roundtrip, tamper, expiry and wrong-token rejection.
- TLS server and pinned client tested on the JVM, including wrong-pin rejection.
- On the PPA-LX2, the TLS relay served TLS 1.3 with the expected SHA-256 pin; the sender posted a notification through it, and Hualo Bridge displayed the decrypted notification.
- Legacy plaintext relay-token values migrated into Keystore ciphertext on both apps.
- The forged-package registration test resolved the caller package `com.hualo.securityprobe`, not the claimed `com.hualo.fcmtest`, on both the legacy and the Messenger binder paths.

A full external run with a real signature-checking app requires a second GMS device or emulator and the user's app account. Use `docs/gms-gateway.md` when the app needs its full interface, not only notifications.

## Limits

- This is a notification relay, not an on-device GMS signature bypass.
- The app itself does not run on the Huawei phone; its notifications are mirrored there.
- Play Integrity/SafetyNet-protected actions still happen on the GMS device if the app supports them.
- TLS protects the transport, but the Huawei phone and GMS device must still trust each other's network path.
- For interactive apps, use `docs/gms-gateway.md`; the relay alone only mirrors notifications.