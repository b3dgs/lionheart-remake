#!/usr/bin/env python3
"""Writes clips/CATALOGUE.md: every take with its size, rate, length in steps, and the name it has in edit.json."""
import glob
import json
import os
import subprocess

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
edit = json.load(open(os.path.join(root, 'edit.json')))
names = {}
for name, clip in edit['clips'].items():
    names.setdefault(clip['file'], []).append(name)
used = set()
for shot in edit['shots']:
    for c in [shot.get('clip')] + shot.get('clips', []):
        if c:
            used.add(c)
lines = ['# Takes', '', 'Lossless (H.264 RGB, crf 0). Steps are steps of the game, 50 per second.', '',
         '| File | Size | Frames per second | Steps | MB | Name in edit.json | In the trailer |', '|---|---|---|---|---|---|---|']
for path in sorted(glob.glob(os.path.join(root, 'clips/*/*.mp4'))):
    out = subprocess.run(['ffprobe', '-v', 'error', '-select_streams', 'v:0', '-show_entries',
                          'stream=width,height,nb_frames,r_frame_rate', '-of', 'json', path], capture_output=True, text=True).stdout
    s = json.loads(out)['streams'][0]
    fps = int(s['r_frame_rate'].split('/')[0]) / int(s['r_frame_rate'].split('/')[1])
    rel = os.path.relpath(path, root)
    clip = names.get(rel, [])
    first = edit['clips'][clip[0]].get('first', 0) if clip else 0
    steps = int(int(s['nb_frames']) * 50 / fps)
    lines.append('| `%s` | %s x %s | %d | %s | %d | %s | %s |' % (
        rel, s['width'], s['height'], fps, ('%d to %d' % (first, first + steps)) if first else str(steps),
        os.path.getsize(path) // 1000000, ', '.join('`%s`' % c for c in clip) or '-',
        'yes' if any(c in used for c in clip) else 'spare'))
open(os.path.join(root, 'clips/CATALOGUE.md'), 'w').write('\n'.join(lines) + '\n')
print(len(lines) - 6, 'takes')
