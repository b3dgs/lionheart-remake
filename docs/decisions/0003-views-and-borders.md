# 0003 Views and borders

Context: V1 asks three views (original 280 x 208, base 320 x 240, wide 240 high), V2 a wide view up to 426 then borders, V3 the hero at the same proportion of the picture.

Decision: `view.ViewMode` gives the logical frame of a view for a screen, `ViewSize.SCALING` is the engine `FIT` scaling: uniform
scale, centred, black borders. The wide view is 240 high and between 320 and 426 wide. `PlayerView` owns the camera and the V3 anchor
(150 of 280, 152 of 208).

Consequences: any window size works, tested on desktop and phone sizes in both orientations. The frame is fixed at start; a change
of view or of window orientation creates the platform again.

Owner, 2026-12-18: wide view by default; never narrower than 320, so borders above and below on a screen narrower than 4:3;
`FIT` by default, and an option "whole multiples" (`INTEGER`), off by default, that batch G21 offers in the options.
