#!/system/bin/sh

MODDIR=${0%/*}

while [ "$(getprop sys.boot_completed)" != "1" ]; do
  sleep 5
done

for pkg in com.google.android.gms dev.hualo.core; do
  dumpsys deviceidle whitelist "+$pkg" >/dev/null 2>&1 || true
  cmd appops set "$pkg" RUN_IN_BACKGROUND allow 2>/dev/null || true
done

am start -n com.google.android.gms/dev.hualo.cleanroom.core.CoreSetupActivity >/dev/null 2>&1 || true

printf '%s configured Hualo cleanroom core\n' "$(date '+%Y-%m-%d %H:%M:%S')" >> /data/local/tmp/hualo/boot.log 2>/dev/null
