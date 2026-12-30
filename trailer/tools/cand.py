"""cand.py <clip.mp4> <probe.csv> <window> <count> <out.png> [current step or -] [from] [to] [extra steps, comma separated]

One row per candidate window of a take (the best of best.py, the current step first when given, then extra steps),
six pictures along the window, the first step at the left of the row.
"""
import csv, os, subprocess, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clipio
from PIL import Image, ImageDraw

clip, probe, window, count, out = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
current = sys.argv[6] if len(sys.argv) > 6 else '-'
lo = sys.argv[7] if len(sys.argv) > 7 else '0'
hi = sys.argv[8] if len(sys.argv) > 8 else str(10 ** 9)
extra = [int(v) for v in sys.argv[9].split(',')] if len(sys.argv) > 9 and sys.argv[9] else []
text = subprocess.run([sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'best.py'), probe,
                       str(window), str(count), lo, hi], capture_output=True, text=True).stdout
rows = []
if current != '-':
    rows.append((int(current), 'current'))
for step in extra:
    rows.append((step, 'extra'))
for line in text.splitlines():
    parts = line.split()
    rows.append((int(parts[0]), ' '.join(parts[1:9])))
w, h, n, fps = clipio.info(clip)
tw = 300
th = tw * h // w
cols = 6
sheet = Image.new('RGB', (cols * (tw + 2), len(rows) * (th + 2)), (70, 0, 70))
draw = ImageDraw.Draw(sheet)
for r, (start, label) in enumerate(rows):
    for c in range(cols):
        step = start + (window - 2) * c // (cols - 1)
        if step * fps / 50.0 >= n:
            continue
        frame = clipio.at_step(clip, step, fps)
        x, y = c * (tw + 2), r * (th + 2)
        sheet.paste(Image.fromarray(frame).resize((tw, th), Image.NEAREST), (x, y))
        if c == 0:
            draw.rectangle((x, y + th - 12, x + 200, y + th), fill=(0, 0, 0))
            draw.text((x + 2, y + th - 12), '%d %s' % (start, label), fill=(255, 255, 0))
sheet.save(out)
print(text, end='')
