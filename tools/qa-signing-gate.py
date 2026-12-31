#!/usr/bin/env python3
"""Fail-closed, offline-testable release gate for the isolated Mika QA APK."""
import argparse
import os
import re
import sys
from pathlib import Path

PACKAGE = "com.wangzan101.mika.argus.pl.qa"
MIN_BASELINE = 100  # dbf0008 on S23
MAX_VERSION = 2_100_000_000  # Android/Play upper bound
# The known ephemeral Android Debug certificate used by dbf0008.
BLOCKED_DEBUG_CERT = "be732a4c2acc621e9aa9d345be869bb0f11d08216fee55400844f8fa4227b574"
REQUIRED_SECRETS = (
    "MIKA_QA_KEYSTORE_B64",
    "MIKA_QA_STORE_PASSWORD",
    "MIKA_QA_KEY_PASSWORD",
    "MIKA_QA_KEY_ALIAS",
)


def fingerprint(value):
    value = value.strip().replace(":", "").lower()
    if not re.fullmatch(r"[a-f0-9]{64}", value):
        raise ValueError("Missing or malformed expected QA certificate SHA-256")
    return value


def version(value):
    if not re.fullmatch(r"[1-9][0-9]{0,9}", value):
        raise ValueError("Missing or invalid QA version code")
    result = int(value)
    if result > MAX_VERSION:
        raise ValueError("QA version code exceeds Android limit")
    return result


def check_config(env, require_secrets):
    expected = fingerprint(env.get("MIKA_QA_EXPECTED_CERT_SHA256", ""))
    if expected == BLOCKED_DEBUG_CERT:
        raise ValueError("The previous ephemeral Android Debug certificate is not a QA release signer")
    previous = version(env.get("MIKA_QA_LAST_VERSION_CODE", ""))
    requested = version(env.get("MIKA_QA_VERSION_CODE", ""))
    if previous < MIN_BASELINE or requested <= previous:
        raise ValueError("QA version must exceed the protected last-issued version (baseline 100)")
    if require_secrets:
        missing = [key for key in REQUIRED_SECRETS if not env.get(key, "").strip()]
        if missing:
            raise ValueError("Missing QA signing configuration: " + ", ".join(missing))
    return expected, requested


def verify(env, signer_output, badging_output):
    expected, requested = check_config(env, require_secrets=False)
    signers = re.findall(r"^Signer #([0-9]+) certificate SHA-256 digest:\s*([^\s]+)\s*$",
                         signer_output, flags=re.MULTILINE)
    subjects = re.findall(r"^Signer #([0-9]+) certificate DN:[ \t]*([^\r\n]+)$",
                          signer_output, flags=re.MULTILINE)
    if len(signers) != 1 or fingerprint(signers[0][1]) != expected:
        raise ValueError("QA APK signer does not match the protected expected certificate")
    if len(subjects) != 1 or subjects[0][0] != signers[0][0] or not subjects[0][1].strip():
        raise ValueError("QA APK signer subject missing or ambiguous")
    # Standard debug keystores have CN=Android Debug, regardless of fingerprint.
    subject = subjects[0][1].strip().replace("\\ ", " ")
    if re.search(r'(?:^|[,;+])\s*CN\s*=\s*"?Android\s+Debug"?\s*(?:$|[,;+])',
                 subject, flags=re.IGNORECASE):
        raise ValueError("Android Debug signer is prohibited for QA releases")
    packages = re.findall(r"^package: name='([^']+)' versionCode='([^']+)'",
                          badging_output, flags=re.MULTILINE)
    if len(packages) != 1 or packages[0] != (PACKAGE, str(requested)):
        raise ValueError("QA APK package or version differs from the requested QA release")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("preflight")
    v = sub.add_parser("verify")
    v.add_argument("signer_output", type=Path)
    v.add_argument("badging_output", type=Path)
    args = parser.parse_args()
    try:
        if args.command == "preflight":
            check_config(os.environ, require_secrets=True)
        else:
            verify(os.environ, args.signer_output.read_text(), args.badging_output.read_text())
    except (ValueError, OSError) as exc:
        # Never print secret values. OSError may include a non-secret report path.
        print(f"QA release STOP: {exc}", file=sys.stderr)
        return 1
    print("QA release gate PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
