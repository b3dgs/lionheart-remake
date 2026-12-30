import numpy as np, wave
w = wave.open('music/mono22.wav'); sr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0
on = np.load('music/onset_hi.npy'); H = 64; N = 1024; fps = sr / H
T = 60 / 176.0; ph = 0.0597
def at(tt):
    i = int(round((tt - N / 2 / sr) * fps)); a = max(i - 6, 0)
    return on[a:i + 7].max() if i + 7 < len(on) else 0
nk = int((len(x) / sr - ph) / T)
g = np.array([at(ph + k * T) for k in range(nk)])
np.save('music/grid_on.npy', g)
for m in (3, 4, 6, 8, 12, 16, 24):
    prof = [g[np.arange(r, nk, m)].mean() for r in range(m)]
    print(m, ' '.join('%5.0f' % p for p in prof))
# low band energy per grid step
N2 = 4096
def spec(tt, d):
    a = int(tt * sr); seg = x[a:a + int(d * sr)]
    if len(seg) < 2048: return None
    S = np.abs(np.fft.rfft(seg * np.hanning(len(seg)), n=8192))
    return S
# novelty at bar candidates: compare mean spectrum 12 steps before/after each step
feat = []
for k in range(nk):
    a = int((ph + k * T) * sr); seg = x[a:a + int(T * sr)]
    S = np.abs(np.fft.rfft(seg * np.hanning(len(seg)), n=4096))
    # 24 log bands
    edges = np.geomspace(3, 1900, 25).astype(int)
    feat.append([np.log1p(S[edges[i]:edges[i + 1]].mean() * 50) for i in range(24)])
feat = np.array(feat); np.save('music/grid_feat.npy', feat)
nov = np.zeros(nk)
L = 24
for k in range(L, nk - L):
    a = feat[k - L:k].mean(axis=0); b = feat[k:k + L].mean(axis=0)
    nov[k] = np.abs(a - b).sum()
order = np.argsort(nov)[::-1]
picked = []
for k in order:
    if all(abs(k - p) > 18 for p in picked): picked.append(k)
    if len(picked) >= 28: break
for k in sorted(picked): print('boundary k=%4d t=%7.3f nov=%.2f  k%%12=%d k%%24=%d' % (k, ph + k * T, nov[k], k % 12, k % 24))
