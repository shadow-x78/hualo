#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

"$ROOT/gradlew" --console=plain \
  :cleanroom-core:assembleDebug \
  :store-stub:assembleDebug \
  :fcm-test-app:assembleDebug \
  :control-app:assembleDebug

adb install -r "$ROOT/cleanroom-core/build/outputs/apk/debug/cleanroom-core-debug.apk"
adb shell am start -n com.google.android.gms/dev.hualo.cleanroom.core.CoreSetupActivity
adb install -r "$ROOT/store-stub/build/outputs/apk/debug/store-stub-debug.apk" || true
adb install -r "$ROOT/fcm-test-app/build/outputs/apk/debug/fcm-test-app-debug.apk" || true
adb install -r "$ROOT/control-app/build/outputs/apk/debug/control-app-debug.apk" || true

bash "$ROOT/tools/tune-device.sh"

printf '%s\n' 'Open Hualo Core once, disable battery optimization, then launch the FCM apps.'
