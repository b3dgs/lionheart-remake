"""Read frames of the lossless clips: frame(clip, step) -> uint8 array (h, w, 3)."""
import subprocess, numpy as np, json, os
_INFO = {}
def info(path):
    if path not in _INFO:
        out = subprocess.run(['ffprobe', '-v', 'error', '-select_streams', 'v:0', '-show_entries',
                              'stream=width,height,nb_frames,r_frame_rate:format=duration', '-of', 'json', path],
                             capture_output=True, text=True).stdout
        s = json.loads(out)['streams'][0]
        num, den = s['r_frame_rate'].split('/')
        # a Matroska take has no count of frames: its length and its rate give it
        count = int(s['nb_frames']) if 'nb_frames' in s else int(round(float(json.loads(out)['format']['duration']) * int(num) / int(den)))
        _INFO[path] = (int(s['width']), int(s['height']), count, int(num) / int(den))
    return _INFO[path]
def frames(path, first, count):
    w, h, n, fps = info(path)
    p = subprocess.run(['ffmpeg', '-loglevel', 'error', '-ss', '%.6f' % (first / fps), '-i', path, '-frames:v', str(count),
                        '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], capture_output=True)
    a = np.frombuffer(p.stdout, dtype=np.uint8)
    return a.reshape(-1, h, w, 3)
def at_step(path, step, fps=60):
    return frames(path, int(round(step * fps / 50.0)), 1)[0]
