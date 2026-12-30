"""cave3_search.py: tries where the hero stops in front of the big spider of 2-3 and prints the fight of each try."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fight

SOURCE = os.path.join(fight.ROOT, 'scripts', 'src-2-3.json')
TRIES = {
    'a42': '5:right:1,42:right:0,' + fight.strokes((135, 157, 179)) + ',199:left:1,260:left:0',
    'a43': '5:right:1,43:right:0,' + fight.strokes((135, 157, 179)) + ',199:left:1,260:left:0',
    'j44': '5:right:1,44:right:0,' + fight.strokes((135, 157, 179)) + ',199:left:1,199:jump:1,215:jump:0,260:left:0',
    'j42': '5:right:1,42:right:0,' + fight.strokes((135, 157, 179)) + ',199:left:1,199:jump:1,215:jump:0,260:left:0',
    'e44': '5:right:1,44:right:0,' + fight.strokes((133, 155, 177)) + ',197:left:1,260:left:0',
}
for name, events in TRIES.items():
    r = fight.run(SOURCE, 270, events, name='c3_' + name)
    print(name, 'hits', r['hits'], 'hurts', r['hurts'], 'gap', r['gap'], 'x', r['x'], 'hp', r['hp'])
