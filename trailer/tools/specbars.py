"""specbars.py <wav> <out.png> <from s> <to s> [t0 of bar lines] [first bar number] -> spectrogram, log frequencies, bar lines

A line at each bar, a tick at each eighth, the number of the bar on top: to see where notes start and what is held
across a cut.
"""
import sys, wave
import numpy as np
from PIL import Image, ImageDraw

path, out, a, b = sys.argv[1], sys.argv[2], float(sys.argv[3]), float(sys.argv[4])
t0 = float(sys.argv[5]) if len(sys.argv) > 5 else 0.4006
first = int(sys.argv[6]) if len(sys.argv) > 6 else 0
T8 = 60 / 176.0; BAR = 8 * T8
w = wave.open(path); sr = w.getframerate(); ch = w.getnchannels()
w.setpos(max(0, int(a * sr)))
x = np.frombuffer(w.readframes(int((b - a) * sr)), dtype=np.int16).astype(np.float64) / 32768.0
if ch == 2:
    x = x.reshape(-1, 2).mean(axis=1)
N = 4096; W = 1800; HGT = 640
H = max(64, int(len(x) / W))
win = np.hanning(N)
x = np.concatenate([np.zeros(N // 2), x, np.zeros(N)])
cols = (len(x) - N) // H
f = np.fft.rfftfreq(N, 1 / sr)
edges = np.geomspace(35, 18000, HGT + 1)
img = np.zeros((HGT, cols))
for i in range(cols):
    S = np.abs(np.fft.rfft(x[i * H:i * H + N] * win)) ** 2
    cs = np.concatenate([[0], np.cumsum(S)])
    lo = np.searchsorted(f, edges[:-1]); hi = np.maximum(np.searchsorted(f, edges[1:]), lo + 1)
    img[:, i] = (cs[hi] - cs[lo]) / (hi - lo)
db = 10 * np.log10(img + 1e-12)
top = np.percentile(db, 99.7)
v = np.clip((db - (top - 75)) / 75, 0, 1)[::-1]
rgb = np.stack([np.clip(3 * v - 1, 0, 1), np.clip(3 * v - 2, 0, 1) + 0.35 * np.clip(3 * v, 0, 1) * (v < 0.34), np.clip(1.5 * v, 0, 1) * (v < 0.67) + np.clip(3 * v - 2, 0, 1)], axis=2)
im = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)).convert('RGB')
big = Image.new('RGB', (cols + 60, HGT + 30), (0, 0, 0)); big.paste(im, (60, 30))
d = ImageDraw.Draw(big)
for hz in [50, 100, 200, 400, 800, 1600, 3200, 6400, 12800]:
    y = 30 + HGT - int(np.log(hz / 35) / np.log(18000 / 35) * HGT)
    d.line([(52, y), (60, y)], fill=(200, 200, 200)); d.text((2, y - 5), str(hz), fill=(200, 200, 200))
k = int(np.ceil((a - t0) / T8 - 1e-6))
while t0 + k * T8 < b:
    t = t0 + k * T8
    xx = 60 + int((t - a) * sr / H)
    if k % 8 == 0:
        d.line([(xx, 14), (xx, 30 + HGT)], fill=(255, 255, 255))
        d.text((xx + 3, 1), 'bar %d  %.2f s' % (first + k // 8, t), fill=(255, 255, 0))
    else:
        d.line([(xx, 22), (xx, 30)], fill=(160, 160, 160))
    k += 1
big.save(out)
print(out, big.size)
