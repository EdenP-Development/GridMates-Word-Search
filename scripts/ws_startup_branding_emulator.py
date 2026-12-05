"""Run the startup and Woodland backup acceptance cases offline."""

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
    device.instrument("WoodlandOpeningRestoreAndroidTest", 1)
    print("PASS: Woodland opening chapter backup restored with its candidate IDs and one award.")


if __name__ == "__main__":
    main()
