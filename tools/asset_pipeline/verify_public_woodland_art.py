#!/usr/bin/env python3
"""Verify the public candidate's exact selected art against generated source bytes."""
import hashlib
import sys
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "app/src/debug/assets"
ALLOWED = {
    "ws35/spines/woodland.png",
    "ws35/spines/tobacco.png",
    "ws35/spines/auburn.png",
    "ws35/spines/slate.png",
    "ws36/covers/woodland.png",
    "ws16as/shell/top_crown.png",
    "ws16as/shell/left_pilaster.png",
    "ws16as/shell/recessed_backboard.png",
    "ws16as/shell/right_pilaster.png",
    "ws16as/shell/bottom_base.png",
    "ws16bi/shelf.png",
    "ws16bs/home-parchment-wash-v1.png",
}

def verify(apk_path):
    with ZipFile(apk_path) as apk:
        actual = {n.removeprefix("assets/") for n in apk.namelist()
                  if n.startswith("assets/ws") and not n.endswith("/")}
        assert actual == ALLOWED, (sorted(ALLOWED - actual), sorted(actual - ALLOWED))
        for name in sorted(ALLOWED):
            source = (SOURCE / name).read_bytes()
            packaged = apk.read("assets/" + name)
            assert packaged == source, name
            print(hashlib.sha256(packaged).hexdigest(), name)
        dex = b"".join(apk.read(n) for n in apk.namelist() if n.endswith(".dex"))
        assert b"en-woodland-v1" in dex
        for pack in ("en-cozy-mixed-v1", "en-space-v1", "en-garden-v1", "en-everyday-v1"):
            assert pack.encode() not in dex, pack
    print("PASS: exact public Woodland art allowlist and vocabulary isolation")

if __name__ == "__main__":
    verify(sys.argv[1])
