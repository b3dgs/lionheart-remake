"""action.py <probe.csv> [from to]  -> the action of a stage, from the log of probe.sh

Prints the runs of strokes of the hero with the effects asked around them, the hurts, and the steps where the number
of actors drops (an enemy or a shot gone). Used to choose the moments of the trailer.
"""
import csv, sys

rows = list(csv.DictReader(open(sys.argv[1])))
lo = int(sys.argv[2]) if len(sys.argv) > 2 else 0
hi = int(sys.argv[3]) if len(sys.argv) > 3 else len(rows)
out = []
i = lo
while i < min(hi, len(rows)):
    r = rows[i]
    if r['pose'].startswith('stroke') or r['pose'] == 'fly-attack':
        j = i
        fx = set()
        while j < len(rows) and (rows[j]['pose'].startswith('stroke') or rows[j]['pose'] == 'fly-attack'):
            fx.update(rows[j]['effects'].split())
            j += 1
        out.append((i + 1, '%s %d steps fx %s' % (r['pose'], j - i, ' '.join(sorted(fx, key=int)))))
        i = j
    else:
        i += 1
for i in range(max(lo, 1), min(hi, len(rows))):
    if int(rows[i]['hp']) < int(rows[i - 1]['hp']):
        out.append((i + 1, 'HURT hp %s' % rows[i]['hp']))
    if int(rows[i]['actors']) < int(rows[i - 1]['actors']):
        out.append((i + 1, 'actors %s>%s fx %s' % (rows[i - 1]['actors'], rows[i]['actors'], rows[i]['effects'])))
    if rows[i]['boss'] != rows[i - 1]['boss']:
        out.append((i + 1, 'BOSS switch'))
for step, text in sorted(out):
    print(step, text, 'x', rows[step - 1]['x'], 'y', rows[step - 1]['y'])
