import numpy as np, wave, json
w = wave.open('music/mono22.wav'); sr = w.getframerate()
on = np.load('music/onset_hi.npy'); H = 64; N = 1024; fps = sr / H
t = np.arange(len(on)) / fps + N / 2 / sr
T8 = 60 / 176.0; BAR = 8 * T8; t0 = 0.4006
THR = 28
START = t0 + 72 * BAR
def peaks(a, b, thr):
    out = []
    i0, i1 = int((a - N / 2 / sr) * fps), int((b - N / 2 / sr) * fps)
    seg = on[i0:i1]
    win = int(fps * 0.12)
    for i in range(win, len(seg) - win):
        if seg[i] >= thr and seg[i] == seg[i - win:i + win + 1].max():
            out.append((t[i0 + i], seg[i]))
    return out
res = []
for (b0, b1) in ((72, 116),):
    for tt, v in peaks(t0 + b0 * BAR, t0 + b1 * BAR, THR):
        bar = (tt - t0) / BAR
        e = (tt - t0) / T8
        res.append((tt, tt - START, bar, v))
cur = None
for tt, tr, bar, v in res:
    b = int(bar + 0.02)
    if b != cur:
        cur = b; print('\n bar %d (trailer %.3f):' % (b, t0 + b * BAR - START), end=' ')
    print('%.2f[%d]' % ((bar - b) * 8, v), end=' ')
print()
json.dump([{'src': round(float(a), 4), 't': round(float(b), 4), 'bar': round(float(c), 3), 'v': round(float(d), 1)} for a, b, c, d in res], open('music/hits.json', 'w'))
