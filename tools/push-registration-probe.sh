#!/usr/bin/env bash
set -euo pipefail

PACKAGES=(
  com.microsoft.teams
  com.zhiliaoapp.musically
  org.telegram.gold
  com.github.android
  com.cisco.im
  com.adobe.reader
  com.dubox.drive
  com.brave.browser
  com.microsoft.skydrive
)

adb logcat -c

for pkg in "${PACKAGES[@]}"; do
  adb shell am force-stop "$pkg" </dev/null >/dev/null 2>&1 || true
  adb shell monkey -p "$pkg" -c android.intent.category.LAUNCHER 1 </dev/null >/dev/null 2>&1 || true
  sleep 3
done

adb logcat -d > /tmp/hualo-logcat.txt

printf 'Launched and logged:\n'
printf '%s\n' "${PACKAGES[@]}"
printf 'Log file: /tmp/hualo-logcat.txt\n'
