"""structure.py -> the bars of the source: level, bands, onsets, bass note and chord colour of each bar

Prints one line per bar and saves music/open/chroma.npy (bars x 12) and music/open/bars.npy for the search of an opening.
"""
import os, sys, wave
import numpy as np

T = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
T8 = 60 / 176.0; BAR = 8 * T8; T0 = 0.4006
w = wave.open(T + '/music/src.wav'); sr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float64).reshape(-1, 2) / 32768.0
m = x.mean(axis=1)
side = (x[:, 0] - x[:, 1]) / 2
N = 8192; H = 1024
win = np.hanning(N)
frames = 1 + (len(m) - N) // H
f = np.fft.rfftfreq(N, 1 / sr)
names = ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B']
midi = 69 + 12 * np.log2(np.maximum(f, 1e-6) / 440.0)
pc = np.round(midi).astype(int) % 12
dev = np.abs(midi - np.round(midi))
mid = (f >= 110) & (f < 2000) & (dev < 0.3)
low = (f >= 35) & (f < 130) & (dev < 0.35)
S = np.zeros((frames, len(f)))
for i in range(frames):
    S[i] = np.abs(np.fft.rfft(m[i * H:i * H + N] * win))
tt = (np.arange(frames) * H + N / 2) / sr
bars = int((len(m) / sr - T0) / BAR)
out = []; chroma = np.zeros((bars * 2, 12))
bands = [(20, 150), (150, 600), (600, 2500), (2500, 8000), (8000, 16000)]
print('bar  time   rms   sub  lowm   mid  high   air  side  onsets  bass  chord')
on = np.load(T + '/music/onset.npy'); ofps = 22050 / 256.0
for b in range(bars):
    a = T0 + b * BAR; e = a + BAR
    seg = m[int(a * sr):int(e * sr)]
    rms = 20 * np.log10(np.sqrt((seg ** 2).mean()) + 1e-9)
    sd = 20 * np.log10(np.sqrt((side[int(a * sr):int(e * sr)] ** 2).mean()) + 1e-9)
    sel = (tt >= a) & (tt < e)
    P = (S[sel] ** 2).mean(axis=0)
    bd = [10 * np.log10(P[(f >= lo) & (f < hi)].sum() + 1e-12) for lo, hi in bands]
    o = on[int(a * ofps):int(e * ofps)]
    nb = int((o > 6 * np.median(on) + 1e-9).sum())
    for h in range(2):
        s2 = (tt >= a + h * BAR / 2) & (tt < a + (h + 1) * BAR / 2)
        P2 = (S[s2] ** 2).mean(axis=0)
        chroma[b * 2 + h] = [P2[mid & (pc == k)].sum() for k in range(12)]
    c = chroma[b * 2] + chroma[b * 2 + 1]
    bass = [P[low & (pc == k)].sum() for k in range(12)]
    top = np.argsort(c)[::-1][:4]
    print('%3d %6.2f %5.1f %5.1f %5.1f %5.1f %5.1f %5.1f %5.1f %5.1f  %-3s  %s' % (
        b, a, rms, bd[0], bd[1], bd[2], bd[3], bd[4], sd, o.max(), names[int(np.argmax(bass))],
        ' '.join('%s%.0f' % (names[k], 100 * c[k] / c.sum()) for k in top)))
    out.append([a, rms] + bd)
np.save(T + '/music/open/chroma.npy', chroma); np.save(T + '/music/open/bars.npy', np.array(out))
