#!/usr/bin/env bash
set -euo pipefail

OUT="${1:-/tmp/hualo-push-apps.txt}"
PKGS=/tmp/hualo-packages.txt

: > "$OUT"
adb shell pm list packages -3 | sed 's/^package://' | tr -d '\r' | sort > "$PKGS"

while IFS= read -r pkg; do
  [ -z "$pkg" ] && continue
  if adb shell dumpsys package "$pkg" </dev/null 2>/dev/null | grep "com.google.android.c2dm.intent.RECEIVE" >/dev/null; then
    printf '%s\n' "$pkg" >> "$OUT"
  fi
done < "$PKGS"

printf 'Packages with a C2DM receive receiver:\n'
cat "$OUT"
