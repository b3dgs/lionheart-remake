"""deck.py <cut step> <steps> <events> [name]  -> the metal dragon 6-e played by its playtest up to a step, then own inputs

Prints the runs of poses of the hero after the cut, with his place and the effects heard: to look for a way to stand and
walk on the deck. Events as mkscript.py. The camera holds the hero as in the 320 view (hold=320), as the route needs.
"""
import csv, os, subprocess, sys

here = os.path.dirname(os.path.abspath(__file__))
root = os.path.dirname(here)
cut, steps, events = sys.argv[1], sys.argv[2], sys.argv[3]
name = sys.argv[4] if len(sys.argv) > 4 else 'deck'
repo = os.environ.get('REPO', os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
source = os.environ.get('SOURCE', os.path.join(repo, 'game/src/main/resources/playtests/stage-6-e.json'))
script = os.path.join(root, 'scripts', name + '.json')
log = os.path.join(root, 'probes', name + '.csv')
subprocess.run([sys.executable, os.path.join(here, 'mkscript.py'), source, cut, steps, script, events], check=True,
               capture_output=True)
subprocess.run([os.path.join(here, 'probe.sh'), log, '426x240', 'playtest=' + script, 'hold=320'], check=True,
               capture_output=True)
rows = list(csv.DictReader(open(log)))
start = None
for i, r in enumerate(rows):
    if int(r['step']) < int(cut) - 5:
        continue
    if start is None or r['pose'] != rows[start]['pose']:
        if start is not None:
            a = rows[start]
            fx = sorted({e for q in rows[start:i] for e in q['effects'].split()}, key=int)
            print('%5s-%5s %-16s x %s>%s y %s>%s hp %s fx %s' % (a['step'], rows[i - 1]['step'], a['pose'], a['x'],
                                                                  rows[i - 1]['x'], a['y'], rows[i - 1]['y'], a['hp'],
                                                                  ' '.join(fx)))
        start = i
a = rows[start]
print('%5s-%5s %-16s x %s>%s y %s>%s hp %s' % (a['step'], rows[-1]['step'], a['pose'], a['x'], rows[-1]['x'], a['y'],
                                               rows[-1]['y'], rows[-1]['hp']))
