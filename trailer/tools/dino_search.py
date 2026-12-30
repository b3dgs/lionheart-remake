"""dino_search.py -> the first enemy of 1-1 in the original mode killed by two forward strokes, never hurt

Follows the playtest of the game to step 410 (the hero lands in front of the enemy), runs on to a stop step, then two
strokes. Prints each try: hits (effect 7), hurts (effect 1), explosions (12) and the hearts at the end.
"""
import csv, os, subprocess, sys
H = os.path.dirname(os.path.abspath(__file__)); R = os.path.dirname(H)
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))) + '/game/src/main/resources/playtests/stage-1-1.json'
def run(stop, t1, gap, name='dino'):
    ev = ['410:right:1', '%d:right:0' % stop]
    for t in (t1, t1 + gap):
        ev += ['%d:attack:1' % t, '%d:right:1' % (t + 2), '%d:right:0' % (t + 12), '%d:attack:0' % (t + 12)]
    ev += ['%d:right:1' % (t1 + gap + 22)]
    script = R + '/scripts/%s.json' % name; log = R + '/probes/%s.csv' % name
    subprocess.run([sys.executable, H + '/mkscript.py', SRC, '410', '560', script, ','.join(ev)], check=True, capture_output=True)
    subprocess.run([H + '/probe.sh', log, '280x208', 'playtest=' + script, 'options="originalGame": true'], check=True, capture_output=True)
    rows = list(csv.DictReader(open(log)))
    f = lambda n: [int(r['step']) for r in rows if n in r['effects'].split() and int(r['step']) > 400]
    return f('7'), f('1'), f('12'), rows[-1]['hp']
if __name__ == '__main__':
    for stop in (418, 424, 430):
        for t1 in (stop + 2, stop + 10, stop + 18):
            print(stop, t1, run(stop, t1, 24), flush=True)
