#!/usr/bin/env python3
"""Reconstruct the WS35 master, import opaque book sprites, and verify APKs."""
import argparse
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "design/visual-system/ws35-library-bindings.json"
MASTER_DIR = ROOT / "design/visual-system/masters/ws35"
ASSETS = ROOT / "app/src/debug/assets"
ASSET_PREFIX = "ws35/spines/"
CASE = "ws35/cloth/daisy-case-v1.png"
SCENE = "ws35/cloth/woodland.jpg"
ALPHA_LUT = [max(0, min(255, round((value - 208) * 255 / (242 - 208))))
             for value in range(256)]


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def read_atlas(master: dict) -> Image.Image:
    data = b"".join((MASTER_DIR / part).read_bytes() for part in master["parts"])
    if sha(data) != master["sha256"]:
        raise ValueError("WS35 original atlas hash mismatch")
    atlas = Image.open(io.BytesIO(data))
    if (atlas.mode, atlas.size) != ("RGBA", tuple(master["dimensions"])):
        raise ValueError("Unexpected WS35 atlas format")
    return atlas


def isolate_binding(atlas: Image.Image, left: int, right: int) -> Image.Image:
    binding = atlas.crop((left, 0, right, atlas.height))
    # The original has partially opaque matte pixels in the gutters.
    # Keep the antialiased silhouette and make the leather cores opaque.
    alpha = binding.getchannel("A").point(ALPHA_LUT)
    bounds = alpha.getbbox()
    if bounds is None:
        raise ValueError("WS35 atlas crop contains no book")
    binding.putalpha(alpha)
    binding = binding.crop(bounds)
    # Leave two transparent pixels on the exported border for bitmap filtering.
    sprite = Image.new("RGBA", (binding.width + 4, binding.height + 4))
    sprite.paste(binding, (2, 2))
    return sprite


def import_editions(spec: dict) -> None:
    output = (ASSETS / SCENE).parent
    scenes = spec["scenes"]
    data = (MASTER_DIR / scenes["parts"][0]).read_bytes()
    if sha(data) != scenes["sha256"]:
        raise ValueError("WS35 scene pair hash mismatch")
    atlas = Image.open(io.BytesIO(data))
    marks = read_atlas(spec["emblems"])
    if atlas.size != tuple(scenes["dimensions"]) or atlas.size != marks.size:
        raise ValueError("WS35 cloth atlas dimensions changed")
    side = atlas.height
    for i, theme in enumerate(spec["cells"]):
        left, right = i * side, (i + 1) * side
        scene = atlas.crop((left + 3, 3, right - 3, side - 3))
        scene.thumbnail((640, 640), Image.Resampling.LANCZOS)
        scene.save(output / (theme + ".jpg"), quality=91, optimize=True)
        mark = isolate_binding(marks, left, right)
        mark.thumbnail((320, 320), Image.Resampling.LANCZOS)
        mark.save(output / (theme + ".png"), optimize=True)


def import_bound_spines(spec: dict) -> None:
    data = (MASTER_DIR / spec["source"]).read_bytes()
    if sha(data) != spec["sha256"]:
        raise ValueError("Bound spine master mismatch")
    folder = ASSETS / "ws35/bound-v1"
    folder.mkdir(parents=True, exist_ok=True)
    with Image.open(io.BytesIO(data)) as sheet:
        if sheet.mode != "RGBA" or sheet.size != (1728, 910):
            raise ValueError("Unexpected spine atlas format")
        for name, x in spec["cells"].items():
            cell = sheet.crop((x, 0, x + 275, sheet.height))
            bounds = cell.getchannel("A").point(lambda a: 255 if a > 125 else 0).getbbox()
            if not bounds or not (228 <= bounds[2] - bounds[0] <= 234 and bounds[3] - bounds[1] == 888):
                raise ValueError(f"Invalid binding silhouette: {name}")
            left, top, right, bottom = bounds
            cell.crop((left - 1, top - 1, right + 1, bottom + 1)).save(folder / (name + ".png"))


