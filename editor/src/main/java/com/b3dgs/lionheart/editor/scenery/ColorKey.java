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
package com.b3dgs.lionheart.editor.scenery;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.graphics.Argb;

/**
 * A key colour of a copper list: the colours go evenly from one key to the next one. A list of the original, which sets
 * a colour at each line where it changes, is read as the few keys it was drawn from.
 * 
 * @param line The line.
 * @param color The colour, {@code 0xRRGGBB}.
 */
record ColorKey(int line, int color)
{
    /** The bits of a component. */
    private static final int BITS = 8;
    /** The mask of a component. */
    private static final int COMPONENT = 0xFF;
    /** The shift of the red. */
    private static final int RED = 2 * BITS;

    /**
     * Find the fewest keys of a list of colours that each hold until the next one.
     * 
     * @param steps The colours, by line, one at least.
     * @param tolerance How far a component can be from the list, from 0 to 255.
     * @return The keys, the first and the last line included.
     */
    static List<ColorKey> fit(List<ColorKey> steps, int tolerance)
    {
        final List<ColorKey> keys = new ArrayList<>();
        keys.add(steps.get(0));
        fit(steps, tolerance, keys);
        return keys;
    }

    /**
     * Find the keys after the first line.
     * 
     * @param steps The colours.
     * @param tolerance How far a component can be from the list.
     * @param keys The keys, added to.
     */
    private static void fit(List<ColorKey> steps, int tolerance, List<ColorKey> keys)
    {
        final int first = steps.get(0).line;
        final int last = steps.get(steps.size() - 1).line;
        final int[] colors = new int[last - first + 1];
        int step = 0;
        for (int i = 0; i < colors.length; i++)
        {
            if (step + 1 < steps.size() && steps.get(step + 1).line <= first + i)
            {
                step++;
            }
            colors[i] = steps.get(step).color;
        }
        split(colors, 0, colors.length - 1, tolerance, new Keys(first, keys));
    }

    /**
     * Split lines where they are the farthest from an even change, until they are near enough.
     * 
     * @param colors The colour of each line.
     * @param from The first line.
     * @param to The last line.
     * @param tolerance How far a component can be from the list.
     * @param keys The keys, added to: all but the first line.
     */
    private static void split(int[] colors, int from, int to, int tolerance, Keys keys)
    {
        int far = -1;
        int most = tolerance;
        for (int i = from + 1; i < to; i++)
        {
            final double part = (i - from) / (double) (to - from);
            final int distance = distance(colors[i], Argb.mix(colors[from], colors[to], part));
            if (distance > most)
            {
                most = distance;
                far = i;
            }
        }
        if (far >= 0)
        {
            split(colors, from, far, tolerance, keys);
            split(colors, far, to, tolerance, keys);
        }
        else if (to > from)
        {
            keys.list.add(new ColorKey(keys.first + to, colors[to]));
        }
    }

    /**
     * Get the distance between two colours.
     * 
     * @param one The first colour.
     * @param two The second colour.
     * @return The distance of the farthest component, from 0 to 255.
     */
    static int distance(int one, int two)
    {
        int distance = 0;
        for (int shift = RED; shift >= 0; shift -= BITS)
        {
            distance = Math.max(distance, Math.abs((one >> shift & COMPONENT) - (two >> shift & COMPONENT)));
        }
        return distance;
    }

    /**
     * Get the colour of a line.
     * 
     * @param keys The keys, by line, one at least.
     * @param line The line.
     * @return The colour, {@code 0xRRGGBB}.
     */
    static int colorAt(List<ColorKey> keys, int line)
    {
        ColorKey before = keys.get(0);
        ColorKey after = keys.get(keys.size() - 1);
        for (final ColorKey key : keys)
        {
            if (key.line <= line)
            {
                before = key;
            }
            else if (key.line < after.line)
            {
                after = key;
            }
        }
        final int color;
        if (line <= before.line)
        {
            color = before.color;
        }
        else if (line >= after.line)
        {
            color = after.color;
        }
        else
        {
            color = Argb.mix(before.color, after.color, (line - before.line) / (double) (after.line - before.line));
        }
        return color & CopperSteps.RGB;
    }

    /**
     * The keys being found.
     * 
     * @param first The first line.
     * @param list The keys, added to.
     */
    private record Keys(int first, List<ColorKey> list)
    {
        // Data only.
    }
}
