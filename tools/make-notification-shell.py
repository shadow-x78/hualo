#!/usr/bin/env python3
import argparse
import os
import re
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODULE = ROOT / "notification-shell"
ICON = MODULE / "src/main/res/mipmap-xxxhdpi/shell_icon.png"


def run(args, cwd=None):
    return subprocess.run(args, cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)


def aapt_path(explicit):
    if explicit:
        return explicit
    sdk = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    if not sdk:
        sdk = str(Path.home() / "Android/Sdk")
    versions = sorted((Path(sdk) / "build-tools").glob("*/aapt"), reverse=True)
    if not versions:
        raise SystemExit("aapt not found")
    return str(versions[0])


def badging(aapt, apk):
    result = run([aapt, "dump", "badging", str(apk)])
    if result.returncode != 0:
        raise SystemExit(result.stderr or "aapt failed")
    package = re.search(r"package: name='([^']+)'", result.stdout)
    label = re.search(r"application-label:'([^']*)'", result.stdout)
    if not package:
        raise SystemExit("package name not found")
    icon = re.search(r"application: label='[^']*' icon='([^']+)'", result.stdout)
    return package.group(1), label.group(1) if label else package.group(1), icon.group(1) if icon else ""


def extract_icon(apk, icon_path):
    if not icon_path.endswith(".png"):
        return None
    with zipfile.ZipFile(apk) as archive:
        with archive.open(icon_path) as source:
            data = source.read()
    target = Path(tempfile.mkstemp(suffix=".png")[1])
    target.write_bytes(data)
    return target


def main():
    parser = argparse.ArgumentParser(description="Build a notification shell for an app package")
    parser.add_argument("apk")
    parser.add_argument("--serial", default="")
    parser.add_argument("--install", action="store_true")
    parser.add_argument("--aapt", default="")
    parser.add_argument("--label", default="")
    args = parser.parse_args()

    apk = Path(args.apk).resolve()
    package, label, icon_path = badging(aapt_path(args.aapt), apk)
    label = args.label or label
    if args.serial:
        installed = run(["adb", "-s", args.serial, "shell", "pm", "path", package])
        if installed.stdout.strip():
            raise SystemExit(f"{package} is already installed on the device")
    icon = extract_icon(apk, icon_path)
    backup = None
    if icon:
        backup = Path(tempfile.mkstemp(suffix=".png")[1])
        shutil.copy2(ICON, backup)
        shutil.copy2(icon, ICON)
    try:
        build = run([
            str(ROOT / "gradlew"), ":notification-shell:assembleDebug",
            f"-PshellPackage={package}", f"-PshellLabel={label}",
            "--rerun-tasks", "--console=plain"
        ], cwd=ROOT)
        if build.returncode != 0:
            raise SystemExit(build.stdout + build.stderr)
    finally:
        if backup:
            shutil.copy2(backup, ICON)
            backup.unlink()
            icon.unlink()

    built = MODULE / "build/outputs/apk/debug/notification-shell-debug.apk"
    if not built.exists():
        raise SystemExit("shell APK not found")
    print(f"package={package}")
    print(f"label={label}")
    print(f"apk={built}")
    if args.install:
        if not args.serial:
            raise SystemExit("--serial is required with --install")
        installed = run(["adb", "-s", args.serial, "install", "-r", str(built)])
        print(installed.stdout.strip())
        if installed.returncode != 0:
            raise SystemExit(installed.stderr.strip())


if __name__ == "__main__":
    main()
