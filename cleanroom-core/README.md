# cleanroom-core

The Android GMS/FCM core built on `cleanroom-fcm`. Package: `com.google.android.gms`.

Implemented:

- `com.google.iid.TOKEN_REQUEST` receiver.
- Legacy `com.google.android.c2dm.intent.REGISTER` / `UNREGISTER` Messenger service.
- Check-in with encrypted identity storage.
- Firebase Installations auth token forwarding from the requesting app.
- `register3` token acquisition.
- MCS TLS connection, heartbeat and reconnect.
- C2DM delivery to the requesting app.
- Boot receiver, foreground service and setup launcher.

Verified on the PPA-LX2 with a real Firebase 24 client: token acquisition, FCM HTTP v1 data message and notification.

Not yet implemented:

- Firebase 26's `com.google.android.gms.cloudmessaging.service.START` / `ICloudMessagingService` binder.
- Play Store package behavior.
- Signature-enforcement bypasses (not supported).

Build:

```
./gradlew :cleanroom-core:assembleDebug
```

APK: `cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk`.

Install it before the apps that need FCM, then open the Hualo Core launcher once so Android does not keep it in the stopped state.
