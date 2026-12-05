#!/usr/bin/env python3
import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1])
core_res = root / "play-services-core" / "src" / "main" / "res"
store_res = root / "vending-app" / "src" / "main" / "res"

core_names = {
    "gms_app_name": "Hualo Core",
    "limited_services_app_name": "Hualo Limited Services",
    "gms_settings_name": "Hualo Settings",
    "gms_settings_summary": "Configure the Hualo GMS/FCM core.",
    "pref_about_title": "About Hualo Core",
    "self_check_pkg_gms": "Hualo Core",
}

core_pattern = re.compile(
    r'(<string name="(' + "|".join(map(re.escape, core_names)) + r')">).*?(</string>)'
)


def patch_core(path: pathlib.Path) -> None:
    text = path.read_text()

    def replace(match: re.Match) -> str:
        return match.group(1) + core_names[match.group(2)] + match.group(3)

    updated = core_pattern.sub(replace, text)
    if updated != text:
        path.write_text(updated)


def patch_store(path: pathlib.Path) -> None:
    text = path.read_text()
    updated = re.sub(
        r'(<string name="app_name">).*?(</string>)',
        r"\1Hualo Store\2",
        text,
    )
    if updated != text:
        path.write_text(updated)


for strings in core_res.glob("values*/strings.xml"):
    patch_core(strings)

for strings in store_res.glob("values*/strings.xml"):
    patch_store(strings)

print("Branded core and store resources")
