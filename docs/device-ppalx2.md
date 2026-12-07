<div align="center">

# Device notes: Huawei PPA-LX2 - Hualo

[![Core](https://img.shields.io/badge/core-0.3.19-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![License](https://img.shields.io/badge/license-GPL--3.0-dc2626?style=flat-square&logo=gnu)](../LICENSE)
![Android](https://img.shields.io/badge/Android-10%2B-16a34a?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7f52ff?style=flat-square&logo=kotlin)

</div>

---

## Language

<a href="device-ppalx2.md">🇬🇧 English</a> · <a href="../README_AR.md">🇸🇦 العربية</a>

---

## Table of Contents

- [Current clean-room install](#current-clean-room-install)
- [Evidence collected during planning](#evidence-collected-during-planning)
- [Final deployment model](#final-deployment-model)
- [Critical ordering and permission rules](#critical-ordering-and-permission-rules)
- [Install without root](#install-without-root)
- [EMUI specifics](#emui-specifics)
- [Rollback](#rollback)
- [Verified run 2026-12-05](#verified-run-2026-12-05)
- [Clean-room reboot verification 2026-12-07](#clean-room-reboot-verification-2026-12-07)

---

## Current clean-room install

```
./gradlew :cleanroom-core:assembleDebug
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb shell am start -n com.google.android.gms/com.hualo.cleanroom.core.CoreSetupActivity
tools/tune-device.sh
```

Then launch your messaging app and request a token. Hualo Core registers the token, connects MCS and delivers messages. The sections below describe the current clean-room installation.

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
3. Hualo Bridge (`com.hualo.core`)

Core, Store and Bridge are Hualo builds signed with the same key for the relay and update path.

## Critical ordering and permission rules

- Install Hualo Core before launching apps that use FCM.
- Uninstall any previous core with the same package name but a different signature.
- Do not install the prebuilt microG APK and Hualo Core at the same time.
- Apps that already hold a token from a previous core may stay unregistered until their Firebase state is refreshed. Reinstalling the app without clearing user data, or using the app's own notification reset, may be required.
- Hualo Core, Hualo Store and Hualo Bridge share a signing key for the relay and update path.

## Install without root

```
./gradlew :cleanroom-core:assembleDebug :store-stub:assembleDebug :control-app:assembleDebug
adb install -r cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk
adb install -r store-stub/build/outputs/apk/debug/store-stub-debug.apk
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

## EMUI specifics

- Huawei may kill the core's persistent process. The Doze allowlist, background app-op and the 15-minute watchdog are required for reliable push.
- The final run showed the core was killed by `SIGKILL`, disconnected, and recovered after the allowlist and reconnect broadcast.
- Disable battery optimization and enable manual launch/auto-start for all three packages.
- Do not disable HMS Core; it remains the push provider for Huawei-aware apps.
- Keep the stock notification behavior untouched for apps that use HMS.

## Rollback

1. Uninstall Hualo Bridge (`com.hualo.core`).
2. Uninstall Hualo Store and Hualo Core.
3. Remove the Doze allowlist entries if desired.

## Verified run 2026-12-05

- Hualo Core and Hualo Store built from source, branded and installed.
- Seven apps registered; no unregistered apps.
- Cloud Messaging connected and survived the final registration batch.
- Magisk absent; module packaged but not flashed.
- Screen and stay-on settings changed for testing were restored.

See `docs/verification-2026-12-05.md` and `docs/compatibility-matrix.md`.

## Clean-room reboot verification 2026-12-07

- `adb reboot`; the core started its foreground `McsService` without the setup activity being opened.
- The token for `com.hualo.fcmtest` survived the reboot.
- A controlled HTTP v1 notification was accepted and delivered: `HualoCoreDelivery: Delivered 83DCE3B8 to com.hualo.fcmtest`; the app started from the broadcast and posted its notification.
- The renamed core was also installed and launched on the Android 11 `hualo-root` emulator; the foreground MCS service and renamed components were present.