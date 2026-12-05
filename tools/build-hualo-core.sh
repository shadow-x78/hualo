#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION_TAG="v0.3.18.252432"
VERSION_NAME="0.3.18.252432"
ARCHIVE="$ROOT/third_party/gmscore/GmsCore-${VERSION_NAME}.zip"
ARCHIVE_SHA="239c32f2ac7ff66f10aece0cc55efe96c53e795460619dd190e01488faf873f6"
BUILD_ROOT="$ROOT/build/gmscore"
SOURCE_DIR="$BUILD_ROOT/GmsCore-${VERSION_NAME}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BUILD_TOOLS="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
KEYSTORE="${HUALO_KEYSTORE:-$HOME/.android/debug.keystore}"
KEY_ALIAS="${HUALO_KEY_ALIAS:-androiddebugkey}"
KEYSTORE_PASS="${HUALO_KEYSTORE_PASS:-android}"
KEY_PASS="${HUALO_KEY_PASS:-android}"
OUT_CORE="$ROOT/build/hualo-core"
OUT_STORE="$ROOT/build/hualo-store"

if [ ! -f "$ARCHIVE" ]; then
  printf 'Missing source archive: %s\n' "$ARCHIVE" >&2
  exit 1
fi

printf '%s  %s\n' "$ARCHIVE_SHA" "$ARCHIVE" | sha256sum -c -

if [ ! -d "$SOURCE_DIR" ]; then
  mkdir -p "$BUILD_ROOT"
  unzip -q "$ARCHIVE" -d "$BUILD_ROOT"
fi

if [ ! -f "$SOURCE_DIR/.hualo-branded" ]; then
  patch -p1 -d "$SOURCE_DIR" < "$ROOT/third_party/gmscore/hualo-branding.patch"
  python3 "$ROOT/tools/brand-gmscore.py" "$SOURCE_DIR"
  printf 'sdk.dir=%s\n' "$SDK" > "$SOURCE_DIR/local.properties"
  touch "$SOURCE_DIR/.hualo-branded"
fi

if [ "${HUALO_SKIP_BUILD:-0}" != "1" ]; then
  (
    cd "$SOURCE_DIR"
    bash ./gradlew \
      :play-services-core:assembleVtmHuaweiRelease \
      :vending-app:assembleHuaweiRelease \
      --console=plain \
      --no-configuration-cache
  )
fi

mkdir -p "$OUT_CORE" "$OUT_STORE"

CORE_APK="$SOURCE_DIR/play-services-core/build/outputs/apk/vtmHuawei/release/com.google.android.gms-252432036.apk"
STORE_APK="$SOURCE_DIR/vending-app/build/outputs/apk/huawei/release/com.android.vending-84022636.apk"

if [ ! -f "$CORE_APK" ] || [ ! -f "$STORE_APK" ]; then
  printf 'Missing built APK; run without HUALO_SKIP_BUILD=1\n' >&2
  exit 1
fi

if [ ! -f "$KEYSTORE" ] && [ "$KEYSTORE" = "$HOME/.android/debug.keystore" ]; then
  mkdir -p "$HOME/.android"
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -storepass "$KEYSTORE_PASS" \
    -keypass "$KEY_PASS" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Hualo Debug,O=Hualo,C=SA"
fi

cp "$CORE_APK" "$OUT_CORE/hualo-core-unsigned.apk"
cp "$STORE_APK" "$OUT_STORE/hualo-store-unsigned.apk"

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$OUT_CORE/hualo-core.apk" \
  "$OUT_CORE/hualo-core-unsigned.apk"

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$OUT_STORE/hualo-store.apk" \
  "$OUT_STORE/hualo-store-unsigned.apk"

printf 'Built:\n  %s\n  %s\n' "$OUT_CORE/hualo-core.apk" "$OUT_STORE/hualo-store.apk"
