"""Run offline startup, Woodland backup and illustrated Library acceptance."""

from pathlib import Path

import ws_beta_import_emulator as device


def main():
    device.REPORT = Path("startup-report")
    device.REPORT.mkdir(exist_ok=True)
    device.adb("install", "app/build/outputs/apk/debug/app-debug.apk")
    device.adb("install", "-t", device.TEST_APK)
    device.adb("shell", "svc", "wifi", "disable")
    device.adb("shell", "svc", "data", "disable")
    device.instrument("StartupBrandingAndroidTest", 5)
    print("PASS: 5 Android startup overlay tests with Wi-Fi and mobile data disabled.")
    device.instrument("WoodlandOpeningRestoreAndroidTest", 5)
    print("PASS: five Woodland restore and migration cases, including mixed-catalog preservation, replay, corruption and pending-journal recovery.")
    device.instrument("QaActualBookcaseAndroidTest#originalEditionEvidence", 1)
    boards = device.adb("exec-out", "run-as", device.QA, "cat", "files/original-books.tsv")
    assert len(boards.splitlines()) == 64, "Expected 63 original pages and one header"
    (device.REPORT / "original-books.tsv").write_bytes(boards)
    device.instrument("Ws72HomeFitAndroidTest#originalBooksShareOneHomePager", 1)
    for name in ("ws72-original-books.png", "ws72-original-books.txt"):
        data = device.adb("exec-out", "run-as", device.QA, "cat", f"files/{name}")
        assert data, f"Missing Home evidence {name}"
        (device.REPORT / name).write_bytes(data)


    captures = {
        "woodlandJournalKeepsChapterAndSessionAcrossBack": ("woodland", "journal", "bookmark"),
        "sparseCatalogUsesDecorativeBindingsAndKeepsBookLocations": (
            "one-volume", "two-volumes", "three-volumes", "blank", "garden"),
        "packedCaseShowsAllThreeBooksAndSceneryAtLargeText": ("large-type",),
        "shortCabinetPacksSpines": ("short",),
        "newBooksReplacePlaceholdersInShelfOrder": (),
        "packedCaseSwipesToMorePlayableBooks": ("full", "overflow"),
    }
    for case, names in captures.items():
        device.instrument(f"QaActualBookcaseAndroidTest#{case}", 1)
        for suffix in names:
            name = f"bookcase-{suffix}.png"
            screenshot = device.adb("exec-out", "run-as", device.QA, "cat", f"files/{name}")
            assert screenshot.startswith(b"\x89PNG\r\n\x1a\n"), f"Missing Library capture {name}"
            (device.REPORT / name).write_bytes(screenshot)
    print("PASS: Home actions, Library previews, 200% text and paging work offline.")


if __name__ == "__main__":
    main()
