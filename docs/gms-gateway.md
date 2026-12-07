<div align="center">

# Hualo GMS Gateway - Hualo

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="gms-gateway.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Purpose](#purpose)
- [Architecture](#architecture)
- [Requirements](#requirements)
- [Start the gateway](#start-the-gateway)
- [Security](#security)
- [Limits](#limits)
- [Verification](#verification)

---

## Purpose

Some apps require Google Play Services, verify Google's signing certificate, or rely on Play Integrity. A user-space app on the Huawei phone cannot satisfy those checks: the check is cryptographic, and the missing key is Google's. Patching every target app is fragile.

The gateway takes a different route. The protected app runs on a real GMS device or a Google Play emulator. The Huawei phone displays that device's screen in a browser and sends touch and key input back through ADB. No root, no system image change, and no signature spoofing are involved. The app sees a genuine GMS environment.

This is remote execution, not local compatibility. It is the correct fallback when local FCM compatibility cannot pass a signature or integrity check.

## Architecture

```
GMS phone or Play emulator
  app runs locally with real Play Services
     ^
     | ADB over USB or Wi-Fi
     |
Hualo GMS Gateway (Termux on the Huawei phone, or a PC)
     ^
     | HTTP on localhost or trusted LAN
     |
Huawei browser
  MJPEG screen + tap/key/text controls
```

Notifications can be mirrored separately by `relay-sender` and Hualo Bridge. The gateway handles interactive apps; the relay handles background notifications.

## Requirements

- A GMS phone or a Google Play Android emulator with the target app installed and signed in.
- ADB access to that device. A physical GMS phone needs Developer options and wireless debugging; USB works when using a PC.
- Python 3 and `adb` on the gateway host. On the Huawei phone, Termux provides both:
  `pkg install python android-tools`.
- The Huawei phone and the GMS device on a trusted network, or ADB over USB.

## Start the gateway

On a PC:

```
adb devices
python3 tools/gms-gateway.py --serial <gms-device-serial> --host 0.0.0.0 --port 8099
```

Open the printed URL on the Huawei browser and enter the printed gateway token in the login form. The token is stored in an HTTP-only cookie; it is not part of any URL. The default bind address is `127.0.0.1`; use `0.0.0.0` only on a trusted LAN or through a VPN/SSH tunnel.

On the Huawei phone with Termux:

```
adb pair <gms-phone-ip>:<pair-port>
adb connect <gms-phone-ip>:<debug-port>
python3 tools/gms-gateway.py --serial <gms-device-serial> --host 127.0.0.1 --port 8099
```

Then open the printed `http://127.0.0.1:8099/` URL in the Huawei browser and enter the printed token.

Enter a package name and press **Open app**, or launch the app manually on the GMS device. Tap the screen image to send a tap. Use Back, Home and Enter, or type text in the box. The image refreshes over MJPEG.

## Security

- The gateway controls the whole GMS device. Treat the gateway token as a password.
- Bind to `127.0.0.1` when running on the Huawei phone. Do not expose the gateway to the internet.
- On a LAN, use a VPN or SSH tunnel; the gateway itself is HTTP because it is a local control surface.
- The gateway does not store app credentials; the target app keeps them on the GMS device.
- Stop Termux or the gateway when finished. The GMS device screen can remain unlocked while it is controlled.

## Limits

- The app is not installed on the Huawei phone; it executes on the GMS device.
- Latency depends on ADB and the network. MJPEG is intentionally simple, not a low-latency game stream.
- Play Integrity passes only if the GMS device itself passes. A rooted or modified gateway device may still fail server-side attestation.
- The GMS device must remain powered, unlocked as needed, and connected.
- This is not a substitute for Hualo Core's local FCM path; it is the fallback for apps that cannot use it.

## Verification

Mechanics tested with a connected Android device:

- The gateway served the HTML page and a 1080x2400 PNG snapshot.
- Anonymous requests and a wrong login token returned HTTP 401; a correct login set an HTTP-only cookie and redirected to the page.
- The tap endpoint returned HTTP 204 after sending input through ADB.
- The cookie-authenticated page, snapshot and control paths work without root.

A full target-app run needs a GMS phone or Play emulator with the app installed and signed in; that device was not attached to this workspace.