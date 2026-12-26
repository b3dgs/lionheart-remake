/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.cinematic;

/**
 * The colours of each line of a picture, faded by the program with its other colours (extro 1 and 2,
 * specs/cinematics.md 1.1, 9, 10): from black toward the colours of the lines, then toward black. Each fade is a fixed
 * count of steps, one every few frames from its first frame.
 */
final class LineColors
{
    /** Values of a fade in the table. */
    private static final int FADE = 3;
    /** Index of the frames between two steps of a fade. */
    private static final int EVERY = 1;
    /** Index of the steps of a fade. */
    private static final int STEPS = 2;

    /** The colours shown, 12 bits each. */
    private final int[] colors;
    /** The colours of the lines. */
    private final int[] target;
    /** Black. */
    private final int[] black;
    /** The fades: first frame, frames between two steps, steps; toward the lines, then toward black. */
    private final int[] fades;

    /**
     * Create the colours, black.
     * 
     * @param target The colours of the lines, 12 bits each.
     * @param fades The fades: first frame, frames between two steps, steps; toward the lines, then toward black.
     */
    LineColors(int[] target, int[] fades)
    {
        super();

        this.target = target.clone();
        this.fades = fades.clone();
        colors = new int[target.length];
        black = new int[target.length];
    }

    /**
     * Step the fades at a frame.
     * 
     * @param frame The frame of the recording.
     */
    void step(int frame)
    {
        for (int i = 0; i + STEPS < fades.length; i += FADE)
        {
            final int time = frame - fades[i];
            if (time >= 0 && time % fades[i + EVERY] == 0 && time / fades[i + EVERY] < fades[i + STEPS])
            {
                Palettes.step(colors, i == 0 ? target : black, 0, colors.length);
            }
        }
    }

    /**
     * Step the colours toward black: the fade of a skip.
     */
    void fadeOut()
    {
        Palettes.step(colors, black, 0, colors.length);
    }

    /**
     * Get how lit the lines are: the light of the colours shown over that of the colours of the lines.
     * 
     * @return The level, from 0 for black to 1.
     */
    double getLevel()
    {
        return SceneEffects.level(colors, target);
    }

    /**
     * Get the colours shown, kept by the shot until it is drawn.
     * 
     * @return The colours, 12 bits each, not a copy.
     */
    int[] get()
    {
        return colors;
    }
}
