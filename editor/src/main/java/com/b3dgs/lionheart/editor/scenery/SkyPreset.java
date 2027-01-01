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
import java.util.stream.Stream;

import com.b3dgs.lionengine.editor.swing.color.ColorKey;

/**
 * The ready skies, from the top to the horizon.
 */
enum SkyPreset
{
    /** The sun goes up. */
    DAWN("Dawn", 0x223366, 0x5566AA, 0xBB88AA, 0xFFBB88, 0xFFEEAA),
    /** A clear day. */
    DAY("Day", 0x1155BB, 0x3388DD, 0x77BBEE, 0xCCEEFF),
    /** The sun goes down. */
    DUSK("Dusk", 0x221144, 0x662255, 0xBB3344, 0xFF7733, 0xFFCC55),
    /** A clear night. */
    NIGHT("Night", 0x000011, 0x001133, 0x112255, 0x334477),
    /** Heavy clouds. */
    STORM("Storm", 0x111122, 0x333344, 0x556666, 0x889999),
    /** The air of a volcano. */
    FIRE("Fire", 0x110000, 0x330000, 0x881100, 0xDD5500, 0xFFBB33),
    /** A poisoned air. */
    MARSH("Marsh", 0x001100, 0x113322, 0x335533, 0x88AA55);

    /** Its name. */
    private final String name;
    /** Its colours, from the top, at the same distance. */
    private final int[] colors;

    /**
     * Create a sky.
     * 
     * @param name Its name.
     * @param colors Its colours, from the top.
     */
    SkyPreset(String name, int... colors)
    {
        this.name = name;
        this.colors = colors;
    }

    /**
     * Get the names of the skies.
     * 
     * @return The names, in order.
     */
    static List<String> getNames()
    {
        return Stream.of(values()).map(preset -> preset.name).toList();
    }

    /**
     * Get the keys of the sky.
     * 
     * @param end The line of the last one.
     * @return The keys.
     */
    List<ColorKey> getKeys(int end)
    {
        final int last = Math.max(end, colors.length);
        final List<ColorKey> keys = new ArrayList<>();
        for (int i = 0; i < colors.length; i++)
        {
            keys.add(new ColorKey(last * i / (colors.length - 1), colors[i]));
        }
        return keys;
    }
}
