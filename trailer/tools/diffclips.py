"""diffclips.py <clip a> <clip b> <every steps> [from] [to]  -> how much two takes of the same run differ, step by step

Prints, for each step looked at, the number of pixels that differ and the largest difference of a channel.
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import clipio
import numpy as np

a, b, every = sys.argv[1], sys.argv[2], int(sys.argv[3])
w, h, n, fps = clipio.info(a)
lo = int(sys.argv[4]) if len(sys.argv) > 4 else 0
hi = int(sys.argv[5]) if len(sys.argv) > 5 else int(n * 50 / fps) - 1
for step in range(lo, hi + 1, every):
    fa = clipio.at_step(a, step, fps).astype(int)
    fb = clipio.at_step(b, step, fps).astype(int)
    d = np.abs(fa - fb).max(axis=2)
    print('%5d  pixels %6d  largest %3d' % (step, int((d > 0).sum()), int(d.max())))
