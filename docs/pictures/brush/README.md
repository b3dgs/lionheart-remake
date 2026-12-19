# The brush of the editor, measured (G14)

Each `swamp-area-N.png`: on the left the original map with the erased area of 24 x 16 cells (yellow), on the right the area
filled by the brush learnt from the other swamp maps; red cells have no solution. Seed 1993, `editor.BrushMeasure`; the
measure is in [docs/editor.md](../../editor.md).

`dusk-level.png` is the short stage `worlds/custom/levels/dusk/` made with the brush, `dusk-start.png` its first frame in
the game with the dusk theme from the generator.

`swamp-line-1.png` and `swamp-line-2.png` are the line tool of batch F6 (`editor.LineMeasure`, seed 1993), with the sky
fill and the inside fill of the swamp: on the left a line with every slope of the swamp drawn with the columns learnt
from its maps, the cells with an unseen pair framed in red; on the right a floor of the same width drawn with what the
cut keeps (the inside fill keeps nothing: drawn before the cut).

`swamp-line-edges-1.png` and `swamp-line-edges-2.png` are the same line tool with the joins judged by the pixels of the
edges (batch F9, `editor.LineEdges`, seed 1993), sky fill and inside fill: on the left the line of the F6 pictures drawn
before the cut; on the right a line with gentle slopes only drawn with what the cut of the edges keeps (before the cut
for the inside fill). Cells joined by edges only (a pair never seen, accepted by its edges) are framed in yellow, cells
with a pair that does not fit in red.
