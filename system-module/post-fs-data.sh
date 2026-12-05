#!/system/bin/sh

MODDIR=${0%/*}

mkdir -p /data/local/tmp/hualo 2>/dev/null
printf '%s module=%s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$MODDIR" >> /data/local/tmp/hualo/boot.log 2>/dev/null
