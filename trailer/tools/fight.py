"""fight.py: runs own inputs on a stage and measures a fight, for the search of a route of the trailer.

run(source playtest, steps, events, name, body type, head type) -> dict with the steps of the hits (effect 7), of the
hurts of the hero (effect 1), the step where the body dies, the smallest distance from the hero to the head (head
middle minus hero, pixels: positive when the hero stays at its left) and the last place of the hero.
"""
import csv, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)


def run(source, steps, events, name='fight', body='28', head='25', size='426x240', extra=()):
    script = os.path.join(ROOT, 'scripts', name + '.json')
    log = os.path.join(ROOT, 'probes', name + '.csv')
    actors = os.path.join(ROOT, 'probes', name + '.actors')
    subprocess.run([sys.executable, os.path.join(HERE, 'mkscript.py'), source, '0', str(steps), script, events],
                   check=True, capture_output=True)
    subprocess.run([os.path.join(HERE, 'probe.sh'), log, size, 'playtest=' + script, 'actors=' + actors] + list(extra),
                   check=True, capture_output=True)
    rows = list(csv.DictReader(open(log)))
    lines = open(actors).read().splitlines()
    result = {'hits': [], 'hurts': [], 'dead': None, 'gap': 9999, 'poses': []}
    last = None
    for r, line in zip(rows, lines):
        step = int(r['step'])
        fx = r['effects'].split()
        if '7' in fx:
            result['hits'].append(step)
        if '1' in fx or '13' in fx:
            result['hurts'].append(step)
        if r['pose'] != last:
            result['poses'].append('%d:%s' % (step, r['pose']))
            last = r['pose']
        for a in line.split(';', 1)[1].split():
            t, x, y, hp = a.split(':')
            if t == body and 'd' in hp and result['dead'] is None:
                result['dead'] = step
            if t == head:
                result['gap'] = min(result['gap'], int(x) - int(r['x']))
    result['x'] = int(rows[-1]['x'])
    result['hp'] = int(rows[-1]['hp'])
    return result


def strokes(starts, direction='right', hold=9):
    return ','.join('%d:attack:1,%d:%s:1,%d:%s:0,%d:attack:0' % (s, s + 1, direction, s + hold, direction, s + hold)
                    for s in starts)
