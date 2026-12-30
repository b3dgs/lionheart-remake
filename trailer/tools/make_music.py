"""Cut, restore and level the music of the trailer.

usage: make_music.py [--opening cut|hit|drone|first] [--out music/trailer.wav] [source.mp3]

Source: the MP3 sketch (128 kb/s, low-pass at 16 kHz). The trailer uses the source from bar 72 (196.764 s) to its end.
Restoration: spectral band replication, the 12-16 kHz band copied to 16-20 kHz along the slope of the spectrum
(what the MP3 encoder removed), then the level set for -14 LUFS.

Bar 72 is the sixth bar of a phrase of eight (67 to 74): a held chord of strings, already sounding. The opening says how
the trailer comes into it. Every opening keeps the length and the bars of the trailer: only the first bars change, the
big hit stays at bar 75 + 5 eighths, so the edit list is the same for all.

  cut    bars 72, 73, 74: the source from bar 72, faded in over 1.6 s (the first cut of the trailer)
  hit    bars 67a + 72b, 73, 74: the cymbal and the chord that open the phrase at bar 67, for half a bar, then the piece
  drone  bars 66, 67, 74: the dark bar that ends the breakdown, faded in, the hit of bar 67 one bar in, then bar 74
  stab   no opening: the trailer starts on the chord struck at bar 75 (3 min 24.9 s), 8.131 s shorter;
         the edit list has to start there too ("start_bar": 74.9814)
  first  bars 0 (+3 semitones), 73, 74: the first bar of the piece, moved from G to the key of this part (A sharp)
"""
import argparse, json, os, subprocess, tempfile, wave
import numpy as np

T = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ap = argparse.ArgumentParser()
ap.add_argument('source', nargs='?')
ap.add_argument('--opening', default='cut', choices=['cut', 'hit', 'drone', 'first', 'stab'])
ap.add_argument('--out', default=T + '/music/trailer.wav')
args = ap.parse_args()
if args.source or not os.path.exists(T + '/music/src.wav'):
    source = args.source or T + '/music/src.mp3'
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', source, '-ar', '44100', '-ac', '2', T + '/music/src.wav'], check=True)
T8 = 60 / 176.0          # one eighth note, seconds
BAR = 8 * T8             # one bar
T0 = 0.4006              # first downbeat of the source
START_BAR = 72
START = T0 + START_BAR * BAR
FADE_IN = 1.6            # seconds, opening "cut"
GAIN_DB = 2.0
FIRST_DB = 3.0           # opening "first": its bar is 4 dB under the bars that follow in the source

w = wave.open(T + '/music/src.wav'); sr = w.getframerate()
src = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float64).reshape(-1, 2) / 32768.0
N72 = int(round(START * sr))


def at(bar, eighths=0.0):
    """Sample of the source at a bar and eighths, on the grid of bar 72 (so a whole number of bars is exact)."""
    return N72 + int(round(((bar - START_BAR) * BAR + eighths * T8) * sr))


def low(sig, hz=250.0):
    """The band under hz, zero phase."""
    X = np.fft.rfft(sig, axis=0)
    f = np.fft.rfftfreq(len(sig), 1 / sr)
    X[f >= hz] = 0
    return np.fft.irfft(X, len(sig), axis=0)


def laws(r, n):
    """Gains of a crossfade of n samples that keeps the power of two signals of correlation r."""
    phi = np.linspace(0, np.pi / 2, n)
    r = float(np.clip(r, -0.5, 1.0))
    norm = np.sqrt(1 + 2 * r * np.cos(phi) * np.sin(phi))
    return np.cos(phi) / norm, np.sin(phi) / norm


