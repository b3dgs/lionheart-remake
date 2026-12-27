# Extro against the original

Frames of the original (`original/frames/extro_*`, at the frame numbers of their names, the ending with the amulet) on the
left, the remake on the right at the same step, drawn in the original view (320 x 240) by `ExtroFramesTest` with
`-Dlionheart.frames`. Two departures (owner, 2026-12-27): the dragon and its rider are there from the fade in of part 1, and
part 3 is drawn 8 lines lower, its first line on the first line of the frame, as part 3 of the intro.

| Picture | What |
|---|---|
| [frame-00033-side-by-side.png](frame-00033-side-by-side.png) | Part 1: the fade in, the dragon already in front of the fortress in the remake |
| [frame-00295-side-by-side.png](frame-00295-side-by-side.png) | Part 1: the dragon comes near, a colour per line of the sky |
| [frame-00643-side-by-side.png](frame-00643-side-by-side.png) | The dragon in front of the fortress |
| [frame-00801-side-by-side.png](frame-00801-side-by-side.png) | The fortress explodes (seed 17: the same explosions) |
| [frame-00920-side-by-side.png](frame-00920-side-by-side.png) | The fortress falls |
| [frame-01466-side-by-side.png](frame-01466-side-by-side.png) | Part 2: flight over the plain, a palette per line |
| [frame-02455-side-by-side.png](frame-02455-side-by-side.png) | Part 3: first page of the story |
| [frame-04804-side-by-side.png](frame-04804-side-by-side.png) | The hall, text 4, the amulet on it |
| [frame-05243-side-by-side.png](frame-05243-side-by-side.png) | The amulet glows, text 5 |
| [frame-05465-side-by-side.png](frame-05465-side-by-side.png) | The darkened hall, the picture of the amulet |
| [frame-06225-side-by-side.png](frame-06225-side-by-side.png) | The second picture added |
| [frame-07202-side-by-side.png](frame-07202-side-by-side.png) | Ilene, fade to the colours of the magic |
| [frame-07326-side-by-side.png](frame-07326-side-by-side.png) | The magic rises |
| [frame-07797-side-by-side.png](frame-07797-side-by-side.png) | After the six flashes, a sparkle |
| [frame-07889-side-by-side.png](frame-07889-side-by-side.png) | Ilene opens her eyes |
| [frame-08469-side-by-side.png](frame-08469-side-by-side.png) | Valdyn and Ilene |
| [frame-09652-side-by-side.png](frame-09652-side-by-side.png) | Credits: the remake scrolls 1 line per 2 frames, the recording 1 per 4 (D2), so it is further |

Screenshots of the desktop jar under xvfb (1280 x 800), development build started on the extro with the amulet
(`-Dlionheart.extro=amulet --development`), about 17 s and 33 s after the start, in the three views:

| Picture | View |
|---|---|
| [wide-fortress.png](wide-fortress.png), [wide-plain.png](wide-plain.png) | Wide (default) |
| [base-fortress.png](base-fortress.png), [base-plain.png](base-plain.png) | Base (`"view": "base"` in options.json) |
| [original-fortress.png](original-fortress.png), [original-plain.png](original-plain.png) | `--original` |

With the option "Dynamic effects" ([cinematic-effects.md](../../remake/cinematic-effects.md)), drawn by the CPU version in the wide view:

| Picture | What |
|---|---|
| [effects-plain.png](effects-plain.png) | Part 2: the breaths of wind over the plain, frames 1300 and 1324 |
