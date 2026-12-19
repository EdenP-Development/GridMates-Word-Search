"""Check the Word Search APK contains the exact shared startup artwork."""

import hashlib
import sys
from zipfile import ZipFile


EXPECTED = {
    "spudacus.png": "74773dbda822161f73a639f959e8bce5c6e0b333a94ebeb8ee27f620d4995d25",
    "gridmates.png": "eef6d631cac0b9523f7e0dbebac229f9a2458d36fe2e73e111d251704d9ff292",
}


def verify(path):
    with ZipFile(path) as apk:
        for filename, expected in EXPECTED.items():
            entry = f"assets/branding/startup/v1/{filename}"
            if apk.namelist().count(entry) != 1:
                raise SystemExit(f"{path}: expected one {entry}")
            actual = hashlib.sha256(apk.read(entry)).hexdigest()
            if actual != expected:
                raise SystemExit(f"{path}: {entry} SHA-256 differs from the hub version")
            print(f"{actual}  {entry}")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: verify_startup_branding_apk.py APK")
    verify(sys.argv[1])