def splice(a0, b0, k, fade, search=0.0, name=''):
    """Stream a (source sample a0 at trailer sample 0) up to trailer sample k, then stream b (source b0 at sample 0).

    The crossfade is the last 'fade' seconds before k. With 'search' seconds, stream a moves by a few milliseconds to
    put its low band in phase with stream b (two takes of the same held chord: their bass would cancel otherwise).
    Low band and the rest are faded apart, each along the law of its own correlation. Returns the samples 0 to k and
    the move of stream a, in samples.
    """
    n = int(fade * sr); pad = 2048
    B = src[b0 + k - n - pad:b0 + k + pad]
    best = (-2.0, 0)
    if search:
        bl = low(B[pad:pad + n].mean(axis=1))
        for d in range(-int(search * sr), int(search * sr) + 1):
            al = low(src[a0 + d + k - n:a0 + d + k].mean(axis=1))
            c = float((al * bl).sum() / (np.sqrt((al ** 2).sum() * (bl ** 2).sum()) + 1e-12))
            if c > best[0]:
                best = (c, d)
    d = best[1]
    A = src[a0 + d + k - n - pad:a0 + d + k + pad]
    Al, Bl = low(A), low(B)
    Ah, Bh = A - Al, B - Bl
    seg = slice(pad, pad + n)

    def corr(u, v):
        u = u[seg].mean(axis=1); v = v[seg].mean(axis=1)
        return float((u * v).sum() / (np.sqrt((u ** 2).sum() * (v ** 2).sum()) + 1e-12))
    rl, rh = corr(Al, Bl), corr(Ah, Bh)
    gl, gh = laws(rl, n), laws(rh, n)
    mix = Al[seg] * gl[0][:, None] + Bl[seg] * gl[1][:, None] + Ah[seg] * gh[0][:, None] + Bh[seg] * gh[1][:, None]
    out = np.concatenate([src[a0 + d:a0 + d + k - n], mix])
    print('join %s at %.3f s: fade %d ms, stream moved %.1f ms, correlation low %.2f rest %.2f' % (
        name, k / sr, n * 1000 // sr, d * 1000.0 / sr, rl, rh))
    return out, d


def transposed(a, b, semitones):
    """The source between two samples, moved by semitones at the same speed (rubberband), its attack put back in place."""
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', T + '/music/src.wav', '-af',
                        'rubberband=pitch=%.7f:pitchq=quality:transients=crisp:channels=together' % (2 ** (semitones / 12.0)),
                        tmp + '/t.wav'], check=True)
        v = wave.open(tmp + '/t.wav')
        y = np.frombuffer(v.readframes(v.getnframes()), dtype=np.int16).astype(np.float64).reshape(-1, 2) / 32768.0

    def attack(sig):
        e = np.abs(sig[:sr].mean(axis=1))
        return int(np.argmax(e > 0.25 * e.max()))
    shift = attack(y) - attack(src)
    print('transposed %+d semitones: attack moved by %.1f ms, put back' % (semitones, shift * 1000.0 / sr))
    return y[a + shift:b + shift]


body = src[N72:]
STAB = 8.131             # seconds after bar 72: 20 ms before the chord struck at bar 75, 1.76 s before the big hit
if args.opening == 'stab':
    body = x = src[N72 + int(round(STAB * sr)):].copy()
    # the hiss that rises through bars 73 and 74 is still falling here, without its start: taken down above 5 kHz,
    # 16 dB at first, back to the source at 1.6 s, before the big hit; the chord itself has nothing up there
    m = int(2.0 * sr)
    X = np.fft.rfft(x[:m], axis=0)
    f = np.fft.rfftfreq(m, 1 / sr)
    X *= np.clip((f - 4500) / 1000.0, 0, 1)[:, None]
    high = np.fft.irfft(X, m, axis=0)
    u = np.clip((np.arange(m) / sr - 0.5) / 1.1, 0, 1)
    g = 10 ** (-16 * (1 - u * u * (3 - 2 * u)) / 20)
    x[:m] += high * (g - 1)[:, None]
    # the chord is struck 20 ms in: those 20 ms rise from nothing
    n = int(0.02 * sr)
    fade = np.sin(np.linspace(0, np.pi / 2, n)) ** 2
elif args.opening == 'cut':
    x = body.copy()
    n = int(FADE_IN * sr)
    fade = np.sin(np.linspace(0, np.pi / 2, n)) ** 2
elif args.opening == 'hit':
    # the hit of bar 67 for half a bar, then the second half of bar 72: the same chord, struck again there by the piece
    k = int(round(4 * T8 * sr))
    head, d = splice(at(67), N72, k, 0.09, search=0.0095, name='67a to 72b')
    x = np.concatenate([head, body[k:]])
    n = int(0.002 * sr)
    fade = np.sin(np.linspace(0, np.pi / 2, n)) ** 2
