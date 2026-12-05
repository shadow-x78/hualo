#!/usr/bin/env bash
set -euo pipefail

CORE=com.google.android.gms
STORE=com.android.vending
COMPANION=dev.hualo.core

adb shell dumpsys deviceidle whitelist "+$CORE"
adb shell dumpsys deviceidle whitelist "+$STORE"
adb shell dumpsys deviceidle whitelist "+$COMPANION"

adb shell cmd appops set "$CORE" RUN_IN_BACKGROUND allow || true
adb shell cmd appops set "$CORE" RUN_ANY_IN_BACKGROUND allow || true
adb shell cmd appops set "$STORE" RUN_IN_BACKGROUND allow || true
adb shell cmd appops set "$COMPANION" RUN_IN_BACKGROUND allow || true

adb shell am broadcast \
  --include-stopped-packages \
  -a org.microg.gms.gcm.RECONNECT \
  -n "$CORE/org.microg.gms.gcm.TriggerReceiver" || true

printf '%s\n' 'Manual step: enable Auto-start and Manual launch for Hualo Core, Hualo Store and Hualo Bridge in Huawei battery settings.'
