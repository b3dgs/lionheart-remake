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
package com.b3dgs.lionheart.convert.sound;

import java.util.List;
import java.util.Map;

/**
 * The sound of a spike that rises in the worlds 5, 7 and 8, as in world 1 (docs/remake/sound.md, "The spikes"): the
 * effect 17 of {@code 1_x} is added to the modules of these worlds, which do not have its instrument. The row stays the
 * one of {@code 1_x}, so that they all play its file.
 */
final class SpikeEffects
{
    /** The module that has the effect. */
    static final String SOURCE = "1_x";
    /** The modules of the other stages with spikes: 5_x, the airship of the beginner; 7_x, 7_1; 8_x, 8_1. */
    static final List<String> MODULES = List.of("5_x", "7_x", "8_x");
    /** The effect. */
    static final int EFFECT = 17;
    /** Column of the effect. */
    private static final int COLUMN = 1;

    /**
     * Private constructor.
     */
    private SpikeEffects()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Add the effect to the modules that lack it, in the order of the effects.
     *
     * @param modules The rows of the effects by module, completed.
     */
    static void add(Map<String, List<String[]>> modules)
    {
        for (final String[] row : modules.getOrDefault(SOURCE, List.of()))
        {
            if (getEffect(row) == EFFECT)
            {
                for (final String module : MODULES)
                {
                    insert(modules.getOrDefault(module, List.of()), row);
                }
            }
        }
    }

    /**
     * Insert the effect in a module, before the first one of a higher number.
     *
     * @param rows The rows of the module.
     * @param added The row of the effect.
     */
    private static void insert(List<String[]> rows, String[] added)
    {
        int index = 0;
        while (index < rows.size() && getEffect(rows.get(index)) < EFFECT)
        {
            index++;
        }
        if (!rows.isEmpty() && (index == rows.size() || getEffect(rows.get(index)) != EFFECT))
        {
            rows.add(index, added);
        }
    }

    /**
     * Get the effect of a row.
     *
     * @param row The row.
     * @return The number of the effect.
     */
    private static int getEffect(String[] row)
    {
        return Integer.parseInt(row[COLUMN]);
    }
}
