#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="0.1.0-poc"
MODULE_ID="hualo_gms_bridge"
BUILD_DIR="$ROOT/build/magisk/$MODULE_ID"
ZIP_PATH="$ROOT/build/${MODULE_ID}-v${VERSION}.zip"

"$ROOT/gradlew" --console=plain :cleanroom-core:assembleDebug :control-app:assembleDebug

rm -rf "$BUILD_DIR"
mkdir -p \
  "$BUILD_DIR/system/app/HualoCore" \
  "$BUILD_DIR/system/app/HualoBridge"

cp "$ROOT/system-module/module.prop" "$BUILD_DIR/module.prop"
cp "$ROOT/system-module/customize.sh" "$BUILD_DIR/customize.sh"
cp "$ROOT/system-module/post-fs-data.sh" "$BUILD_DIR/post-fs-data.sh"
cp "$ROOT/system-module/service.sh" "$BUILD_DIR/service.sh"
cp "$ROOT/system-module/uninstall.sh" "$BUILD_DIR/uninstall.sh"
cp "$ROOT/third_party/cleanroom/NOTICE.txt" "$BUILD_DIR/NOTICE-HualoCore.txt"

cp "$ROOT/cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk" \
  "$BUILD_DIR/system/app/HualoCore/HualoCore.apk"
cp "$ROOT/control-app/build/outputs/apk/debug/control-app-debug.apk" \
  "$BUILD_DIR/system/app/HualoBridge/HualoBridge.apk"

chmod 0755 "$BUILD_DIR"/*.sh

rm -f "$ZIP_PATH"
(
  cd "$BUILD_DIR"
  zip -qr "$ZIP_PATH" .
)

printf 'Created %s\n' "$ZIP_PATH"