elif args.opening == 'drone':
    # bar 66 and 67 as they follow each other in the piece, then bar 74 at the bar line, where the chord is struck again
    k = int(round(2 * BAR * sr))
    head, d = splice(at(66), at(74) - k, k, 0.03, name='67 to 74')
    x = np.concatenate([head, body[k:]])
    n = int(1.5 * sr)
    fade = np.sin(np.linspace(0, np.pi / 2, n)) ** 2
else:
    # bar 0 of the piece three semitones up, then bar 73 at the bar line: no chord in common, a short crossfade
    k = int(round(BAR * sr))
    first = transposed(at(0), at(1) + 4096, 3) * 10 ** (FIRST_DB / 20)
    n2 = int(0.04 * sr)
    g = laws(0.0, n2)
    mix = first[k - n2:k] * g[0][:, None] + body[k - n2:k] * g[1][:, None]
    print('join bar 0 to 73 at %.3f s: fade %d ms' % (k / sr, n2 * 1000 // sr))
    x = np.concatenate([first[:k - n2], mix, body[k:]])
    n = int(0.004 * sr)
    fade = np.sin(np.linspace(0, np.pi / 2, n)) ** 2
assert len(x) == len(body), (len(x), len(body))


def sbr(ch):
    """Copy 12-16 kHz to 16-20 kHz, 4 dB lower at 16 kHz and falling 1 dB per kHz."""
    N = 2048; H = N // 4
    win = np.hanning(N + 1)[:N]
    pad = np.concatenate([np.zeros(N), ch, np.zeros(N)])
    out = np.zeros_like(pad); norm = np.zeros_like(pad)
    f = np.fft.rfftfreq(N, 1 / sr)
    # a whole number of cycles per hop, or the frames cancel each other: a multiple of N / H bins
    shift = int(round(4000 / (sr / N) / 4)) * 4
    s = np.where((f >= 12000) & (f < 16000))[0]
    dst = s + shift
    gain_db = -4.0 - (f[dst] - 16000) / 1000.0
    # the copy comes in over 15.6-16.2 kHz, where the encoder's filter falls
    ramp = np.clip((f[dst] - 15600) / 600.0, 0, 1)
    g = 10 ** (gain_db / 20) * ramp
    for i in range(0, len(pad) - N, H):
        X = np.fft.rfft(pad[i:i + N] * win)
        Y = X.copy()
        Y[dst] += X[s] * g
        out[i:i + N] += np.fft.irfft(Y) * win
        norm[i:i + N] += win ** 2
    return (out / np.maximum(norm, 1e-9))[N:N + len(ch)]


y = np.stack([sbr(x[:, 0]), sbr(x[:, 1])], axis=1)
y *= 10 ** (GAIN_DB / 20)
y[:n] *= fade[:, None]
n = int(0.8 * sr)
y[-n:] *= np.cos(np.linspace(0, np.pi / 2, n))[:, None] ** 2
print('opening %s  peak dBFS %.2f' % (args.opening, 20 * np.log10(np.abs(y).max())), 'length %.3f s' % (len(y) / sr))
# TPDF dither to 16 bits
rng = np.random.default_rng(1)
d = (rng.random(y.shape) - rng.random(y.shape)) / 32768.0
pcm = np.clip(np.round((y + d) * 32767.0), -32768, 32767).astype(np.int16)
o = wave.open(args.out, 'w'); o.setnchannels(2); o.setsampwidth(2); o.setframerate(sr); o.writeframes(pcm.tobytes()); o.close()
if os.path.abspath(args.out) == os.path.abspath(T + '/music/trailer.wav'):
    if args.opening == 'stab':
        START_BAR += STAB / BAR; START += STAB
    cues = {'bar_seconds': BAR, 'eighth_seconds': T8, 'start_bar': START_BAR, 'source_start': START,
            'length': len(y) / sr, 'opening': args.opening,
            'sections': {'intro': 72, 'stabs': 75, 'build': 79, 'full': 83, 'full2': 87, 'melody': 92, 'stabs2': 100,
                         'finale': 106, 'outro': 108, 'end': 113.25}}
    json.dump(cues, open(T + '/music/cues.json', 'w'), indent=1)
