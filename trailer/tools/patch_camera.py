"""patch_camera.py <StageCamera.java of the game> <patched copy>

Writes a copy of the camera of the game with one line changed, for the recorders only (their classes come first in the
classpath): the view that holds the hero of a forced scrolling can be narrower than the one drawn. The routes of 5-1,
5-e, 6-1 and 6-e exist for the view of 320 x 240 only (docs/remake/views.md, "Decisions", 2); with -Dtrailer.hold=320
(the option hold=320 of rec.sh) the wide view plays them step for step as the view of 320 x 240 does. Without the
property nothing changes. The game itself is never changed.
"""
import sys

LINE = 'heldWidth = apart ? PlayerView.ORIGINAL_WIDTH : view.getBase().width();'
PATCHED = ('heldWidth = apart ? PlayerView.ORIGINAL_WIDTH '
           ': Math.min(Integer.getInteger("trailer.hold", Integer.MAX_VALUE), view.getBase().width());')

source = open(sys.argv[1]).read()
if source.count(LINE) != 1:
    sys.exit('patch_camera.py: the line of StageCamera that sets heldWidth has changed, write the patch again')
open(sys.argv[2], 'w').write(source.replace(LINE, PATCHED))
