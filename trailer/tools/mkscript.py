"""mkscript.py <playtest of the game or of a file> <cut step> <steps> <out.json> <events>

Writes a playtest that follows another one up to a step, releases every key there, then plays the events given:
"step:action:down" separated by commas, down 1 or 0, steps counted from the start of the stage, e.g.
"1130:left:1,1170:left:0". With a cut step of 0 the playtest is the events alone on the level of the first one.
"""
import json, sys

source, cut, steps, out, events = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4], sys.argv[5]
script = json.load(open(source))
kept = [e for e in script['input'] if e['step'] < cut]
down = {}
for e in kept:
    down[e['action']] = e['down']
for action, held in sorted(down.items()):
    if held:
        kept.append({'step': cut, 'action': action, 'down': False})
added = []
for item in events.split(','):
    if item:
        step, action, held = item.split(':')
        added.append({'step': int(step), 'action': action, 'down': held == '1'})
added.sort(key=lambda e: e['step'])
script['input'] = kept + added
script['steps'] = steps
for key in ('expect', 'expectations', 'trace'):
    script.pop(key, None)
json.dump(script, open(out, 'w'))
print('events kept', len(kept), 'added', len(added))
