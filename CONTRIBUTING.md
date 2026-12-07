<div align="center">

# Contributing to Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750a4?style=flat-square)

</div>

---

## Table of Contents

- [Day-to-Day Work](#day-to-day-work)
- [Code Style](#code-style)
- [Verification Checklist](#verification-checklist)
- [Release Process](#release-process)

---

Contributions to Hualo are welcome. Please note that this project is released with a [Contributor Code of Conduct](CODE_OF_CONDUCT.md). By participating you agree to abide by its terms.

## Day-to-Day Work

- **Branches:** `feature/`, `fix/`, `docs/` or `chore/`, branched from `main`.
- **Commits:** `hualo | <type>: <description>` for work, `hualo | vX.Y.Z | <type>: <description>` for a release. Types: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`.
- **Pull requests:** target `main`, keep the change focused, include the verification output and update the docs that the change invalidates.
- **Dependencies:** do not upgrade a dependency inside a feature or fix; open a dedicated dependency change with the license and vulnerability check.

## Code Style

- Kotlin follows the existing Compose and coroutine idioms; a public behaviour change comes with a test.
- Gradle modules keep their current namespace and package contract. `cleanroom-core` must keep `applicationId = "com.google.android.gms"` and `store-stub` must keep `com.android.vending`.
- Source files carry no comments except a file-top credit header and tool directives. Documentation explains decisions; code does not.
- Configuration files follow the house header style:

```text
# ─────────────────────────────────────────────
# Hualo - <File Purpose>
# ─────────────────────────────────────────────

# ── <Section Name> ──
```

- Strings that users see are added to both `values/strings.xml` and `values-ar/strings.xml`, or removed from both.
- Never log a token, security token, relay secret or notification payload.

## Verification Checklist

```bash
./gradlew :cleanroom-fcm:test :core-contracts:test \
  :relay-protocol:test :relay-tls:test
./gradlew :cleanroom-core:assembleDebug :store-stub:assembleDebug \
  :control-app:assembleDebug :relay-sender:assembleDebug
./gradlew :cleanroom-core:lintDebug :control-app:lintDebug \
  :relay-sender:lintDebug :store-stub:lintDebug
python3 tools/audit-dependencies.py
```

For a core or UI change, also install on the PPA-LX2 and verify the foreground MCS service, a controlled FCM delivery, and the four Compose screens.

## Release Process

A release is one commit containing the pending work and the version bump:

1. Update `versionName` in `cleanroom-core/build.gradle.kts` and the version badges in `README.md`, `README_AR.md`, `CONTRIBUTING.md`, `SECURITY.md` and `CHANGELOG.md`.
2. Move the pending `CHANGELOG.md` entry into `## [vX.Y.Z] - <date>`.
3. Verify with the checklist above and install on the reference device.
4. Commit and tag:

```bash
git add README.md README_AR.md CONTRIBUTING.md SECURITY.md CHANGELOG.md cleanroom-core/build.gradle.kts
git commit -m "hualo | vX.Y.Z | release: <one-line summary>"
git tag -a vX.Y.Z -m "vX.Y.Z - <one-line summary>"
git push origin main vX.Y.Z
```

Updates to `cleanroom-core` are installed with `adb install -r`; never uninstall it to update, because that resets the check-in identity.

---

<div align="center">

Built by <a href="https://github.com/shadow-x78">shadow-x78</a> ·
[Code of Conduct](CODE_OF_CONDUCT.md) ·
[Back to README](README.md)

</div>
