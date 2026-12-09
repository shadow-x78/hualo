<div align="center">

# Google Maps on Hualo Core - analysis

[![Core](https://img.shields.io/badge/core-0.9.0-2563eb?style=flat-square&logo=semver)](../CHANGELOG.md)
[![Device](https://img.shields.io/badge/device-PPA--LX2-16a34a?style=flat-square&logo=android)](device-ppalx2.md)
[![Status](https://img.shields.io/badge/status-unsupported-dc2626?style=flat-square&logo=googlemaps)](#recommendation)

</div>

---

## Symptom

Google Maps (`com.google.android.apps.maps`, 26.49.00.1032234246, installed from Aurora
Store) opens on the PPA-LX2, the search and bottom sheets render, but the map canvas
stays blank. The app does not treat Hualo Core as Google Play services.

Test context:

| Item | Value |
|---|---|
| Device | Huawei PPA-LX2, Android 10 / API 29 |
| Hualo Core | 0.9.0 (`252432048`) |
| Hualo Core signer | `CN=Hualo, OU=Hualo, O=Hualo` |
| Google Maps | 26.49.00.1032234246 (`1068916962`) |
| Maps installer | `com.aurora.store` |
| Result | Maps UI loads, map tiles do not; repeated GServices provider errors |

## Evidence

### 1. Maps queries a provider Hualo does not expose

`adb logcat` from the Maps process repeats:

```text
E/ActivityThread: Failed to find provider info for com.google.settings
```

`adb shell dumpsys activity providers` shows only the Hualo diagnostics and AndroidX
startup providers under `com.google.android.gms`. There is no `com.google.settings`
authority.

The Maps manifest requests:

```text
com.google.android.providers.gsf.permission.READ_GSERVICES
```

`com.google.settings` is the GServices provider that ships inside real Google Play
services. Hualo Core does not implement GServices.

### 2. Maps can use FCM, but not the Maps API

Hualo Core logs `HualoCoreLegacy: resolved messenger package com.google.android.apps.maps`:
the FCM/C2DM side of Hualo registers Maps like any other Firebase app. That is why the app
can start and receive push; it does not provide map rendering.

Hualo Core's manifest exposes the C2DM/register receivers, the diagnostics provider and
MCS. It does **not** expose:

- `com.google.settings` / GServices;
- `com.google.android.gms.maps` / the Maps SDK service and its Dynamite module;
- `GoogleApiAvailability`/service-availability APIs;
- Google auth, Play Integrity or the Google-signed trust chain.

### 3. Signature boundary

`apksigner verify --print-certs` reports the Hualo certificate:

```text
CN=Hualo, OU=Hualo, O=Hualo
SHA-256: 24e1c60ac70d2c62cc32719c9f5928d552ac53f8b75da8802fc8226d2f69d374
```

Real Google Play services are signed by Google, and Maps performs Play Services signature
checks. Hualo deliberately does not spoof that signature. This is the same boundary that
affects Cisco and other signature-enforcing apps in
[`signature-apps.md`](signature-apps.md); it is cryptographic, not a missing toggle.

### 4. Maps 26.x is particularly demanding

Even microG, which implements a much larger GMS surface than Hualo, needed a specific
GmsCore update for Maps 26.13+ and has open reports of blank maps when signature spoofing
is not granted:

- [microG GmsCore #3375 - Maps not working after 26.13](https://github.com/microg/GmsCore/issues/3375)
- [microG GmsCore #2378 - Maps asks to update Play services](https://github.com/microg/GmsCore/issues/2378)
- [Sailfish OS - Google Maps blank map](https://forum.sailfishos.org/t/google-maps-shows-a-blank-map/17958)

Hualo is intentionally narrower than microG: it implements the FCM/C2DM path needed for
push notifications, without signature spoofing, Play Integrity or the Maps SDK.

## Root cause

1. **Package identity is not API compatibility.** Installing a package named
   `com.google.android.gms` gives apps a package to bind to; it does not implement every
   Google Play services API. Hualo implements the FCM/C2DM subset.
2. **GServices is missing.** The concrete local failure is the absent
   `com.google.settings` provider.
3. **The Maps SDK is proprietary.** Google Maps expects the Play Services Maps service,
   its native/Dynamite payload and Google-signed trust. None of that is in Hualo.
4. **The signature is not Google's.** Maps can reject the GMS package when it verifies
   the signer; Hualo does not forge Google's certificate or Play Integrity verdicts.

Adding a stub `com.google.settings` provider would silence the provider error. It would
not make map tiles render, and it would make apps believe a fuller GMS is present than is
true. That is not a safe or honest fix, and it is out of Hualo's no-spoof scope.

## Recommendation

- Use **Google Maps in a browser** (`https://maps.google.com`) on the PPA-LX2; it does
  not depend on the GMS package.
- Use a Huawei-native map app (Petal Maps) or another navigation app (HERE WeGo, Waze)
  when an installed native app is required.
- Run the native Google Maps app on a real GMS device. If its notifications are needed on
  the Huawei, pair the GMS device with Hualo Relay; the relay forwards notifications, not
  map rendering.
- Do not install microG/ReVanced GMS as a second `com.google.android.gms` package next to
  Hualo Core. Two packages with the same GMS name have conflicting signatures and
  identities, and neither one is Google-signed.
- If full Play Services (Maps, Sign-In, Billing, Play Integrity) is a requirement, that is
  a different product scope requiring Google-signed GMS or system-level privileges, not
  the no-root Hualo Core.

## What still works

Hualo's supported path is unchanged: Firebase apps that do not verify the Google
signature register and receive FCM through Hualo Core; the Relay and Notification Center
work independently of Maps. See [`compatibility-matrix.md`](compatibility-matrix.md) for
the supported surface.
