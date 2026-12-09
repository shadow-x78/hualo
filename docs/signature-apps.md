<div align="center">

# Signature-enforcing app matrix - Hualo

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="signature-apps.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

Android gives no user-space app a way to pass a Google certificate check. This matrix records what was observed per application and the recommended no-root route. It is evidence for the compatibility matrix, not a claim that the signature boundary can be removed.

| App | Package | Signature behaviour | Verified | Recommended route |
| --- | --- | --- | --- | --- |
| Revenge | `app.revenge` | No signature rejection observed; Firebase FCM works through Hualo Core | 2026-12-06: live Discord messages delivered, `MESSAGE_CREATE` notification posted | Local execution (current) |
| Brave, Call of Duty, Moodle, Windows App, Sahm, EnhanceFox | see `compatibility-matrix.md` | Registered without a signature failure in the final source-fork run | Historical run, not re-tested on the clean-room build | Local execution; re-test per app |
| Cisco IM / Jabber | `com.cisco.im` | Reports the Play Services signature as invalid once a Play Store package exists | Historical observation; not re-tested on the clean-room build | Per-app patch (`docs/signature-patch.md`) or GMS Gateway (`docs/gms-gateway.md`) |
| Google Maps (native) | `com.google.android.apps.maps` | Maps 26.49 opens but the map canvas is blank; it queries the missing `com.google.settings` provider and expects the Google-signed Maps SDK | 2026-12-09 on PPA-LX2, Core 0.9.0 | Browser Maps, Petal/HERE, or a real GMS device; see `google-maps-analysis.md` |
| Apps requiring Play Integrity verdicts | varies | Server-side attestation cannot be produced by an unsigned core | Repeated observation across apps | Run on real GMS hardware; relay notifications to the Huawei device |

## Rules

- Local execution is preferred when the app only checks package presence or version.
- If the app verifies the certificate, patch only the app's own check and expect server-side trust to remain a risk.
- If the app needs Play Integrity or server trust, run it on a real GMS device; use the relay for notifications and the gateway for the full interface. The relay forwards all apps by default; switch it to selected apps or add exclusions for anything sensitive.
- Never install a same-name clone: Android will attribute notifications to Hualo, and the clone is not the original app.