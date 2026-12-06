#!/usr/bin/env python3
"""Send one FCM HTTP v1 test message with Hualo's own service account.

Usage:
  tools/send-fcm-test-push.py --token <registration-token> [--title T] [--body B] [--data-only]

Credentials default to ~/.config/hualo/credentials/service-account.json and can be
overridden with HUALO_SERVICE_ACCOUNT. The target token must belong to the same
Firebase project as the service account; tokens issued for another project's sender
id are rejected by Google with SENDER_ID_MISMATCH.
"""

import argparse
import base64
import json
import os
import time
from pathlib import Path

import requests
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding

DEFAULT_CREDENTIALS = Path.home() / ".config/hualo/credentials/service-account.json"
SCOPE = "https://www.googleapis.com/auth/firebase.messaging"


def b64(data: bytes) -> bytes:
    return base64.urlsafe_b64encode(data).rstrip(b"=")


def access_token(credentials: dict) -> str:
    now = int(time.time())
    header = {"alg": "RS256", "typ": "JWT"}
    claims = {
        "iss": credentials["client_email"],
        "scope": SCOPE,
        "aud": "https://oauth2.googleapis.com/token",
        "iat": now,
        "exp": now + 3600,
    }
    signing_input = (
        b64(json.dumps(header, separators=(",", ":")).encode())
        + b"."
        + b64(json.dumps(claims, separators=(",", ":")).encode())
    )
    key = serialization.load_pem_private_key(credentials["private_key"].encode(), password=None)
    signature = key.sign(signing_input, padding.PKCS1v15(), hashes.SHA256())
    assertion = (signing_input + b"." + b64(signature)).decode()
    response = requests.post(
        "https://oauth2.googleapis.com/token",
        data={
            "grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer",
            "assertion": assertion,
        },
        timeout=30,
    )
    response.raise_for_status()
    return response.json()["access_token"]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--token", required=True)
    parser.add_argument("--title", default="Hualo test")
    parser.add_argument("--body", default="delivery test")
    parser.add_argument("--data-only", action="store_true")
    parser.add_argument("--credentials", default=os.environ.get("HUALO_SERVICE_ACCOUNT", str(DEFAULT_CREDENTIALS)))
    parser.add_argument("--priority", default="high")
    args = parser.parse_args()

    credentials = json.loads(Path(args.credentials).read_text())
    message = {
        "token": args.token,
        "data": {"hualo_test": "1", "title": args.title, "body": args.body},
        "android": {"priority": args.priority},
    }
    if not args.data_only:
        message["notification"] = {"title": args.title, "body": args.body}

    response = requests.post(
        f"https://fcm.googleapis.com/v1/projects/{credentials['project_id']}/messages:send",
        headers={"Authorization": f"Bearer {access_token(credentials)}"},
        json={"message": message},
        timeout=30,
    )
    print(response.status_code, response.text[:400])


if __name__ == "__main__":
    main()
