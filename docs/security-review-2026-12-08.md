<div align="center">

# Security Review - Hualo

[![Core](https://img.shields.io/badge/core-0.8.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)

</div>

---

## Language

<a href="security-review-2026-12-08.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Scope

Independent code and configuration review of Hualo Core, the registration and MCS path, identity storage/backup, Hualo Relay, Hualo Manager install and update verification, exported Android components, release signing and the CI release workflow.

Method: source review, manifest/exported-surface map, package/UID checks, secret-pattern scan, OSV dependency audit, workflow review, and on-device install/log inspection on the PPA-LX2.

## Findings

| ID | Severity | Finding | Evidence | Disposition |
| --- | --- | --- | --- | --- |
| SR-01 | High | CI used floating action tags (`actions/checkout@v4`, etc.), so a compromised upstream tag could run with release secrets. | `.github/workflows/android.yml` before this review | Fixed: every action is pinned to a commit SHA. |
| SR-02 | Medium | Identity backup import called `readBytes()` before its 64 KiB limit check, allowing a large picked file to exhaust memory. | `CoreSetupActivity.importIdentity` | Fixed: bounded 64 KiB reader; oversized files are refused. |
| SR-03 | Medium | Hualo Manager verified checksum/certificate but did not reject an APK with a lower `versionCode` than the installed package. | `MainActivity.installTarget` | Fixed: downgrade is refused before creating the installer session. |
| SR-04 | Low | `DiagnosticsProvider` served any URI path under its authority. | `DiagnosticsProvider.query` | Fixed: only `registrations` is accepted; the provider remains signature-protected. |
| SR-05 | Medium | Release signing secrets are available to any tag build; the repository had no protected release environment or tag ruleset. | GitHub repository settings | Fixed: `release` environment requires owner approval, tag policy `v*`, and a `v*` tag ruleset restricts creation/update/deletion (owner bypass). |
| SR-06 | Low | Registration ledger stores package names and timestamps in plain local preferences. | `RegistrationLedger.kt` | Accepted: no tokens, payloads or identity values; local app data only. |
| SR-07 | Low | The per-file `.sha256` comes from the same release response and is not independently signed; the APK signer pin is the real trust anchor. | `ReleaseParser`, `ApkVerifier` | Accepted: checksum guards corruption; release certificate is pinned and enforced. |
| SR-08 | Low | Legacy exported receivers accept token-request/boot intents. | `TokenRequestReceiver`, `BootReceiver`, manifest | Accepted: token requests derive the package from a caller-owned PendingIntent; boot actions are system broadcasts. |
| SR-09 | Info | OSV reports no known vulnerabilities for the resolved Maven set. | `tools/audit-dependencies.py` | No action. |
| SR-10 | Info | No real secret, token or private key is tracked in the repository; the release keystore is outside git. | repository scan and `.gitignore` | No action. |

## External boundary

This is an independent review performed in the repository. It is not a signed third-party human audit. A human external reviewer still needs read-only repository access and the threat-model packet; the release-key and protected-environment finding (SR-05) cannot be closed by source changes alone.

## Verification

```bash
python3 tools/audit-dependencies.py
./gradlew :hualo-manager:testDebugUnitTest :cleanroom-core:assembleRelease :hualo-manager:assembleRelease
```

## Residual risk

- A repository writer who can modify the release workflow or tag can expose the signing secret until SR-05 is closed with a protected environment/ruleset.
- Users who install an APK from outside GitHub bypass the Manager's certificate pin; the platform still enforces an update signature.
- Signature and Play Integrity boundaries remain as documented in `docs/signature-apps.md`.
