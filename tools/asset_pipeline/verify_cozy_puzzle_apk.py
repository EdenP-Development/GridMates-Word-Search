"""Verify the opt-in offline soundtrack and its absence in ordinary APKs."""

import argparse
from hashlib import sha256
from pathlib import Path
from zipfile import ZIP_STORED, ZipFile


ASSETS = "assets/audio/cozy-puzzle/v0.1/"
MANIFEST = Path(__file__).resolve().parents[2] / "design/audio/cozy-puzzle-v0.1.tsv"


def verify(apk_path, absent):
    with ZipFile(apk_path) as apk:
        audio_paths = [name for name in apk.namelist() if name.startswith(ASSETS)]
        if absent:
            assert not audio_paths, "Cozy Puzzle found in an ordinary APK"
            print("Cozy Puzzle assets are absent from the ordinary APK.")
            return
        expected = {}
        for line in MANIFEST.read_text(encoding="utf-8").splitlines():
            _, _, name, digest, _ = line.split("\t")
            expected[ASSETS + name] = digest
        manifest_path = ASSETS + MANIFEST.name
        assert sorted(audio_paths) == sorted([*expected, manifest_path]), audio_paths
        assert apk.read(manifest_path) == MANIFEST.read_bytes(), "Wrong packaged track list"
        for name, digest in expected.items():
            assert apk.getinfo(name).compress_type == ZIP_STORED, f"Compressed track: {name}"
            assert sha256(apk.read(name)).hexdigest() == digest, f"Wrong track bytes: {name}"
        print(f"Verified {len(expected)} uncompressed Cozy Puzzle tracks and their exact SHA-256 values.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--absent", action="store_true")
    arguments = parser.parse_args()
    verify(arguments.apk, arguments.absent)
