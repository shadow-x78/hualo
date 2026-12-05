# Per-app signature-check patch

## Why this exists

A normal app cannot change how Android or another app verifies the Google Play Services signing certificate. On a device without root or system modification, the only lightweight way to run an app that enforces that certificate is to patch the app's own check.

This is a per-app operation. It is not a universal core feature and it is not a Play Integrity/SafetyNet bypass.

## Verified proof

The test app was changed only for this experiment to simulate a Google signature check: it compared the installed `com.google.android.gms` signer to an expected value and refused to request a token when it did not match.

Before the patch:

```
GMS signature rejected (simulated Google check)
Token: not requested
```

The APK was decompiled, the boolean check method was changed to return `true`, rebuilt, aligned, and signed with the same debug certificate. The app accepted the core, requested a token, received a message and displayed it:

```
Firebase: token acquired
Token: acquired (length 142)
Last message: Hualo Core message
Delivered by the clean-room core
5406F9FE
```

Evidence: `docs/evidence/signature-patch.png`.

The APK's signing certificate did not change because the original app was built with the same debug key. For an app signed by a third-party key, re-signing will change its certificate.

## Tool

```
APKTOOL_JAR=/path/to/apktool.jar \
tools/patch-boolean-method.sh app.apk smali_classes3/dev/example/Check.smali isTrusted
```

The tool:

1. decompiles the APK with apktool;
2. replaces the named boolean method with `return true`;
3. enables native-library extraction when the rebuild needs it;
4. rebuilds, page-aligns and signs the APK.

`APKTOOL_JAR`, `BUILD_TOOLS` and the signing keystore can be set through environment variables. The default signing key is the Android debug key.

## Caveats

- The target method must be identifiable. Obfuscated apps may need manual analysis.
- Re-signing a third-party app changes its certificate. Server-side signature checks, account login or licence checks may reject it.
- Updating an installed app with a different signing certificate requires uninstalling it, which can delete app data.
- Firebase registration uses the new certificate; the Firebase project may need to accept it.
- Do not use this to bypass Play Integrity, SafetyNet, paid content or licence enforcement.
- This method does not make a universal GMS replacement possible; it removes one local check in one app.
