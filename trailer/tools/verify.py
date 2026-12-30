"""verify.py <out prefix> <clip:step:window[:first]> ...  -> sheets of five shots, six pictures along each shot

The clip is a name of edit.json or a path. Used to look at each chosen moment before it goes in the edit list.
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clipio
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
clips = json.load(open(os.path.join(HERE, 'edit.json')))['clips']
prefix = sys.argv[1]
shots = []
for item in sys.argv[2:]:
    parts = item.split(':')
    name, step, window = parts[0], int(parts[1]), int(parts[2])
    entry = clips.get(name)
    path = os.path.join(HERE, entry['file']) if entry else name
    first = int(parts[3]) if len(parts) > 3 else (entry.get('first', 0) if entry else 0)
    shots.append((name, path, step, window, first))
tw, cols, per = 426, 6, 5
for page in range(0, len(shots), per):
    part = shots[page:page + per]
    rows = []
    for name, path, step, window, first in part:
        w, h, n, fps = clipio.info(path)
        th = tw * h // w
        row = Image.new('RGB', (cols * (tw + 2), th + 2), (70, 0, 70))
        draw = ImageDraw.Draw(row)
        for c in range(cols):
            s = step + (window - 1) * c // (cols - 1)
            frame = clipio.at_step(path, s - first, fps)
            row.paste(Image.fromarray(frame).resize((tw, th), Image.NEAREST), (c * (tw + 2), 0))
            draw.rectangle((c * (tw + 2), th - 12, c * (tw + 2) + 36, th), fill=(0, 0, 0))
            draw.text((c * (tw + 2) + 2, th - 12), str(s), fill=(255, 255, 0))
        draw.rectangle((40, th - 12, 260, th), fill=(0, 0, 0))
        draw.text((42, th - 12), '%s @%d +%d' % (os.path.basename(name), step, window), fill=(0, 255, 255))
        rows.append(row)
    sheet = Image.new('RGB', (rows[0].width, sum(r.height for r in rows)), (0, 0, 0))
    y = 0
    for r in rows:
        sheet.paste(r, (0, y))
        y += r.height
    out = '%s-%d.png' % (prefix, page // per + 1)
    sheet.save(out)
    print(out, sheet.size)
