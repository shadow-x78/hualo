# Notification shell

## Why

Android attributes a notification to the package that posted it. A relay therefore shows Hualo Bridge in the notification header even when it copies the original title, icon and channel.

A notification shell takes a different route. It is a small APK that owns the **original package name** on the Huawei phone and posts the relayed notification itself. Android then displays the package's label and icon, so the notification header is the original app's identity. The original app stays on the GMS device; the shell only owns the package slot on the Huawei side.

This is not the original app. It has no original signature, no original data and no Play Integrity. It exists only to make notifications look and belong to the original package.

## Generate a shell

Pull the original APK from the GMS device, then build and install the shell on the Huawei phone:

```
adb -s <gms-serial> pull /path/to/app.apk app.apk
python3 tools/make-notification-shell.py app.apk --serial <huawei-serial> --install
```

The generator reads the package name and label with `aapt`, builds `notification-shell` with that application ID and label, and signs it with the Hualo debug key. If the package is already installed on the Huawei phone, the generator refuses to continue.

Open the shell once after installation. On Android 13+, grant notification permission. The shell is a lightweight launcher activity plus a broadcast receiver.

## Routing

Hualo Bridge looks for a `dev.hualo.shell.POST` receiver in the original package. If it finds the shell, Bridge sends the notification metadata and icons to the shell instead of posting as Bridge. The shell creates the channel and posts the notification under the original package name.

If no shell receiver exists, Bridge keeps the normal fallback and posts the notification itself, with the original content and icon but Bridge attribution.

## Limits

- The original app must not be installed on the Huawei phone; Android allows only one package with a given name per user. If it is installed, use the app itself or a work profile.
- The shell signs with the Hualo debug key, not the original key. Signature-checking components will see a different signer.
- The shell cannot run the original app, open its private data or pass Play Integrity.
- The shell only has the label and icon copied from the APK; the notification's small icon is also carried through the relay.
- The shell must be opened once after installation so it is not in Android's stopped state and can receive Bridge broadcasts.
- The shell receiver is protected by a signature permission; build Bridge and every shell with the same signing key. Debug builds share the Hualo debug key.
- Uninstall the shell before installing the real app:

```
adb -s <huawei-serial> uninstall <original.package>
```

## Files

- `notification-shell`: shell APK template; application ID and label are build properties.
- `tools/make-notification-shell.py`: extracts package/label, builds, optionally installs.
- `control-app` `RelayService.sendToShell`: routes to the shell when its receiver is present.
