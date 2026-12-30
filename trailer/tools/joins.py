"""joins.py <wav> <second> [second...] -> is a join heard as a click or a hole?

Around each time: the highest 1 ms frame of the band above 6 kHz against the median of the 300 ms around it (a click
shows as a frame far above), and the level of the low band and of the rest in frames of 40 ms (a hole or a bump shows).
"""
import sys, wave
import numpy as np

w = wave.open(sys.argv[1]); sr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float64).reshape(-1, 2) / 32768.0
m = x.mean(axis=1)


def band(sig, lo, hi):
    X = np.fft.rfft(sig); f = np.fft.rfftfreq(len(sig), 1 / sr); X[(f < lo) | (f >= hi)] = 0
    return np.fft.irfft(X, len(sig))


def db(v):
    return 10 * np.log10(v + 1e-12)


for t in [float(v) for v in sys.argv[2:]]:
    a = max(0, int((t - 0.32) * sr)); seg = m[a:int((t + 0.32) * sr)]
    hi = band(seg, 6000, 22050); n = sr // 1000
    e = db((hi[:len(hi) // n * n].reshape(-1, n) ** 2).mean(axis=1))
    c = int((t * sr - a) / n)
    near = e[max(0, c - 40):c + 40]; ref = np.median(e[max(0, c - 150):c + 150])
    lo = band(seg, 30, 250); rest = seg - lo; k = int(0.04 * sr)
    el = db((lo[:len(lo) // k * k].reshape(-1, k) ** 2).mean(axis=1))
    er = db((rest[:len(rest) // k * k].reshape(-1, k) ** 2).mean(axis=1))
    print('%7.3f s  above 6 kHz: highest frame %+.1f dB over the median, at %+d ms' % (t, near.max() - ref, int(np.argmax(near)) + max(0, c - 40) - c))
    print('   low  ' + ' '.join('%5.1f' % v for v in el))
    print('   rest ' + ' '.join('%5.1f' % v for v in er))
