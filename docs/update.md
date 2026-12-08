<div align="center">

# Update Path - Hualo

[![Core](https://img.shields.io/badge/core-0.7.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="update.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Check

Hualo reads the latest GitHub release once per 24 hours and shows the tag when it is newer than the installed suite. The check is read-only: it sends no token, identity or notification data.

## Install

1. Open the release page from Hualo.
2. Download the signed APK for each app.
3. Install with the Android package installer or `adb install -r`.

Android refuses an APK signed by a different certificate. That is the update signature check; Hualo does not bypass it. Never uninstall Hualo Core to update it unless the encrypted identity was exported first.

## Rollback

Keep the previous signed APK and `SHA256SUMS`. A same-signature older APK can be installed only if its `versionCode` is higher; otherwise export the identity and perform a controlled reinstall.
