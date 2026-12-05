# Hualo Core upstream integration

## Pinned source

| Property | Value |
| --- | --- |
| Upstream | https://github.com/microg/GmsCore |
| Tag | `v0.3.18.252432` |
| Source archive | `third_party/gmscore/GmsCore-0.3.18.252432.zip` |
| SHA-256 | `239c32f2ac7ff66f10aece0cc55efe96c53e795460619dd190e01488faf873f6` |
| License | Apache License 2.0 |
| Core variant | `vtmHuaweiRelease` |
| Store variant | `huaweiRelease` |

Hualo Core and Hualo Store are built from this source. The prebuilt microG APK is no longer used or distributed by the product.

## Branding and patches

- `third_party/gmscore/hualo-branding.patch` removes the Git version dependency, fixes the Hualo versions, removes the `-hw` suffix and renames the default labels.
- `tools/brand-gmscore.py` replaces app labels in every locale.
- `tools/build-hualo-core.sh` verifies the archive, applies both, builds the release variants, signs them and copies the APKs to `build/`.

Core version: `0.3.18.252432-hualo` (`252432036`).
Store version: `40.2.26.84022636-hualo` (`84022636`).

## Package identity

The core keeps `com.google.android.gms` because Firebase clients and applications bind to that name. The store keeps `com.android.vending` because applications check for a Play Store package.

All three Hualo APKs are signed with the same key. This gives Hualo Bridge the `com.google.android.c2dm.permission.SEND` permission without root and keeps the local bridge functional. A production build must replace the debug key with a dedicated Hualo release key.

## Why a source build

The product must not depend on an externally built microG APK. Building from the pinned source gives:

- control over the package contents and version;
- reproducible branding and signing;
- a place to add Hualo-specific fixes;
- a clear Apache-2.0 provenance chain.

It does not remove the protocol's fundamental limits. Apps that verify Google's signature still fail, because Hualo is not signed by Google.

## Scope

Reused from upstream:

- GMS package identity and service plumbing.
- Device registration and check-in.
- MCS transport and push delivery.
- Store package behavior.

Out of scope for Hualo claims:

- Google Sign-In and account management.
- Maps, location and places.
- Play Billing.
- DroidGuard, Play Integrity and SafetyNet.
- A transparent FCM-to-HMS relay.

These remain unsupported or unverified in `CapabilityReport` and the compatibility matrix.

## Updating the source

1. Choose a new upstream tag.
2. Download the source archive and record its SHA-256.
3. Update the tag, archive name, checksum and patch paths in `third_party/gmscore/README.md`, `tools/build-hualo-core.sh`, this document and the notice.
4. Rebase `third_party/gmscore/hualo-branding.patch` on the new source.
5. Run `tools/build-hualo-core.sh`.
6. Install the new core and store, re-register apps and update the verification log.
7. Rebuild the module and update all checksums.

## Provenance

Keep `third_party/gmscore/LICENSE`, `third_party/gmscore/NOTICE.txt` and the source archive with every distributed build. Hualo is not the official microG application and is not endorsed by the microG Project.
