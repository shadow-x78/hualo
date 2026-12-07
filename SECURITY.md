<div align="center">

# Security Policy - Hualo

[![Core](https://img.shields.io/badge/core-0.3.18-2563eb?style=flat-square&logo=semver)](CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Table of Contents

- [Supported Versions](#supported-versions)
- [Reporting a Vulnerability](#reporting)
- [Security Model](#security-model)
- [Secrets and Logs](#secrets-and-logs)
- [Boundaries](#boundaries)

---

<a id="supported-versions"></a>
## Supported Versions

| Version | Supported |
| :--- | :--- |
| 0.3.x | ✅ Active |
| < 0.3 | ❌ Not supported |

Build from `main` before reporting an issue.

<a id="reporting"></a>
## Reporting a Vulnerability

Open a private advisory at [GitHub Security Advisories](https://github.com/shadow-x78/hualo/security/advisories/new).

Include the affected app or module, the version, reproduction steps, the security impact and any suggested mitigation. Do not open a public issue for an unpatched vulnerability and do not include real tokens or notification contents.

<a id="security-model"></a>
## Security Model

- Hualo Core is a normal user app installed as `com.google.android.gms` on a device where that package is free. It does not modify the system partition, SELinux policy or the Huawei framework.
- The core verifies the caller UID for binder registrations and never trusts a package name supplied in a request bundle.
- Check-in identity, relay tokens and TLS keys are stored in Keystore-backed encrypted preferences. The store fails closed on corruption.
- The relay uses TLS 1.2/1.3 with a pinned self-signed certificate, an inner HMAC-SHA256 and AES-GCM envelope, and never forwards to an unpaired sender.
- Relay all-app mode is explicit, warns the user, and supports per-package exclusions. Selected-app mode forwards only listed packages.
- The Store stub supplies package presence only; it is not a payment or download service.

<a id="secrets-and-logs"></a>
## Secrets and Logs

Never log or commit a check-in security token, FCM registration token, relay token, TLS private key or full notification payload. Diagnostics may expose package names, versions, capability status and a truncated fingerprint only.

The only credential file used by the build is the external Firebase configuration for a verification client. It is ignored and must never be committed.

<a id="boundaries"></a>
## Boundaries

Google signature enforcement and Play Integrity are cryptographic boundaries. No user-space core passes them. Apps that require a Google-signed GMS must run on a real GMS device and use the relay or GMS Gateway, or have their own local check patched with the risks documented in `docs/signature-apps.md`.

---

<div align="center">

[Back to README](README.md) · [Contributing](CONTRIBUTING.md) · [Documentation](docs/)

</div>
