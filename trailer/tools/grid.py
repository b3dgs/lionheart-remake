import numpy as np, wave
w = wave.open('music/mono22.wav'); sr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0
N = 1024; H = 64
win = np.hanning(N).astype(np.float32)
frames = 1 + (len(x) - N) // H
fps = sr / H
flux = np.zeros(frames, dtype=np.float32)
prev = None
B = 4096
for s in range(0, frames, B):
    idx = np.arange(N)[None, :] + H * np.arange(s, min(s + B, frames))[:, None]
    S = np.log1p(100 * np.abs(np.fft.rfft(x[idx] * win, axis=1))).astype(np.float32)
    if prev is not None: S2 = np.vstack([prev, S])
    else: S2 = np.vstack([S[:1], S])
    flux[s:s + len(S)] = np.maximum(S2[1:] - S2[:-1], 0).sum(axis=1)
    prev = S[-1:]
k = int(fps * 0.3)
on = np.maximum(flux - np.convolve(flux, np.ones(k) / k, mode='same'), 0)
np.save('music/onset_hi.npy', on)
t = np.arange(frames) / fps + N / 2 / sr
dur = t[-1]
best = []
for T in np.arange(0.3380, 0.3430, 0.000005):
    # phase histogram
    ph = (t % T) / T
    nb = 40
    h = np.bincount((ph * nb).astype(int) % nb, weights=on, minlength=nb)
    best.append((h.max() / h.mean(), T, h.argmax() / nb * T))
best.sort(reverse=True)
for b in best[:8]: print('score %.3f T %.6f bpm8th %.3f phase %.4f' % (b[0], b[1], 60 / b[1], b[2]))
