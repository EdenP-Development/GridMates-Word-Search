"""Run offline startup, Woodland backup and illustrated Library acceptance."""

from pathlib import Path
import subprocess
import sys
import time

import ws_beta_import_emulator as device


def main(suite="all"):
    device.REPORT = Path("startup-report")
    if suite == "software":
        device.REPORT /= "software"
    device.REPORT.mkdir(exist_ok=True, parents=True)
    if suite in ("library", "home", "software", "layouts"):
        # Allow cold boot services to settle before installing the two APKs.
        time.sleep(15)
    if suite in ("library", "layouts"):
        # Use Android HWUI OpenGL for this test process on the software GPU.
        device.adb("shell", "setprop", "debug.hwui.renderer", "skiagl")
    device.adb("install", "home-software.apk" if suite == "software" else "app/build/outputs/apk/debug/app-debug.apk")
    device.adb("install", "-t", device.TEST_APK)
    device.adb("shell", "svc", "wifi", "disable")
    device.adb("shell", "svc", "data", "disable")
    device.adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    device.adb("shell", "wm", "dismiss-keyguard")
    if suite in ("all", "startup"):
        verify_startup()
    if suite in ("all", "layouts"):
        verify_cabinet(layouts=True)
    if suite in ("all", "library"):
        verify_cabinet(layouts=False)
        verify_library()
    if suite in ("home", "software", "all"):
        verify_home()


def verify_startup():
    device.instrument("StartupBrandingAndroidTest", 5)
    print("PASS: 5 Android startup overlay tests with Wi-Fi and mobile data disabled.")
    device.instrument("WoodlandOpeningRestoreAndroidTest", 5)
    print("PASS: five Woodland restore and migration cases, including mixed-catalog preservation, replay, corruption and pending-journal recovery.")


def verify_library():
    device.instrument("QaActualBookcaseAndroidTest#originalEditionEvidence", 1)
    boards = device.adb("exec-out", "run-as", device.QA, "cat", "files/original-books.tsv")
    assert len(boards.splitlines()) == 64, "Expected 63 original pages and one header"
    (device.REPORT / "original-books.tsv").write_bytes(boards)


def scale_visual_device():
    # Scale both axes AND density to 60% for visual checks.
    # Preserve the same dp viewport. Library journeys keep native capture resolution.
    import re
    size = device.adb("shell", "wm", "size")
    density = device.adb("shell", "wm", "density")
    w, h = map(int, re.findall(rb"(\d+)x(\d+)", size)[-1])
    dpi = int(re.findall(rb"\d+", density)[-1])
    print(f"Visual AVD: {w}x{h} at {dpi} dpi, scaling to 60%", flush=True)
    device.adb("shell", "wm", "size", f"{round(w*.6)}x{round(h*.6)}")
    device.adb("shell", "wm", "density", str(round(dpi*.6)))
    device.adb("shell", "wm", "dismiss-keyguard")
    time.sleep(5)  # Let the display configuration change finish before launching.


def verify_home():
    if sys.argv[1:] in (["home"], ["software"]):
        scale_visual_device()
    # Match ws72_home_fit_emulator.sh on disposable emulators. Otherwise
    # SystemUI covers the carousel with its first-use immersive mode tutorial.
    if sys.argv[1:] in (["home"], ["software"]):
        device.adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
    if not any(device.adb("shell", "getprop", prop).strip() == b"1"
               for prop in ("ro.boot.qemu", "ro.kernel.qemu")):
        raise RuntimeError("The completion journey requires a disposable emulator")
    device.adb("shell", "run-as", device.QA, "mkdir", "-p", "files")
    device.adb("shell", "run-as", device.QA, "touch", "files/ws12-disposable-emulator")
    trace = device.REPORT / "home-carousel.log"
    with trace.open("wb") as output:
        recorder = subprocess.Popen(
            ["adb", "logcat", "-T", "1", "AndroidRuntime:E", "lmkd:I",
             "TestRunner:I", "ActivityManager:W", "HomePager:I", "ActivityTaskManager:I",
             "OpenGLRenderer:W", "HWUI:W", "libc:F", "*:S"],
            stdout=output, stderr=subprocess.STDOUT)
        # Capture the display before the Compose test rule can report idle.
        with (device.REPORT / "home-early.png").open("wb") as frame:
            capture = subprocess.Popen(["adb", "exec-out", "sleep 5; screencap -p"],
                                       stdout=frame)
            try:
                device.instrument("Ws72HomeFitAndroidTest#originalBooksShareOneHomePager", 1)
            finally:
                for process in (capture, recorder):
                    process.terminate()
                    try:
                        process.wait(timeout=3)
                    except subprocess.TimeoutExpired:
                        process.kill()
                        process.wait()
                early = device.REPORT / "home-early.png"
                frame.flush()
                if not early.read_bytes().startswith(b"\x89PNG\r\n\x1a\n"):
                    early.rename(early.with_suffix(".txt"))
    for name in ("ws72-original-books.png", "ws72-original-books.txt",
                 "ws72-result.png", "ws72-returned.png", "ws72-profile.png", "ws72-portraits.png", "ws72-fonts.png",
                 "ws72-achievements.png", "ws72-albums.png", "ws72-preview.png", "ws72-journal.png"):
        data = device.adb("exec-out", "run-as", device.QA, "cat", f"files/{name}")
        assert data, f"Missing Home evidence {name}"
        if name.endswith(".png"):
            assert data.startswith(b"\x89PNG\r\n\x1a\n"), "Invalid Home screenshot"
        (device.REPORT / name).write_bytes(data)
    verify_large_profile()


