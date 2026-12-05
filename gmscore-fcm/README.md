# gmscore-fcm

This module detects and reports the installed Hualo Core.

Current state:

- `GmsCoreRuntime` reads `com.google.android.gms` and reports the Hualo Core version.
- The FCM registration capability is `SUPPORTED` when Hualo Core is installed and `NOT_INSTALLED` otherwise.
- `UnavailableFcmRegistrationGateway` is reserved for a future direct integration; the product delegates registration to Hualo Core.

The core itself is built from the pinned source in `third_party/gmscore` by `tools/build-hualo-core.sh`.
