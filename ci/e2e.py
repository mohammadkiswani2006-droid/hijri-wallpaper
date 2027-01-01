"""Drives the app on an emulator: every screen, the midnight change, each date style and the reminder."""
import datetime
import pathlib
import re
import struct
import subprocess
import sys
import time
import zlib

APK = "app/build/outputs/apk/debug/app-debug.apk"
SHOTS = pathlib.Path("shots")
SHOTS.mkdir(exist_ok=True)


def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True).stdout


def adb_retry(*args):
    """For setup steps, which can fail while a new emulator is still settling."""
    for _ in range(10):
        result = subprocess.run(["adb", *args], capture_output=True)
        if result.returncode == 0:
            return
        time.sleep(3)
    sys.exit(f"adb {args[0]} keeps failing: {result.stderr.decode(errors='replace')}")


def shell(command, check=True):
    return adb("shell", command, check=check).decode(errors="replace")


def shot(name):
    data = adb("exec-out", "screencap", "-p")
    (SHOTS / f"{name}.png").write_bytes(data)
    return data


def tap(attribute):
    """Taps the first element on screen with an attribute matching this regex."""
    for _ in range(15):
        shell("uiautomator dump /sdcard/ui.xml", check=False)
        xml = shell("cat /sdcard/ui.xml", check=False)
        node = re.search(rf'{attribute}[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
        if node:
            x1, y1, x2, y2 = map(int, node.groups())
            shell(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}")
            return
        time.sleep(2)
    shot("failure")
    print(xml)
    sys.exit(f"could not find {attribute} on screen")


def tap_id(view_id):
    tap(f'resource-id="app\\.hijriwallpaper:id/{view_id}"')


def swipe_row_y():
    """Height of the row of date styles."""
    shell("uiautomator dump /sdcard/ui.xml", check=False)
    xml = shell("cat /sdcard/ui.xml", check=False)
    top, bottom = re.search(r'id/layouts"[^>]*bounds="\[-?\d+,(\d+)\]\[-?\d+,(\d+)\]"', xml).groups()
    return (int(top) + int(bottom)) // 2


def make_photo(path, w=1200, h=1600):
    """A plain two-colour picture standing in for the user's own wallpaper."""
    rows = b"".join(b"\0" + bytes((30, 90 + 120 * y // h, 150)) * w for y in range(h))

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    header = struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")
    )


def wallpapers_set():
    return re.findall(r"wallpaper (\S+) set=true", adb("logcat", "-d", "-s", "HijriWallpaper").decode())


def wait_for_wallpapers(count):
    for _ in range(45):
        if len(wallpapers_set()) >= count:
            return wallpapers_set()
        time.sleep(2)
    shot("failure")
    sys.exit(f"expected {count} wallpapers, log has {wallpapers_set()}")


adb_retry("root")
time.sleep(3)
adb_retry("wait-for-device")
adb_retry("shell", "settings put global auto_time 0")
adb_retry("shell", "locksettings set-disabled false")
adb_retry("install", "-r", APK)
adb_retry("logcat", "-c")

# The battery prompt is the system's own screen; answer it in advance.
shell("dumpsys deviceidle whitelist +app.hijriwallpaper")
make_photo(pathlib.Path("photo.png"))
adb_retry("push", "photo.png", "/sdcard/Pictures/photo.png")
shell("am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/photo.png")
time.sleep(5)

WALLPAPER_SCREEN = "am start -W -n app.hijriwallpaper/.WallpaperActivity"

# 1. The front page and the calendar.
shell("am start -W -n app.hijriwallpaper/.MainActivity")
time.sleep(5)
shot("1-front")
shell("input swipe 540 1800 540 300 400")
time.sleep(2)
shot("1-front-below")
shell("input swipe 540 600 540 2200 400")
time.sleep(2)
tap_id("calendar_button")
time.sleep(3)
shot("2-calendar")
shell("input keyevent KEYCODE_BACK")
time.sleep(2)
tap_id("wallpaper_button")
time.sleep(3)
shot("3-wallpaper")

# 2. Keep the user's own picture and only add the date.
tap_id("source_photo")
tap_id("enabled")
time.sleep(4)
tap('content-desc="Photo taken[^"]*"')
wait_for_wallpapers(1)
time.sleep(5)
shot("3-own-picture")

# Placing the date: cancelling must change nothing.
tap_id("place_button")
time.sleep(3)
shot("4-place-start")
shell("input swipe 540 900 700 1200 800")
time.sleep(2)
tap_id("cancel")
time.sleep(5)
if len(wallpapers_set()) != 1:
    sys.exit(f"cancel still changed the wallpaper: {wallpapers_set()}")

# A screenshot can stand in for the simulated home screen.
tap_id("place_button")
tap_id("screenshot_button")
time.sleep(4)
tap('content-desc="Photo taken[^"]*"')
time.sleep(5)
shot("4-place-screenshot")
tap_id("screenshot_button")

# The emulator's search bar covers the default spot, so drag the date down to a clear one.
time.sleep(2)
shell("input swipe 540 600 540 1120 800")
tap_id("right")
time.sleep(2)
shot("4-place-moved")
tap_id("confirm")
wait_for_wallpapers(2)
time.sleep(4)
shot("4-confirmed")
shell("input keyevent KEYCODE_HOME")
time.sleep(5)
before = shot("5-home-today")

# The app is in the background now; only its own alarm can update the date.
day = shell("date +%Y-%m-%d").strip()
shell("date $(date +%m%d)2359$(date +%Y).50")
log = wait_for_wallpapers(3)
time.sleep(5)
after = shot("5-home-tomorrow")
if log[-1].split("|")[0] <= day or "|PHOTO1|" not in log[-1]:
    sys.exit(f"expected tomorrow's date on the same picture, got {log}")
if before == after:
    sys.exit("the home screen did not change")

# The lock screen gets its own placement.
shell("input keyevent KEYCODE_SLEEP")
time.sleep(3)
shell("input keyevent KEYCODE_WAKEUP")
time.sleep(4)
shot("5-lock")
shell("wm dismiss-keyguard")
time.sleep(3)

# 3. Every way of writing the date, each with a different daily design behind it.
shell(WALLPAPER_SCREEN)
time.sleep(4)
tap_id("source_design")
wait_for_wallpapers(4)
count = 4
for i, label in enumerate(
    ["سطر واحد", "اسم اليوم، وتحته التاريخ", "رقم كبير، وبجانبه الشهر والسنة", "التاريخ بالكلمات", "أرقام فقط"], 1
):
    tap_id("place_button")
    time.sleep(2)
    if i > 2:
        # The later choices are off screen until the row is scrolled; it reads from right to left.
        y = swipe_row_y()
        shell(f"input swipe 250 {y} 900 {y} 300")
        time.sleep(2)
    tap(f'content-desc="{label}"')
    time.sleep(1)
    if i == 3:
        shot("6-choices")
    tap_id("confirm")
    wait_for_wallpapers(count + 1)
    tap_id("background_button")
    count += 2
    wait_for_wallpapers(count)
    time.sleep(3)
    shell("input keyevent KEYCODE_HOME")
    time.sleep(4)
    shot(f"6-style-{i}")
    shell(WALLPAPER_SCREEN)
    time.sleep(3)

# 4. The reminder comes on the evening before a Monday.
shell("pm grant app.hijriwallpaper android.permission.POST_NOTIFICATIONS")
shell("am force-stop app.hijriwallpaper")
shell("am start -W -n app.hijriwallpaper/.MainActivity")
time.sleep(4)
shell("input swipe 540 1800 540 300 400")
time.sleep(2)
tap_id("reminder")
time.sleep(2)
today = datetime.date.fromisoformat(shell("date +%Y-%m-%d").strip())
sunday = today + datetime.timedelta(days=(6 - today.weekday()) % 7 or 7)
shell(f"date {sunday:%m%d}1959{sunday:%Y}.50")
for _ in range(60):
    if "pkg=app.hijriwallpaper" in shell("dumpsys notification --noredact"):
        break
    time.sleep(2)
else:
    shot("failure")
    sys.exit("no reminder on the evening before a Monday")
shell("cmd statusbar expand-notifications")
time.sleep(3)
shot("7-reminder")

print("wallpapers set:", *wallpapers_set(), sep="\n  ")
print("OK")
