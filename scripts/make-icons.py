"""Make the icons of the packages from the face of the hero of the panel of the game.

Usage (from the repository root, with Pillow installed): python3 -I scripts/make-icons.py

Reads game/src/main/resources/panel/face.png (16 x 16 pixels, converted from the original) and writes, on a dark square:
  desktop/src/main/package/icon.png   256 x 256, the icon of the Linux application
  desktop/src/main/package/icon.ico   16, 32, 48, 64, 128 and 256 pixels, the icon of the Windows application
  desktop/src/main/package/icon.icns  32 to 1024 pixels, the icon of the macOS application
  android/src/main/res/mipmap-<density>/ic_launcher.png   48 to 192 pixels, the launcher icon of the Android application
  ios/src/main/icons/icon-<size>@<scale>.png   120 to 180 pixels, the icons of the iOS application, without transparency
The files are committed: this script is run again only when the face or the background changes. The provenance of the
desktop files is desktop/src/main/package/provenance.json, which also covers the Android and iOS ones (same script, same source).
"""
from pathlib import Path
import sys

from PIL import Image

SOURCE = "game/src/main/resources/panel/face.png"
BACKGROUND = (22, 22, 40, 255)
# Size of the face in the icon, in pixels of the original: one pixel margin each side.
FACE = 14
BIG = 256
DESKTOP = "desktop/src/main/package"
ICO_SIZES = [(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
# The other pictures of the macOS icon, each enlarged or reduced from the one of BIG pixels.
ICNS_SIZES = (32, 64, 128, 512, 1024)
ANDROID = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
# The icons of the iPhone (@2x, @3x) and of the iPad (@2x), named as ios/Info.plist and iOS want them.
IOS = {"icon-60@2x": 120, "icon-60@3x": 180, "icon-76@2x~ipad": 152, "icon-83.5@2x~ipad": 167}


def draw(root):
    """Return the icon at BIG pixels: the face, enlarged without smoothing, on the background."""
    face = Image.open(root / SOURCE).convert("RGBA")
    unit = BIG // (FACE + 2)
    face = face.resize((face.width * unit, face.height * unit), Image.NEAREST)
    icon = Image.new("RGBA", (BIG, BIG), BACKGROUND)
    icon.alpha_composite(face, ((BIG - face.width) // 2, (BIG - face.height) // 2))
    return icon


def main(root):
    """Write every icon."""
    root = Path(root)
    icon = draw(root)
    target = root / DESKTOP
    target.mkdir(parents=True, exist_ok=True)
    icon.save(target / "icon.png", optimize=True)
    icon.save(target / "icon.ico", sizes=ICO_SIZES)
    icon.save(target / "icon.icns", append_images=[
        icon.resize((size, size), Image.NEAREST if size > BIG else Image.LANCZOS) for size in ICNS_SIZES])
    for density, size in ANDROID.items():
        folder = root / "android/src/main/res" / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        icon.resize((size, size), Image.LANCZOS).save(folder / "ic_launcher.png", optimize=True)
    folder = root / "ios/src/main/icons"
    folder.mkdir(parents=True, exist_ok=True)
    for name, size in IOS.items():
        icon.convert("RGB").resize((size, size), Image.LANCZOS).save(folder / f"{name}.png", optimize=True)
    print(f"Wrote {3 + len(ANDROID) + len(IOS)} icons")
    return 0


if __name__ == "__main__":
    sys.exit(main("."))
