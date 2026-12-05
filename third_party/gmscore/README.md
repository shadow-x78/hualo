# Hualo Core source

Hualo Core is built from the upstream microG GmsCore source at a pinned tag, with a small branding and version patch. It is not the prebuilt microG APK.

| Property | Value |
| --- | --- |
| Upstream | https://github.com/microg/GmsCore |
| Tag | `v0.3.18.252432` |
| Source archive | `GmsCore-0.3.18.252432.zip` |
| SHA-256 | `239c32f2ac7ff66f10aece0cc55efe96c53e795460619dd190e01488faf873f6` |
| Variant | `vtmHuaweiRelease` for the core, `huaweiRelease` for the store |
| License | Apache License 2.0 |

## Patches

`hualo-branding.patch` changes:

- removes the Git dependency from the version calculation;
- fixes the core version to `0.3.18.252432-hualo` (`252432036`);
- fixes the store version to `40.2.26.84022636-hualo` (`84022636`);
- removes the `-hw` version suffix;
- renames the default app and settings labels to Hualo Core.

`tools/brand-gmscore.py` replaces the app labels in every locale with Hualo Core and Hualo Store.

## Build

```
tools/build-hualo-core.sh
```

The script verifies the archive checksum, extracts it under `build/`, applies the patch and branding, builds both release variants, signs them with the configured keystore and writes:

- `build/hualo-core/hualo-core.apk`
- `build/hualo-store/hualo-store.apk`

By default the Android debug keystore is used. Set `HUALO_KEYSTORE`, `HUALO_KEY_ALIAS`, `HUALO_KEYSTORE_PASS` and `HUALO_KEY_PASS` for a production key. A debug key must not be used for a public release.

## Package identity

The core keeps the package name `com.google.android.gms` because apps and the Firebase SDK bind to that name. The store keeps `com.android.vending`. Both are signed with the same Hualo key, which lets the Hualo companion hold the C2DM send permission and run the local bridge.

## Provenance

The source is unmodified except for the files listed in the patch and the locale labels applied by the branding script. Keep the upstream notice and this license with every distributed build.
