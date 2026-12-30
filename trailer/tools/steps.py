"""steps.py <clip.mp4> <out.png> <from> <to> <every> [cols] [width] [first step of the clip]

A contact sheet of a take between two steps, with the step under each picture.
"""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clipio
from PIL import Image, ImageDraw

clip, out = sys.argv[1], sys.argv[2]
lo, hi, every = int(sys.argv[3]), int(sys.argv[4]), int(sys.argv[5])
cols = int(sys.argv[6]) if len(sys.argv) > 6 else 6
width = int(sys.argv[7]) if len(sys.argv) > 7 else 426
first = int(sys.argv[8]) if len(sys.argv) > 8 else 0
w, h, n, fps = clipio.info(clip)
height = width * h // w
steps = list(range(lo, hi + 1, every))
rows = (len(steps) + cols - 1) // cols
sheet = Image.new('RGB', (cols * (width + 3), rows * (height + 3)), (70, 0, 70))
draw = ImageDraw.Draw(sheet)
for i, step in enumerate(steps):
    frame = clipio.at_step(clip, step - first, fps)
    x, y = (i % cols) * (width + 3), (i // cols) * (height + 3)
    sheet.paste(Image.fromarray(frame).resize((width, height), Image.NEAREST), (x, y))
    draw.rectangle((x, y + height - 12, x + 30, y + height), fill=(0, 0, 0))
    draw.text((x + 2, y + height - 12), str(step), fill=(255, 255, 0))
sheet.save(out)
