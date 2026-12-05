# Hualo Notification Relay

## Purpose

Some applications refuse to run unless they can verify Google's Play Services signing certificate. No normal app on the Huawei phone can satisfy that check without root, a system patch, or patching the target app. The relay avoids the check entirely:

- the signature-checking app runs on a device or emulator that has real Google Play Services;
- a lightweight sender reads its notifications and forwards them to Hualo Bridge on the Huawei phone;
- Hualo Bridge displays them as normal notifications.

No root, no container, no system modification on the Huawei phone, and no constant CPU load; the receiver is a foreground network listener.

## Architecture

```
GMS device / emulator
  app -> Android notification
       -> Hualo Relay Sender (NotificationListenerService)
       -> HTTP POST /notify (Wi-Fi)
            -> Hualo Bridge on Huawei
            -> notification
```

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
3. Enter the Huawei server URL and the relay token.
4. Save, then grant notification access to Hualo Relay Sender.
5. Use **Send test notification** to verify the link.
6. Run the apps that need Google's signature on this device. Their notifications are forwarded to the Huawei phone.

## Security

- The receiver requires the random bearer token shown in Hualo Bridge on every POST.
- The transport is HTTP on the local network. Do not expose port 8787 to the internet and do not use the relay on an untrusted Wi-Fi network.
- Notification contents cross the LAN unencrypted. Use a trusted network or a VPN with encryption.
- The sender skips its own notifications and Hualo Bridge notifications to avoid feedback loops.
- No FCM tokens or Google credentials are stored by the relay.

## Verified during development

- Hualo Bridge started the relay and returned `{"status":"ok"}` to a token-authenticated POST.
- The relay notification was recorded by Android's NotificationManager on the `hualo_relay` channel.
- The sender captured notifications and completed POSTs to the bridge; a feedback loop through the bridge's own relay notifications was found and excluded.

A full external run requires a second GMS device or emulator and is the recommended production use for signature-enforcing apps.

## Limits

- This is a notification relay, not an on-device GMS signature bypass.
- The app itself does not run on the Huawei phone; its notifications are mirrored there.
- Play Integrity/SafetyNet-protected actions still happen on the GMS device if the app supports them.
