# Security and privacy

> Current implementation: the clean-room core stores its check-in identity with AES-GCM in the Android Keystore and does not include microG code. The source-fork notes below remain historical; see `docs/cleanroom-fcm.md`.

## Assets

- FCM registration tokens and Firebase project identities held by Hualo Core.
- Notification and data payloads delivered by applications' backends.
- Google account data if the user adds an account to Hualo Core.
- Local diagnostics, package names and token fingerprints.
- Backend credentials for future custom services, which must never ship in the APK.

## Trust model

Hualo Core and Hualo Store are built from the pinned Apache-2.0 microG GmsCore source. The source archive checksum is verified, the branding patch is small and visible, and the build is reproducible through `tools/build-hualo-core.sh`.

Consequences:

- Hualo Core is not signed by Google.
- Apps that verify the Play Services signature or require Play Integrity remain unsupported. Hualo does not spoof signatures, forge attestations, or hide that limitation.
- Hualo Core is trusted to handle tokens and messages. Users who do not accept that trust boundary should not install the suite.
- Hualo Bridge cannot read Hualo Core's token store.

## Signing

For the verified build, Hualo Core, Hualo Store and Hualo Bridge are signed with the Android debug key. This is acceptable for a prepared test device and makes the matched-permission behavior reproducible, but it must not be used for a public release.

A production build must use a dedicated Hualo release key through:

- `HUALO_KEYSTORE`
- `HUALO_KEY_ALIAS`
- `HUALO_KEYSTORE_PASS`
- `HUALO_KEY_PASS`

All three APKs must be signed with the same production key, or Hualo Bridge loses the C2DM send permission.

## Permission ownership

Hualo Core owns the Google permission names:

- `com.google.android.c2dm.permission.SEND` (`privileged|signature`)
- `com.google.android.c2dm.permission.RECEIVE` (`normal`)

Hualo Bridge requests the send permission and is granted it because it shares the core's signing certificate. This enables the local bridge without root. A differently signed companion is denied and the UI hides the local path.

## Local token storage

The optional local bridge stores scoped token records in AES-256-GCM ciphertext with an Android Keystore key (`hualo.token.v1`). The store fails closed on corruption. Diagnostics expose only package, project and a truncated SHA-256 fingerprint; raw tokens and payload values are never logged.

Hualo Core's own token storage follows the upstream implementation and is outside this store.

## Watchdog

Hualo Bridge sends an explicit `org.microg.gms.gcm.RECONNECT` broadcast to Hualo Core every 15 minutes and on boot. The intent targets the core's exported trigger receiver and includes `FLAG_INCLUDE_STOPPED_PACKAGES`. It does not contain payloads or credentials.

The watchdog respects the core's Cloud Messaging setting: the normal reconnect action does not force-enable a disabled transport.

## Backend rules

For any future custom backend:

- Authenticate every endpoint and rotate credentials.
- Keep Google or Huawei credentials on the server, never in the APK.
- Do not log payload bodies by default.
- Enforce replay protection and per-user authorization.
- Separate production and test projects.

## HMS rules

HMS is opt-in per application. The core does not route FCM messages into HMS for arbitrary packages. Huawei credentials and server-side push calls stay on the backend. A package is listed as HMS-capable only when its own code registers for HMS.

## Device safety

- Back up the device before flashing the Magisk module.
- Confirm the recovery path before flashing: remove `/data/adb/modules/hualo_gms_bridge` in Magisk safe mode or recovery.
- The module does not alter the system partition, SELinux policy, or the Huawei framework.
- `service.sh` only adjusts Doze and `RUN_IN_BACKGROUND` for the three packages and sends a reconnect broadcast; all are reversible.
- Do not install two different builds that both claim `com.google.android.gms` unless their signatures match.

## Reporting

A useful diagnostic report contains:

- device model, Android release, API level and EMUI version;
- Hualo Core version and package name;
- whether Hualo Bridge holds the C2DM send permission;
- transport state and allowlist for the local bridge;
- capability statuses;
- token fingerprints for the local store, never tokens;
- the exact dispatch outcome for a failing package.

The companion copies this report without message contents.