def verify_large_profile():
    # The same disposable Home emulator, after the verified page-completion
    # journey. Match the established WS72 short-phone/200% native configuration.
    device.adb("shell", "am", "force-stop", device.QA)
    device.adb("shell", "wm", "density", "440")
    device.adb("shell", "wm", "size", "880x1760")
    device.adb("shell", "settings", "put", "system", "font_scale", "2.0")
    time.sleep(5)
    passed = False
    try:
        device.instrument("Ws72HomeFitAndroidTest#profileAndAlbumsRemainReachableAt200PercentText", 1)
        passed = True
    finally:
        # Retain partial captures on a genuine test failure, without hiding it.
        for suffix in ("large-profile", "large-portraits", "large-fonts", "large-achievements",
                       "large-albums", "large-woodland-album", "large-activity-album"):
            # Keep both device and separately labeled app-root PNGs.
            for name in (f"ws72-{suffix}.png", f"ws72-{suffix}-app-root.png"):
                try:
                    data = device.adb("exec-out", "run-as", device.QA, "cat", f"files/{name}")
                    assert data.startswith(b"\x89PNG\r\n\x1a\n"), f"Missing large-text capture {name}"
                    (device.REPORT / name).write_bytes(data)
                except (subprocess.SubprocessError, AssertionError, OSError):
                    if passed:
                        raise
                    print(f"Large-text capture unavailable after failed test: {name}", flush=True)
    print("PASS: compact 320dp, 200% Profile and Collection navigation; progress unchanged.")


def verify_cabinet(layouts):
    if layouts and sys.argv[1:] == ["layouts"]:
        scale_visual_device()
    captures = {
        "woodlandJournalKeepsChapterAndSessionAcrossBack": (
            "woodland", "journal", "bookmark", "contents", "complete", "journal-garden", "journal-space"),
        "sparseCatalogUsesDecorativeBindingsAndKeepsBookLocations": (
            "one-volume", "two-volumes", "three-volumes", "blank", "garden", "space"),
        "packedCaseShowsAllThreeBooksAndSceneryAtLargeText": ("large-type",),
        "shortCabinetPacksSpines": ("short",),
        "newBooksReplacePlaceholdersInShelfOrder": (),
        "packedCaseSwipesToMorePlayableBooks": ("full", "overflow"),
    }
    # Pull each capture before the next case, including the overflow case.
    cases = list(captures)
    groups = [[case] for case in (cases[2:] if layouts else cases[1::-1])]
    for group in groups:
        selector = ",com.playereden.gridmates.wordsearch.".join(
            f"QaActualBookcaseAndroidTest#{case}" for case in group)
        try:
            # End any previous test process without clearing the QA profile.
            device.adb("shell", "am", "force-stop", device.QA)
            print(f"Starting {selector}", flush=True)
            # Retain the last test events even when the emulator vanishes before a dump.
            trace = device.REPORT / f"cabinet-{group[0]}.log"
            with trace.open("wb") as output:
                recorder = subprocess.Popen(
                    ["adb", "logcat", "-T", "1", "AndroidRuntime:E", "lmkd:I",
                     "TestRunner:I", "ActivityManager:W", "*:S"],
                    stdout=output, stderr=subprocess.STDOUT)
                try:
                    device.instrument(selector, len(group))
                finally:
                    recorder.terminate()
                    try:
                        recorder.wait(timeout=3)
                    except subprocess.TimeoutExpired:
                        recorder.kill()
                        recorder.wait()
        except subprocess.CalledProcessError:
            try:
                logs = device.adb("logcat", "-d", "-t", "300", "ActivityManager:I",
                                  "AndroidRuntime:E", "lmkd:I", "TestRunner:I", "*:S")
                (device.REPORT / "cabinet-crash-log.txt").write_bytes(logs)
            except (subprocess.SubprocessError, OSError):
                print("Android crash buffer unavailable")
            raise
        for suffix in (suffix for case in group for suffix in captures[case]):
            name = f"bookcase-{suffix}.png"
            screenshot = device.adb("exec-out", "run-as", device.QA, "cat", f"files/{name}")
            assert screenshot.startswith(b"\x89PNG\r\n\x1a\n"), f"Missing Library capture {name}"
            (device.REPORT / name).write_bytes(screenshot)
    print("PASS: offline cabinet layouts and paging" if layouts else "PASS: Library journeys")


if __name__ == "__main__":
    if sys.argv[1:] not in ([], ["startup"], ["library"], ["home"], ["software"], ["layouts"]):
        raise SystemExit("Expected startup, library, home, software or layouts")
    main(*sys.argv[1:])
