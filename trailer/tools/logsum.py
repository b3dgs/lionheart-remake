import csv, glob, os, sys
for f in sorted(glob.glob('clips/full/*.csv')):
    rows = list(csv.DictReader(open(f)))
    if not rows: print(os.path.basename(f), 'EMPTY'); continue
    hurts = []; boss = None; restarts = []; prev = rows[0]
    for r in rows[1:]:
        if int(r['hp']) < int(prev['hp']): hurts.append(int(r['step']))
        if boss is None and r['boss'] == '1': boss = int(r['step'])
        if int(r['restarts']) > int(prev['restarts']): restarts.append(int(r['step']))
        prev = r
    last = rows[-1]
    print('%-18s steps %6s  x %6s  boss@%s  hurts %s  restarts %s' % (os.path.basename(f)[:-4], last['step'], last['x'], boss, hurts[:14], restarts[:5]))
