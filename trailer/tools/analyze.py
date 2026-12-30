import sys, wave, numpy as np
path = sys.argv[1]
w = wave.open(path); sr = w.getframerate(); n = w.getnframes()
x = np.frombuffer(w.readframes(n), dtype=np.int16).astype(np.float32) / 32768.0
if w.getnchannels() == 2: x = x.reshape(-1, 2).mean(axis=1)
N = 1024; H = 256
win = np.hanning(N).astype(np.float32)
frames = 1 + (len(x) - N) // H
idx = np.arange(N)[None, :] + H * np.arange(frames)[:, None]
S = np.abs(np.fft.rfft(x[idx] * win, axis=1))
fps = sr / H
logS = np.log1p(100 * S)
flux = np.maximum(logS[1:] - logS[:-1], 0).sum(axis=1)
flux = np.concatenate([[0], flux])
# local normalise
k = int(fps * 0.5)
ma = np.convolve(flux, np.ones(k) / k, mode='same')
on = np.maximum(flux - ma, 0)
np.save('music/onset.npy', on); np.save('music/flux.npy', flux)
# tempo by autocorrelation on windows
def tempo(seg):
    seg = seg - seg.mean()
    ac = np.correlate(seg, seg, mode='full')[len(seg) - 1:]
    lo = int(fps * 60 / 220); hi = int(fps * 60 / 50)
    lags = np.arange(lo, hi)
    best = lags[np.argsort(ac[lo:hi])[::-1][:6]]
    return [(round(60 * fps / l, 1), round(float(ac[l] / ac[0]), 3)) for l in best]
for a, b in [(0, 50), (50, 100), (100, 160), (160, 206), (204, 240), (240, 280), (276, 312)]:
    print('tempo', a, b, tempo(on[int(a * fps):int(b * fps)]))
# energy per second in bands
freqs = np.fft.rfftfreq(N, 1 / sr)
bands = [(0, 150), (150, 600), (600, 2500), (2500, 11025)]
P = S ** 2
print('sec  rms_db  low  lowmid  mid  high  onsets')
sec = int(fps)
for s in range(0, int(frames / fps), 2):
    seg = P[int(s * fps):int((s + 2) * fps)]
    tot = 10 * np.log10(seg.mean() + 1e-12)
    bs = [10 * np.log10(seg[:, (freqs >= a) & (freqs < b)].mean() + 1e-12) for a, b in bands]
    o = on[int(s * fps):int((s + 2) * fps)]
    print(f'{s:4d} {tot:6.1f} ' + ' '.join(f'{v:6.1f}' for v in bs) + f' {o.mean():7.2f} {o.max():7.1f}')
