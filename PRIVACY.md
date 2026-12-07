<div align="center">

# Privacy Policy - Hualo

[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)

</div>

---

## Summary

Hualo has no analytics, advertising SDK, user account or telemetry service. It processes only what is required to register for push, deliver notifications and install signed updates.

## Hualo Core

- Connects to the Google check-in, Firebase Installations, registration and MCS endpoints using the server-issued check-in identity.
- Sends the registering app's package, signature and Firebase Installation auth token to the registration endpoint, as Google requires for FCM.
- Stores the check-in identity and recent MCS persistent IDs locally in Keystore-backed encrypted preferences.
- Does not upload notification contents to Hualo or any Hualo server. Google and the app's own backend still process the push as part of FCM.

## Hualo Manager

- Reads the public GitHub Releases API to find signed updates.
- Downloads APKs from GitHub and verifies SHA-256 and the pinned release certificate.
- Keeps downloaded APKs in the app cache until Android installs or rejects them.
- Has no analytics, account, advertising or background upload.

## Hualo Relay

- Forwards notifications only to the paired Hualo installation over the configured TLS connection.
- The notification title, body and metadata leave the GMS device; the relay uses TLS pinning and an encrypted envelope.
- Notification Center stores received notifications locally so the user can read them. Uninstalling Hualo or clearing Hualo data removes them.

## Diagnostics

Diagnostics may include device model, Android version, package versions, signatures and relay status. Tokens, identity values, relay secrets and notification payloads are excluded.

## Contact

Privacy questions and reports can be opened through [GitHub Issues](https://github.com/shadow-x78/hualo/issues) or a private [security advisory](https://github.com/shadow-x78/hualo/security/advisories/new).
