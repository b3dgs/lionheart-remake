import numpy as np, wave
w = wave.open('music/mono22.wav'); sr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0
T = 60 / 176.0; ph = 0.0597
g = np.load('music/grid_on.npy'); nk = len(g)
edges = np.unique(np.geomspace(4, 1900, 28).astype(int))
feat = []
rms = []
for k in range(nk):
    a = int((ph + k * T) * sr); seg = x[a:a + int(T * sr)]
    S = np.abs(np.fft.rfft(seg * np.hanning(len(seg)), n=4096))
    feat.append([np.log1p(S[edges[i]:edges[i + 1]].mean() * 50) for i in range(len(edges) - 1)])
    rms.append(20 * np.log10(np.sqrt((seg ** 2).mean()) + 1e-9))
feat = np.array(feat); rms = np.array(rms)
np.save('music/grid_feat.npy', feat); np.save('music/grid_rms.npy', rms)
nov = np.zeros(nk); L = 16
for k in range(L, nk - L):
    nov[k] = np.abs(feat[k - L:k].mean(axis=0) - feat[k:k + L].mean(axis=0)).sum()
picked = []
for k in np.argsort(nov)[::-1]:
    if all(abs(k - p) > 12 for p in picked): picked.append(k)
    if len(picked) >= 30: break
for k in sorted(picked): print('boundary k=%4d t=%7.3f nov=%5.2f  (k-1)%%8=%d bar=%5.2f' % (k, ph + k * T, nov[k], (k - 1) % 8, (k - 1) / 8))
print()
for lo, hi in ((140, 156), (286, 300), (590, 616)):
    for k in range(lo, hi):
        print('k=%4d t=%7.3f pos=%d on=%6.0f rms=%6.1f' % (k, ph + k * T, (k - 1) % 8, g[k], rms[k]))
    print()
