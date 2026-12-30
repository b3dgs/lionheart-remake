"""best.py <probe.csv> <window steps> [count] [from] [to]  -> the windows of a take with the most action

Score of a step: enemies hit and explosions count most, then the strokes and the moves (jump, slide, swing, climb);
a hurt, a death or a restart of the hero rule a window out. From the log of probe.sh.
"""
import csv, sys

HIT = {'7', '21', '25', '32', '37', '46', '47', '55', '68'}
BOOM = {'12'}
MOVES = {'jump': 0.4, 'slide': 0.6, 'swing': 0.6, 'climb': 0.3, 'hang': 0.2, 'fly-attack': 1.0, 'run': 0.2, 'fly': 0.2,
         'ride': 0.2, 'stand': -0.3, 'ready': -0.2, 'kneel': -0.2, 'totter': -0.4, 'happy': -0.5}

rows = list(csv.DictReader(open(sys.argv[1])))
window = int(sys.argv[2])
count = int(sys.argv[3]) if len(sys.argv) > 3 else 8
lo = int(sys.argv[4]) if len(sys.argv) > 4 else 0
hi = int(sys.argv[5]) if len(sys.argv) > 5 else len(rows)
score = []
bad = []
for i, r in enumerate(rows):
    fx = set(r['effects'].split())
    s = MOVES.get(r['pose'], 0.0)
    if r['pose'].startswith('stroke'):
        s += 1.0
    s += 4.0 * len(fx & HIT) + 4.0 * len(fx & BOOM)
    if i > 0:
        s += min(1.0, abs(int(r['x']) - int(rows[i - 1]['x'])) / 4.0) * 0.3
    b = r['pose'] == 'die' or '1' in fx or '13' in fx or (i > 0 and r['restarts'] != rows[i - 1]['restarts'])
    score.append(s)
    bad.append(1 if b else 0)
best = []
total = sum(score[lo:lo + window])
nbad = sum(bad[lo:lo + window])
for start in range(lo, min(hi, len(rows)) - window):
    if nbad == 0:
        best.append((total, start))
    total += score[start + window] - score[start]
    nbad += bad[start + window] - bad[start]
best.sort(reverse=True)
chosen = []
for total, start in best:
    if all(abs(start - c) >= window for _, c in chosen):
        chosen.append((total, start))
        if len(chosen) == count:
            break
for total, start in sorted(chosen, key=lambda c: c[1]):
    w = rows[start:start + window]
    hits = sum(len(set(r['effects'].split()) & HIT) for r in w)
    booms = sum(len(set(r['effects'].split()) & BOOM) for r in w)
    strokes = len({(i) for i in range(1, len(w)) if w[i]['pose'].startswith('stroke') and w[i - 1]['pose'] != w[i]['pose']})
    poses = sorted({r['pose'] for r in w})
    print('%6d  score %5.0f  hits %d explosions %d strokes %d  x %s>%s  %s' % (start + 1, total, hits, booms, strokes, w[0]['x'],
                                                                        w[-1]['x'], ' '.join(poses)))
