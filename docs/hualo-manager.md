<div align="center">

# Hualo Manager - Hualo

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="hualo-manager.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Overview

Hualo Manager is the installer and lifecycle app for the suite. It checks the device, shows the installed versions and signers, downloads signed releases from GitHub, verifies the checksum and release certificate, and hands the APK to Android's `PackageInstaller` for user-approved installation.

## Install flow

1. Open **Signed releases** and select **Check latest release**.
2. Allow install unknown apps for Hualo Manager.
3. Select the app to install or update. A debug-signed Core cannot be updated in place; export the identity first, uninstall the old Core, install the signed release, then import the identity.
4. Android shows its own install confirmation. Hualo Manager never installs silently.
5. Reboot and confirm Hualo Core is running; open Hualo for battery and auto-start settings.

## Privacy

See [PRIVACY.md](../PRIVACY.md).

## Safety

- Only HTTPS GitHub release URLs are used.
- The APK must match the pinned release certificate and its per-file `.sha256`.
- Package name and version are checked before the installer session.
- Tokens, identity values and notification contents are never logged.
- Relay pairing remains in Hualo Relay; Hualo Manager only opens it.
