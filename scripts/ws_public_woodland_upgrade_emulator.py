"""Verify an actual signed 127 -> 128 install-over with disposable emulator data.

Requires independently recovered, certificate-verified baseline and candidate APKs.
Never uses run-as against the non-debuggable beta or resets its data on upgrade.
"""
import base64
import copy
import hashlib
import io
import struct
from pathlib import Path

import ws_beta_import_emulator as device
from ws_beta_playtest_emulator import screenshot, open_archived_qa_settings, check_soundtrack

OLD_BOOK = "woodland-qa-volume-one"
NEW_BOOK = "woodland-volume-one"
OLD_DONE = "woodland-qa-page-one"
OLD_PARTIAL = "woodland-qa-page-two"
NEW_DONE = "woodland-getting-started-1"
NEW_PARTIAL = "woodland-getting-started-2"


def journal(encoded, magic):
    raw = base64.b64decode(encoded, validate=True)
    assert 44 <= len(raw) <= 1024 * 1024
    assert hashlib.sha256(raw[:-32]).digest() == raw[-32:]
    stream = io.BytesIO(raw[:-32])
    assert stream.read(4) == magic
    assert integer(stream) == 1
    return stream


def integer(stream):
    return struct.unpack(">i", stream.read(4))[0]


def string(stream):
    count = integer(stream)
    assert 1 <= count <= 200
    raw = stream.read(count)
    assert len(raw) == count
    return raw.decode("utf-8")


def progress(encoded):
    stream = journal(encoded, b"GMWB")
    result = {}
    for _ in range(integer(stream)):
        book = string(stream)
        completed = {string(stream) for _ in range(integer(stream))}
        flag = stream.read(1)
        assert flag in (b"\x00", b"\x01")
        result[book] = (completed, string(stream) if flag == b"\x01" else None)
    assert not stream.read()
    return result


def sessions(encoded):
    stream = journal(encoded, b"GMWS")
    result = {}
    for _ in range(integer(stream)):
        book, page, puzzle, digest = (string(stream) for _ in range(4))
        elapsed = struct.unpack(">q", stream.read(8))[0]
        found = {string(stream) for _ in range(integer(stream))}
        hints = {string(stream): integer(stream) for _ in range(integer(stream))}
        assert (book, page) not in result
        result[book, page] = (puzzle, digest, elapsed, found, hints)
    assert not stream.read()
    return result


def export(name):
    return device.export_backup("/sdcard/Download/" + name, name)


def compare(before, after):
    expected = copy.deepcopy(before["solo"])
    assert len(expected["bookAwards"]) == 1
    award = expected["bookAwards"][0]
    assert (award["bookId"], award["pageId"]) == (OLD_BOOK, OLD_DONE)
    award.update(bookId=NEW_BOOK, pageId=NEW_DONE)
    assert after["solo"] == expected, "Profile, Solo/Daily or award data changed"
    assert after["boardFont"] == before["boardFont"] == "plex"
    assert progress(before["books"]["progress"]) == {OLD_BOOK: ({OLD_DONE}, OLD_PARTIAL)}
    assert progress(after["books"]["progress"]) == {NEW_BOOK: ({NEW_DONE}, NEW_PARTIAL)}
    old = sessions(before["books"]["sessions"])
    new = sessions(after["books"]["sessions"])
    assert set(old) == {(OLD_BOOK, OLD_PARTIAL)}
    assert set(new) == {(NEW_BOOK, NEW_PARTIAL)}
    assert len(old[OLD_BOOK, OLD_PARTIAL][3]) == 1
    assert new[NEW_BOOK, NEW_PARTIAL] == old[OLD_BOOK, OLD_PARTIAL]


def main():
    device.REPORT.mkdir(exist_ok=True)
    device.adb("shell", "settings", "put", "system", "font_scale", "1.0")
    device.adb("install", str(device.QA_DIR / "app-debug.apk"))
    device.adb("install", "-t", device.TEST_APK)
    device.instrument("WsBetaV120BackupSeedAndroidTest", 1)
    open_archived_qa_settings()
    original = device.export_backup(device.QA_BACKUP)
    original_hashes = device.qa_journal_hashes()
    device.adb("install", "beta-v127/GridMates-WordSearch-Beta1-Woodland-Music-Playtest.apk")
    device.open_settings(device.BETA)
    device.open_restore_preview("1 completed book pages · 1 saved book pages.")
    device.tap(device.ui("Restore backup"))
    device.ui("Backup restored. Your saved progress is ready.")
    device.open_settings(device.BETA)
    before = export("WordSearch-127-before.json")
    assert before == original, "127 seed restore differs from QA export"

    # Crucially, do not uninstall, clear data, or import again between builds.
    device.adb("install", "-r", str(device.SIGNED))
    device.open_settings(device.BETA)
    after = export("WordSearch-128-after.json")
    compare(before, after)
    device.open_settings(device.BETA)
    assert export("WordSearch-128-restarted.json") == after, "Migration replay changed saves"
    assert device.qa_journal_hashes() == original_hashes
    device.tap(device.ui("Back to Home"))
    device.ui("Play Woodland")
    screenshot("public-home")
    device.tap(device.ui("Open menu"))
    device.tap(device.ui("Full Library"))
    device.ui("Open Woodland")
    labels = ("Open Garden", "Open Space", "Library options", "Previous Library artwork", "Preview options")
    assert not any(device.has_label(n, label) for n in device.hierarchy().iter("node") for label in labels)
    screenshot("public-library")
    device.tap(device.ui("Back to Play"))
    device.tap(device.ui("Play Woodland"))
    device.ui("1 of 16 words found")
    screenshot("public-restored-page")
    check_soundtrack()
    result = ("PASS: signed 127 -> 128 install-over, exact mapped progress and partial session, "
              "unchanged portable profile except mapped award, restart stability, unchanged separate QA "
              "journals, public Library scope and offline Music Corner.")
    (device.REPORT / "result.txt").write_text(result + "\n")
    print(result)


if __name__ == "__main__":
    main()
