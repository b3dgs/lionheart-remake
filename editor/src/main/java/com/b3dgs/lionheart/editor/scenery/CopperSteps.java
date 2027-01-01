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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The lists of a theme file and their key colours: the sky, whose file holds the keys and fills the lines between them,
 * and the registers, whose lists hold each change of a colour of the Amiga.
 */
final class CopperSteps
{
    /** Member of a line. */
    static final String LINE = "line";
    /** Member of the colour of a change. */
    static final String COLOR = "color";
    /** Member of the first colour of a stop of the sky. */
    static final String FIRST = "first";
    /** Member of the colours of the sky that are seen. */
    static final String MEAN = "mean";
    /** Member that fills the sky. */
    static final String FILL = "fill";
    /** Member of the stops of the sky. */
    static final String STOPS = "stops";
    /** Mask of a colour. */
    static final int RGB = 0xFFFFFF;
    /** How far the keys of the sky can be from its list. */
    private static final int SKY_TOLERANCE = 10;
    /** How far the keys of a register can be from its list: less than two colours of the Amiga. */
    private static final int TOLERANCE = 21;

    /**
     * No instance.
     */
    private CopperSteps()
    {
        super();
    }

    /**
     * Read the keys of a sky.
     * 
     * @param sky The part of the theme file.
     * @return The keys, one at least.
     */
    static List<ColorKey> readSky(Map<String, Object> sky)
    {
        final List<ColorKey> steps = new ArrayList<>();
        for (final Object stop : (List<?>) sky.get(STOPS))
        {
            final Map<?, ?> read = (Map<?, ?>) stop;
            final Object color = read.containsKey(MEAN) ? read.get(MEAN) : read.get(FIRST);
            steps.add(new ColorKey(((Number) read.get(LINE)).intValue(), ThemeColor.parse((String) color)));
        }
        return Boolean.TRUE.equals(sky.get(FILL)) ? steps : ColorKey.fit(steps, SKY_TOLERANCE);
    }

    /**
     * Write the keys of a sky.
     * 
     * @param sky The part of the theme file, changed.
     * @param keys The keys.
     */
    static void writeSky(Map<String, Object> sky, List<ColorKey> keys)
    {
        final List<Object> stops = new ArrayList<>();
        for (final ColorKey key : keys)
        {
            final Map<String, Object> stop = new LinkedHashMap<>();
            stop.put(LINE, Integer.valueOf(key.line()));
            stop.put(FIRST, format(key.color()));
            stops.add(stop);
        }
        sky.put(FILL, Boolean.TRUE);
        sky.put(STOPS, stops);
    }

    /**
     * Read the keys of a register.
     * 
     * @param changes Its list.
     * @return The keys, none for an empty list.
     */
    static List<ColorKey> readRegister(List<?> changes)
    {
        final List<ColorKey> steps = new ArrayList<>();
        for (final Object change : changes)
        {
            final Map<?, ?> read = (Map<?, ?>) change;
            steps.add(new ColorKey(((Number) read.get(LINE)).intValue(), ThemeColor.parse((String) read.get(COLOR))));
        }
        return steps.isEmpty() ? steps : ColorKey.fit(steps, TOLERANCE);
    }

    /**
     * Write the keys of a register: a change at each line where the colour of the Amiga differs. Two registers of a
     * list never change on the same line, as in the original: each one has its turn.
     * 
     * @param keys The keys, one at least.
     * @param turn The turn of the register.
     * @param turns The number of registers in the list.
     * @return Its list.
     */
    static List<Object> writeRegister(List<ColorKey> keys, int turn, int turns)
    {
        final List<Object> changes = new ArrayList<>();
        final int end = keys.get(keys.size() - 1).line() + turns;
        int last = -1;
        for (int line = keys.get(0).line(); line < end; line++)
        {
            final int color = ThemeColor.round(ColorKey.colorAt(keys, line), ThemeColor.AMIGA_DEPTH);
            if (color != last && Math.floorMod(line, turns) == turn)
            {
                final Map<String, Object> change = new LinkedHashMap<>();
                change.put(LINE, Integer.valueOf(line));
                change.put(COLOR, ThemeColor.name(color));
                changes.add(change);
                last = color;
            }
        }
        return changes;
    }

    /**
     * Write a colour: three digits when the Amiga has it, else six.
     * 
     * @param color The colour, {@code 0xRRGGBB}.
     * @return The digits.
     */
    static String format(int color)
    {
        final String name = ThemeColor.name(color);
        final int rgb = color & RGB;
        return ThemeColor.parse(name) == rgb ? name : String.format("%06x", Integer.valueOf(rgb));
    }
}
