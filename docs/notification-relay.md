# Hualo Notification Relay

## Purpose

Some applications refuse to run unless they can verify Google's Play Services signing certificate. No normal app on the Huawei phone can satisfy that check without root, a system patch, or patching the target app. The relay avoids the check entirely:

- the signature-checking app runs on a device or emulator with real Google Play Services;
- a lightweight sender reads its notifications and forwards them to Hualo Bridge on the Huawei phone;
- Hualo Bridge displays them as normal notifications.

No root, no container, no system modification and no constant CPU load on the Huawei phone.

## Architecture

```
GMS device / emulator
  app -> Android notification
       -> Hualo Relay Sender (NotificationListenerService)
       -> HMAC-SHA256 + AES-GCM envelope over HTTP
            -> Hualo Bridge on Huawei
            -> notification
```

## Request envelope

- The shared relay token is never sent over the network.
- Keys are derived from the token with HMAC-SHA256 labels.
- The notification JSON is encrypted with AES-256-GCM.
- The request carries timestamp, nonce, ciphertext and an HMAC-SHA256 signature.
- The receiver rejects requests older than five minutes, bad signatures, undecryptable bodies and replayed nonces.
- Relay tokens are stored with Android Keystore AES-GCM on both apps.

The HTTP headers, URL and request size are still visible on the local network. Use a trusted Wi-Fi network; do not expose port 8787 to the internet. Full TLS with certificate distribution is not implemented; the HMAC + AEAD envelope protects the notification payload and prevents spoofing/replay.

## Setup

### Huawei phone

1. Install Hualo Bridge (`control-app-debug.apk`).
2. Open Hualo Bridge and enable **Notification relay**.
3. Note the server URL, for example `http://192.168.1.23:8787`.
4. Copy the relay token.
5. Keep both devices on the same trusted Wi-Fi network.

### GMS device or emulator

1. Install `relay-sender-debug.apk`.
2. Open Hualo Relay Sender.
3. Enter the Huawei server URL.
4. Enter the relay token.
5. Enter the package allowlist, for example `com.microsoft.office.outlook, com.microsoft.teams`. The sender forwards nothing until a package is listed.
6. Save, then grant notification access to Hualo Relay Sender.
7. Use **Send test notification** to verify the link.
8. Run the signature-checking apps on this device. Only allowlisted notifications are forwarded.

## Security

- The sender reads only notifications from the packages in its allowlist (plus the listener access granted by the user).
- The receiver authenticates and decrypts every request before posting.
- Tokens are encrypted at rest with the Android Keystore.
- The sender and receiver skip their own packages to avoid feedback loops.
- No FCM tokens or Google credentials are stored by the relay.
- Restrict the phone and sender to a trusted network or VPN.

## Verified during development

- HMAC + AES-GCM envelope tested with unit tests for roundtrip, tamper, expiry and wrong-token rejection.
- On the PPA-LX2, the sender captured a shell notification, sent it over the encrypted envelope, and Hualo Bridge decrypted and posted the relayed notification.
- Legacy plaintext relay-token values migrated into Keystore ciphertext on both apps.
- The forged-package legacy registration test resolved the caller package `dev.hualo.securityprobe`, not the claimed `dev.hualo.fcmtest`.

A full external run with a real signature-checking app requires a second GMS device or emulator and the user's app account.

## Limits

- This is a notification relay, not an on-device GMS signature bypass.
- The app itself does not run on the Huawei phone; its notifications are mirrored there.
- Play Integrity/SafetyNet-protected actions still happen on the GMS device if the app supports them.
- HTTP metadata is visible on the LAN even though the payload is encrypted.
