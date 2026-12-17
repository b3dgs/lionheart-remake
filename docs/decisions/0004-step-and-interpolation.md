# 0004 Step and interpolation

Context: the original runs its logic at 50 frames per second; screens refresh at 60, 144 Hz or more.

Decision: the engine `GameLoop` steps the logic at `Scale.RATE` = 50 and renders at the screen rate with an alpha. The step order is
inputs, camera capture, systems by `core.Slots`, creations and removals, events, cameras. The drawing interpolates each position
between the last two steps and never changes state.

Consequences: game rules are tested headless step by step. `EmptyWorldAcceptanceTest` checks 50 steps per second and the drawn
positions at 60 and 144 Hz. A position drawn lags the logic by one step at most.
