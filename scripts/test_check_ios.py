"""Unit tests of scripts/check-ios.py: python3 -I scripts/test_check_ios.py"""
import importlib.util
from pathlib import Path
import unittest

SPEC = importlib.util.spec_from_file_location("check_ios", Path(__file__).with_name("check-ios.py"))
CHECK_IOS = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK_IOS)

RUNTIME = "com.apple.CoreSimulator.SimRuntime."


class CheckIosTest(unittest.TestCase):
    """The simulator chosen."""

    def test_newest(self):
        """The first iPhone of the newest iOS, compared by numbers, whatever the other systems."""
        devices = {f"{RUNTIME}iOS-9-3": [{"name": "iPhone 6", "udid": "old"}],
                   f"{RUNTIME}iOS-26-1": [{"name": "iPad Air", "udid": "tablet"}, {"name": "iPhone 17", "udid": "new"}],
                   f"{RUNTIME}iOS-27-0": [{"name": "iPad Air", "udid": "other"}],
                   f"{RUNTIME}watchOS-28-0": [{"name": "Watch", "udid": "watch"}]}
        self.assertEqual("new", CHECK_IOS.choose(devices))

    def test_none(self):
        """A Mac without iPhone simulator is refused."""
        with self.assertRaises(ValueError):
            CHECK_IOS.choose({f"{RUNTIME}iOS-26-1": []})


if __name__ == "__main__":
    unittest.main()
