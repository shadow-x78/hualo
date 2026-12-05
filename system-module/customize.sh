#!/system/bin/sh

ui_print "- Hualo Cleanroom GMS/FCM (PoC)"
ui_print "- Baseline: Huawei PPA-LX2 / Android 10 / EMUI 10.1"

if [ "${API:-0}" -lt 29 ]; then
  abort "! Android 10 (API 29) or newer is required"
fi

for apk in \
  "$MODPATH/system/app/HualoCore/HualoCore.apk" \
  "$MODPATH/system/app/HualoBridge/HualoBridge.apk"; do
  if [ ! -f "$apk" ]; then
    abort "! Missing $apk; run tools/package-magisk-module.sh"
  fi
done

set_perm_recursive "$MODPATH/system/app" 0 0 0755 0644

ui_print "- Hualo Core and Hualo Bridge installed"
ui_print "- Reboot, then open Hualo Core once"
