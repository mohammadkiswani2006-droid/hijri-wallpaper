"""Drives the app on an emulator: turns it on, skips through designs, then rolls the clock past midnight."""
import pathlib
import re
import subprocess
import sys
import time

APK = "app/build/outputs/apk/debug/app-debug.apk"
SHOTS = pathlib.Path("shots")
SHOTS.mkdir(exist_ok=True)


def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True).stdout


def shell(command, check=True):
    return adb("shell", command, check=check).decode(errors="replace")


def shot(name):
    data = adb("exec-out", "screencap", "-p")
    (SHOTS / f"{name}.png").write_bytes(data)
    return data


def tap(view_id):
    for _ in range(10):
        shell("uiautomator dump /sdcard/ui.xml", check=False)
        xml = shell("cat /sdcard/ui.xml", check=False)
        node = re.search(rf'resource-id="app\.hijriwallpaper:id/{view_id}"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
        if node:
            x1, y1, x2, y2 = map(int, node.groups())
            shell(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
            return
        time.sleep(2)
    shot("failure")
    sys.exit(f"could not find {view_id} on screen")


def wallpapers_set():
    return re.findall(r"wallpaper (\S+) set=true", adb("logcat", "-d", "-s", "HijriWallpaper").decode())


def wait_for_wallpapers(count):
    for _ in range(45):
        if len(wallpapers_set()) >= count:
            return wallpapers_set()
        time.sleep(2)
    shot("failure")
    sys.exit(f"expected {count} wallpapers, log has {wallpapers_set()}")


adb("root")
time.sleep(3)
adb("wait-for-device")
shell("settings put global auto_time 0")
adb("install", "-r", APK)
adb("logcat", "-c")

shell("am start -W -n app.hijriwallpaper/.MainActivity")
time.sleep(6)
tap("daily")
wait_for_wallpapers(1)
time.sleep(4)
shot("app-1")
for i in range(2, 7):
    tap("another")
    wait_for_wallpapers(i)
    time.sleep(4)
    shot(f"app-{i}")

shell("input keyevent KEYCODE_HOME")
time.sleep(5)
before = shot("home-today")

# The app is in the background now; only its own alarm can change the wallpaper.
day = shell("date +%Y-%m-%d").strip()
shell("date $(date +%m%d)2359$(date +%Y).50")
log = wait_for_wallpapers(7)
time.sleep(5)
after = shot("home-tomorrow")

print("wallpapers set:", *log, sep="\n  ")
if log[-1].split("|")[0] <= day:
    sys.exit("the date did not move on")
if before == after:
    sys.exit("the home screen did not change")
print("OK: a new wallpaper was set at midnight")
