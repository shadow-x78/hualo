#!/usr/bin/env python3
import argparse
import subprocess


def adb(serial, args):
    command = ["adb"]
    if serial:
        command += ["-s", serial]
    command += args
    return subprocess.run(
        command,
        stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL,
        text=True,
        timeout=30
    )


def packages(serial):
    result = adb(serial, ["shell", "pm", "list", "packages", "-3"])
    return sorted(
        line.removeprefix("package:").strip()
        for line in result.stdout.splitlines()
        if line.startswith("package:")
    )


def classify(serial, package):
    dump = adb(serial, ["shell", "dumpsys", "package", package]).stdout
    fcm = "com.google.android.c2dm.intent.RECEIVE" in dump
    firebase = "com.google.firebase.MESSAGING_EVENT" in dump
    hms = any(marker in dump for marker in (
        "com.huawei.hms.push",
        "com.huawei.android.pushagent",
        "com.huawei.hms"
    ))
    play_games = any(marker in dump for marker in (
        "com.google.android.gms.games",
        "PlayGames"
    ))
    integrity = any(marker in dump for marker in (
        "com.google.android.play.core.integrity",
        "com.google.android.gms.safetynet",
        "SafetyNet",
        "PlayIntegrity"
    ))
    if hms:
        route = "HMS native"
    elif fcm or firebase:
        route = "Hualo FCM"
        if play_games:
            route += " + Play Games gate"
        if integrity:
            route += " + integrity gate"
    else:
        route = "app push / no Google FCM"
    return fcm, hms, play_games, integrity, route


def main():
    parser = argparse.ArgumentParser(description="Classify installed app push paths")
    parser.add_argument("--serial", default="")
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()
    rows = []
    for package in packages(args.serial):
        fcm, hms, games, integrity, route = classify(args.serial, package)
        rows.append({
            "package": package,
            "fcm": fcm,
            "hms": hms,
            "play_games": games,
            "integrity": integrity,
            "route": route
        })
    if args.json:
        import json
        print(json.dumps(rows, indent=2))
        return
    print(f"{'package':45} {'fcm':4} {'hms':4} {'games':6} {'integrity':9} route")
    for row in rows:
        print(
            f"{row['package']:45} "
            f"{str(row['fcm']):4} {str(row['hms']):4} "
            f"{str(row['play_games']):6} {str(row['integrity']):9} {row['route']}"
        )


if __name__ == "__main__":
    main()
