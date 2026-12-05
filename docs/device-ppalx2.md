# Device notes: Huawei PPA-LX2

## Current clean-room install

```
./gradlew :cleanroom-core:assembleDebug :fcm-test-app:assembleDebug
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb shell am start -n com.google.android.gms/dev.hualo.cleanroom.core.CoreSetupActivity
adb install -r fcm-test-app/build/outputs/apk/debug/fcm-test-app-debug.apk
tools/tune-device.sh
```

Then launch `dev.hualo.fcmtest` and request a token. Hualo Core registers the token, connects MCS and delivers messages. The sections below describe the earlier source-fork suite and remain as history.

## Evidence collected during planning

```
adb devices -l
CNXNU...  device usb:1-9.1 product:PPAH-L22 model:PPA_LX2 device:HWPPA-H

ro.product.model          PPA-LX2
ro.product.version        (see build fingerprint)
ro.build.version.release  10
ro.build.version.sdk      29
ro.build.version.emui     EmotionUI_10.1.1
ro.build.version.harmony  (empty)
su -c id                  /system/bin/sh: su: inaccessible or not found
```

The serial number is redacted. Do not commit device identifiers.

## Final deployment model

Root is not required for the verified installation:

1. Hualo Core (`com.google.android.gms`)
2. Hualo Store (`com.android.vending`)
3. Hualo Bridge (`dev.hualo.core`)

Core and Store are built from the pinned source and signed by Hualo. The Bridge is signed with the same key, so it holds the C2DM send permission and the local bridge works.

A rooted device can instead flash the Magisk module, which installs the same three APKs as system apps. The module was not flashed on this device because Magisk is absent.

## Critical ordering and permission rules

- Install Hualo Core before launching apps that use FCM.
- Uninstall any previous core with the same package name but a different signature.
- Do not install the prebuilt microG APK and Hualo Core at the same time.
- Apps that already hold a token from a previous core may stay unregistered until their Firebase state is refreshed. Reinstalling the app without clearing user data, or using the app's own notification reset, may be required.
- Hualo Core, Hualo Store and Hualo Bridge must share a signing key for the local bridge permission to work.

## Install without root

```
tools/build-hualo-core.sh
adb install -r build/hualo-core/hualo-core.apk
adb install -r build/hualo-store/hualo-store.apk
adb install -r control-app/build/outputs/apk/debug/control-app-debug.apk
tools/tune-device.sh
```

Then:

1. Open Hualo Core and confirm Device registration and Cloud Messaging are On.
2. Disable battery optimization and enable auto-start in Huawei settings for all three packages.
3. Open Hualo Bridge and verify it reports the Hualo Core version.
4. Launch the FCM apps you need.
5. Open Cloud Messaging and verify the registered-app list and Connected status.

The final verified run listed Brave, Call of Duty, EnhanceFox, Hualo Core, Moodle, Sahm and Windows App, with `Unregistered apps: None`.

## Verify the local bridge

1. Install `test-app-debug.apk`.
2. Allowlist `dev.hualo.test` in Hualo Bridge.
3. Enable the local C2DM transport (it is available because Hualo Bridge shares the core key).
4. Send the test message.
5. Open Hualo Test Receiver and confirm the payload and notification.

## Magisk module

```
tools/package-magisk-module.sh
```

Flash `build/hualo_gms_bridge-v0.1.0-poc.zip` and reboot. The module installs:

- `system/app/HualoCore/HualoCore.apk`
- `system/app/HualoStore/HualoStore.apk`
- `system/app/HualoBridge/HualoBridge.apk`
- Apache license and upstream notice

`service.sh` adds all three to the Doze allowlist, sets `RUN_IN_BACKGROUND` and sends a reconnect broadcast.

## EMUI specifics

- Huawei may kill the core's persistent process. The Doze allowlist, background app-op and the 15-minute watchdog are required for reliable push.
- The final run showed the core was killed by `SIGKILL`, disconnected, and recovered after the allowlist and reconnect broadcast.
- Disable battery optimization and enable manual launch/auto-start for all three packages.
- Do not disable HMS Core; it remains the push provider for Huawei-aware apps.
- Keep the stock notification behavior untouched for apps that use HMS.

## Rollback

Without Magisk:

1. Uninstall Hualo Bridge.
2. Uninstall Hualo Store and Hualo Core.
3. Remove the Doze allowlist entries if desired.

With Magisk:

1. Remove the module in Magisk and reboot, or delete `/data/adb/modules/hualo_gms_bridge` in Magisk safe mode or recovery.
2. Do not wipe data unless the Magisk installation itself requires it.

## Verified run 2026-12-05

- Hualo Core and Hualo Store built from source, branded and installed.
- Seven apps registered; no unregistered apps.
- Cloud Messaging connected and survived the final registration batch.
- Local bridge delivered a complete C2DM payload.
- Magisk absent; module packaged but not flashed.
- Screen and stay-on settings changed for testing were restored.

See `docs/verification-2026-12-05.md` and `docs/compatibility-matrix.md`.
