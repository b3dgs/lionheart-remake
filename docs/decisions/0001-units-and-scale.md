# 0001 Units and scale

Context: the specs count in pixels with y downwards and in frames of 1/50 second; the engine uses meters, y upwards and seconds.

Decision: one class, `core.Scale`, converts. 1 tile = 1 meter = 16 pixels, y upwards from the bottom of the map, 50 steps per second.
A spec speed in pixels per step becomes meters per second by `Scale.toSpeed`, a vertical one by `toSpeed` with its sign changed.

Consequences: a number of the specs keeps its value in the constant that holds it, and goes through `Scale` once, where it is used.
Every spec conversion is tested with the numbers of its spec (`ScaleTest`). Drawing converts back to pixels through the camera.
