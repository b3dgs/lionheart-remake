#!/usr/bin/env python3
"""Writes the overlay folders of data/: the stage files of 1-1 and of the desert with another theme of the game.

usage: themes.py <repository> <trailer folder>
A recorder reads an overlay before the files of the game (data=<folder>), so the same route is played in other colours.
"""
import json
import os
import sys

repo, trailer = sys.argv[1], sys.argv[2]
res = os.path.join(repo, 'game/src/main/resources')


def write(folder, level, theme):
    with open(os.path.join(res, level, 'stage.json')) as f:
        stage = json.load(f)
    stage['theme'] = theme
    out = os.path.join(trailer, 'data', folder, level)
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, 'stage.json'), 'w') as f:
        json.dump(stage, f, indent=1)


# the palettes of the two other swamp stages of the original, on the map of 1-1
for other in ('1-2', '1-3'):
    write('swamp-' + other, 'worlds/world-1/levels/1-1', 'worlds/world-1/theme/%s.json' % other)
# the themes added by the remake
for theme in ('dusk', 'dawn', 'day', 'cold'):
    write('swamp-' + theme, 'worlds/world-1/levels/1-1', 'worlds/custom/theme/%s.json' % theme)
for stage in ('d-1', 'd-2', 'd-e'):
    for theme in ('dawn', 'day', 'dusk'):
        write('desert-' + theme, 'worlds/desert/levels/' + stage, 'worlds/desert/theme/%s-%s.json' % (stage, theme))
