#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="${1:?usage: patch-boolean-method.sh <apk> <smali-relative-path> <method-name> [out.apk]}"
SMALI="${2:?missing smali path}"
METHOD="${3:?missing method name}"
OUT="${4:-${APK%.apk}-patched.apk}"
APKTOOL_JAR="${APKTOOL_JAR:?set APKTOOL_JAR to apktool.jar}"
BUILD_TOOLS="${BUILD_TOOLS:-$HOME/Android/Sdk/build-tools/34.0.0}"
KEYSTORE="${HUALO_KEYSTORE:-$HOME/.android/debug.keystore}"
KEY_ALIAS="${HUALO_KEY_ALIAS:-androiddebugkey}"
KEYSTORE_PASS="${HUALO_KEYSTORE_PASS:-android}"
KEY_PASS="${HUALO_KEY_PASS:-android}"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

java -jar "$APKTOOL_JAR" d "$APK" -o "$WORK/decoded" -f
python3 "$ROOT/tools/patch_smali_method.py" "$WORK/decoded/$SMALI" "$METHOD"

python3 - "$WORK/decoded/AndroidManifest.xml" <<'PY'
from pathlib import Path
import sys
path = Path(sys.argv[1])
text = path.read_text()
path.write_text(text.replace('android:extractNativeLibs="false"', 'android:extractNativeLibs="true"'))
PY

java -jar "$APKTOOL_JAR" b "$WORK/decoded" -o "$WORK/patched-unsigned.apk"

"$BUILD_TOOLS/zipalign" -p -f 4 "$WORK/patched-unsigned.apk" "$WORK/patched-aligned.apk"
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$OUT" \
  "$WORK/patched-aligned.apk"

printf 'Patched APK: %s\n' "$OUT"
printf '%s\n' 'Warning: re-signing changes the app certificate unless you own the original signing key.'
