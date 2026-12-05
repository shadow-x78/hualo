# Magisk module

The module installs the clean-room suite through Magisk's system overlay:

- `system/app/HualoCore/HualoCore.apk`: the clean-room GMS/FCM engine (`com.google.android.gms`), built from `cleanroom-core`. No microG code is included.
- `system/app/HualoBridge/HualoBridge.apk`: the native status, battery and local-bridge companion.

Build:

```
tools/package-magisk-module.sh
```

The module is written to `build/hualo_gms_bridge-v0.1.0-poc.zip`.

Install:

1. Back up the device and confirm that Magisk is working.
2. Flash the zip and reboot.
3. Open Hualo Core once (the setup launcher) so Android does not keep it in the stopped state.
4. Disable battery optimization and enable auto-start for Hualo Core and Hualo Bridge.
5. Install or launch Firebase apps. Apps using the legacy GMS registration path can request tokens from Hualo Core.

Rollback:

- Remove the module in Magisk and reboot, or delete `/data/adb/modules/hualo_gms_bridge` in Magisk safe mode or recovery.
- The module does not modify the system partition, SELinux policy, or the Huawei framework.

The build is debug-signed. Replace the key before public distribution.