def import_bindings(manifest: dict) -> None:
    (ASSETS / SCENE).parent.mkdir(parents=True, exist_ok=True)
    case = manifest["cabinet_v1"]
    panel = (MASTER_DIR / case["source"]).read_bytes()
    if sha(panel) != case["sha256"]:
        raise ValueError("Cabinet master hash mismatch")
    (ASSETS / CASE).write_bytes(panel)
    import_bound_spines(manifest["bound_v1"])
    import_editions(manifest["cloth_v2"])
    scene = manifest["woodland_scene"]
    data = (MASTER_DIR / scene["source"]).read_bytes()
    if sha(data) != scene["sha256"]:
        raise ValueError("Woodland scene master hash mismatch")
    with Image.open(io.BytesIO(data)) as image:
        if image.mode != "RGB" or image.size != tuple(scene["dimensions"]):
            raise ValueError("Unexpected Woodland scene dimensions or color mode")
        image.thumbnail((640, 640), Image.Resampling.LANCZOS)
        output = ASSETS / SCENE
        output.parent.mkdir(parents=True, exist_ok=True)
        image.save(output, quality=93, subsampling=0, optimize=True)
        print(f"Woodland clearing {sha(output.read_bytes())}")
    atlas = read_atlas(manifest["master"])
    for asset in manifest["bindings"]:
        sprite = isolate_binding(atlas, *asset["columns"])
        if (sprite.size != tuple(asset["dimensions"]) or
                sha(sprite.tobytes()) != asset["rgba_sha256"]):
            raise ValueError(f"WS35 sprite pixels differ from master mapping: {asset['id']}")
        alpha = sprite.getchannel("A")
        if min(alpha.crop((sprite.width // 3, sprite.height // 3,
                           sprite.width * 2 // 3, sprite.height * 2 // 3)).getextrema()) != 255:
            raise ValueError(f"WS35 leather core is not fully opaque: {asset['id']}")
        path = ASSETS / ASSET_PREFIX / (asset["name"] + ".png")
        path.parent.mkdir(parents=True, exist_ok=True)
        sprite.save(path, optimize=True)
        print(f"{asset['id']} {sprite.width}x{sprite.height} {sha(path.read_bytes())}")


    covers = read_atlas(manifest["blank_master"])
    for asset in manifest["blank_covers"]:
        sprite = export_cover(covers, asset["cell"])
        if sprite.size != tuple(asset["dimensions"]) or sha(sprite.tobytes()) != asset["rgba_sha256"]:
            raise ValueError(f"Blank cover pixels changed: {asset['name']}")
        path = ASSETS / "ws35/blank-covers" / (asset["name"] + ".png")
        path.parent.mkdir(parents=True, exist_ok=True)
        sprite.save(path, optimize=True)
        print(f"Blank cover {asset['name']} {sha(path.read_bytes())}")


def export_cover(atlas: Image.Image, cell: int) -> Image.Image:
    # Same alpha cleanup and transparent gutter as the matching leather bindings.
    width = atlas.width // 3
    sprite = isolate_binding(atlas, width * cell, width * (cell + 1))
    sprite.thumbnail((360, 480), Image.Resampling.LANCZOS)
    return sprite


def verify_apk(manifest: dict, debug: Path, release: Path | None) -> None:
    prefix = "assets/" + ASSET_PREFIX
    with ZipFile(debug) as apk:
        assets = {name for name in apk.namelist() if name.startswith(prefix)
                  and not name.endswith("/")}
        expected = {prefix + asset["name"] + ".png" for asset in manifest["bindings"]}
        if assets != expected:
            raise ValueError(f"WS35 debug asset mismatch: {assets ^ expected}")
        covers = {"assets/ws35/blank-covers/" + item["name"] + ".png"
                  for item in manifest["blank_covers"]}
        actual = {name for name in apk.namelist() if name.startswith("assets/ws35/blank-covers/")}
        if covers != actual:
            raise ValueError(f"WS35 blank cover mismatch: {covers ^ actual}")
        cloth = {"assets/ws35/cloth/" + theme + ext
                 for theme in manifest["cloth_v2"]["cells"] for ext in (".jpg", ".png")}
        bound = {"assets/ws35/bound-v1/" + name + ".png" for name in manifest["bound_v1"]["cells"]}
        if len(bound) != 6 or bound != {n for n in apk.namelist() if n.startswith("assets/ws35/bound-v1/")}:
            raise ValueError("Incorrect illustrated spine set")
        for entry in sorted(expected | covers | cloth | bound | {"assets/" + SCENE, "assets/" + CASE}):
            source = ASSETS / entry.removeprefix("assets/")
            if apk.read(entry) != source.read_bytes():
                raise ValueError(f"WS35 packaged sprite differs: {entry}")
    if release is not None:
        with ZipFile(release) as apk:
            if any(name.startswith("assets/ws35/") for name in apk.namelist()):
                raise ValueError("WS35 candidate bindings escaped into the release APK")
    print(f"WS35 verified {len(expected)} source-matched debug bindings and {len(covers)} blank covers"
          + (" and release isolation" if release is not None else ""))


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--debug-apk", type=Path)
    parser.add_argument("--release-apk", type=Path)
    args = parser.parse_args()
    if args.release_apk and not args.debug_apk:
        parser.error("--release-apk needs --debug-apk")
    manifest = json.loads(MANIFEST.read_text())
    if args.debug_apk:
        verify_apk(manifest, args.debug_apk, args.release_apk)
    else:
        import_bindings(manifest)


if __name__ == "__main__":
    main()
