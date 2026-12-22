"""Unit tests of scripts/check-android.py, with Pillow: python3 -I scripts/test_check_android.py"""
import importlib.util
from pathlib import Path
import unittest

from PIL import Image, ImageDraw

SPEC = importlib.util.spec_from_file_location("check_android", Path(__file__).with_name("check-android.py"))
CHECK_ANDROID = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK_ANDROID)

CHECK = {"name": "menu", "color": "#999999", "tolerance": 8}
GREY = (0x99, 0x99, 0x99)
WHITE = (255, 255, 255)


def screen(cursor):
    """Draw a menu of four rows of 10 lines every 20 lines, the row of the cursor white."""
    image = Image.new("RGB", (200, 100))
    draw = ImageDraw.Draw(image)
    for row in range(4):
        top = 10 + row * 20
        draw.rectangle((60, top, 139, top + 9), WHITE if row == cursor else GREY)
    return image


class Menu:
    """A menu whose cursor goes to the row tapped, once a number of taps are lost."""

    def __init__(self, lost):
        self.cursor = 0
        self.lost = lost
        self.taps = []

    def read(self):
        return screen(self.cursor)

    def tap(self, x, y):
        self.taps.append((x, y))
        if len(self.taps) > self.lost:
            self.cursor = (y - 10) // 20


class CheckAndroidTest(unittest.TestCase):
    def test_coverage(self):
        self.assertAlmostEqual(3 * 80 * 10 / (200 * 100), CHECK_ANDROID.coverage(screen(0), GREY, 8))
        self.assertEqual(0, CHECK_ANDROID.coverage(Image.new("RGB", (4, 4)), GREY, 8))

    def test_rows(self):
        self.assertEqual([(30, 40), (50, 60), (70, 80)], CHECK_ANDROID.find_rows(screen(0), GREY, 8))
        self.assertEqual([], CHECK_ANDROID.find_rows(Image.new("RGB", (4, 4)), GREY, 8))

    def test_tap(self):
        menu = Menu(0)
        CHECK_ANDROID.check_tap(CHECK, menu.read, menu.tap, lambda seconds: None)
        self.assertEqual([(100, 55)], menu.taps, "the second grey row, in the middle")

    def test_tap_lost_in_a_fade(self):
        menu = Menu(1)
        CHECK_ANDROID.check_tap(CHECK, menu.read, menu.tap, lambda seconds: None)
        self.assertEqual(2, len(menu.taps))

    def test_no_touch(self):
        menu = Menu(100)
        with self.assertRaisesRegex(RuntimeError, "changed nothing"):
            CHECK_ANDROID.check_tap(CHECK, menu.read, menu.tap, lambda seconds: None)
        self.assertEqual(CHECK_ANDROID.TAPS, len(menu.taps))

    def test_no_row(self):
        with self.assertRaisesRegex(RuntimeError, "No row"):
            CHECK_ANDROID.check_tap(CHECK, lambda: Image.new("RGB", (4, 4)), None, lambda seconds: None)


if __name__ == "__main__":
    unittest.main()
