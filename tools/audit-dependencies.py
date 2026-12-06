#!/usr/bin/env python3
import argparse
import json
import re
import subprocess
import sys
import urllib.error
import urllib.request

DEFAULT_MODULES = [
    "cleanroom-core",
    "control-app",
    "fcm-test-app",
    "relay-sender",
    "security-probe-app",
    "store-stub",
    "test-app",
    "cleanroom-fcm",
]
LINE = re.compile(r"[+\\|]\-+ ([\w.\-]+):([\w.\-]+):([^\s()]+)(?: -> ([^\s()]+))?")


def resolved(module: str) -> dict[str, str]:
    for configuration in ("debugRuntimeClasspath", "runtimeClasspath"):
        result = subprocess.run(
            ["./gradlew", f":{module}:dependencies", "--configuration", configuration, "--console=plain"],
            capture_output=True,
            text=True,
        )
        if result.returncode == 0:
            break
    else:
        print(f"{module}: no resolvable runtime configuration", file=sys.stderr)
        return {}

    found: dict[str, str] = {}
    for line in result.stdout.splitlines():
        match = LINE.search(line)
        if not match:
            continue
        group, artifact, version, resolved_version = match.groups()
        found[f"{group}:{artifact}"] = resolved_version or version
    return found


def scan(coordinates: dict[str, str]) -> list[dict]:
    names = sorted(coordinates)
    queries = [
        {"package": {"ecosystem": "Maven", "name": name}, "version": coordinates[name]}
        for name in names
    ]
    request = urllib.request.Request(
        "https://api.osv.dev/v1/querybatch",
        data=json.dumps({"queries": queries}).encode(),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=45) as response:
        payload = json.load(response)

    findings = []
    for name, result in zip(names, payload.get("results", [])):
        for vulnerability in result.get("vulns", []) or []:
            findings.append(
                {
                    "package": name,
                    "version": coordinates[name],
                    "id": vulnerability.get("id", "?"),
                    "summary": vulnerability.get("summary", ""),
                }
            )
    return findings


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("modules", nargs="*", default=DEFAULT_MODULES)
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    coordinates: dict[str, str] = {}
    for module in args.modules:
        coordinates.update(resolved(module))
    print(f"resolved Maven coordinates: {len(coordinates)}", file=sys.stderr)

    try:
        findings = scan(coordinates)
    except (urllib.error.URLError, TimeoutError) as error:
        print(f"OSV query failed: {error}", file=sys.stderr)
        sys.exit(2)

    if args.json:
        print(json.dumps(findings, indent=2))
        return
    if not findings:
        print("OSV: no known vulnerabilities in the resolved Maven set")
        return
    for finding in findings:
        print(f"{finding['id']} {finding['package']}:{finding['version']} {finding['summary']}")


if __name__ == "__main__":
    main()
