"""trial.py <playtest of the stage> <steps> <events> [size] [extra rec args...]  -> runs own inputs on a stage, prints the fight

events: "step:action:down,..." as mkscript.py. Prints, every few steps, the hero and the actors of the types given in
TYPES (environment, comma separated; default 28,25 the big spider and its head).
"""
import csv, os, subprocess, sys

here = os.path.dirname(os.path.abspath(__file__))
root = os.path.dirname(here)
source, steps, events = sys.argv[1], sys.argv[2], sys.argv[3]
size = sys.argv[4] if len(sys.argv) > 4 else '426x240'
extra = sys.argv[5:]
name = os.environ.get('TRIAL', 'trial')
script = os.path.join(root, 'scripts', name + '.json')
log = os.path.join(root, 'probes', name + '.csv')
actors = os.path.join(root, 'probes', name + '.actors')
subprocess.run([sys.executable, os.path.join(here, 'mkscript.py'), source, '0', steps, script, events], check=True,
               capture_output=True)
subprocess.run([os.path.join(here, 'probe.sh'), log, size, 'playtest=' + script, 'actors=' + actors] + extra, check=True,
               capture_output=True)
if os.environ.get('QUIET'):
    sys.exit(0)
types = set(os.environ.get('TYPES', '28,25').split(','))
every = int(os.environ.get('EVERY', '10'))
rows = list(csv.DictReader(open(log)))
lines = open(actors).read().splitlines()
for r, line in zip(rows, lines):
    step = int(r['step'])
    fx = r['effects']
    if step % every == 0 or fx.strip() not in ('', '6', '2'):
        found = [a for a in line.split(';', 1)[1].split() if a.split(':')[0] in types]
        print('%4s hero %s,%s %-16s hp%s fx[%s]  %s' % (r['step'], r['x'], r['y'], r['pose'], r['hp'], fx, ' '.join(found)))
