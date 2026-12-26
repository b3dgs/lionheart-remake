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
package com.b3dgs.lionheart.view.ambience;

import com.b3dgs.lionengine.Easing;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * How much dust there is along the {@link Air}: puffs and clear air between them, each {@value #CELL} pixels of the
 * level going from one to the other in its own time ({@link Swell}). They are carried by the wind, and they are thicker
 * in a gust. Nothing jumps from a step to the next nor from a column to the next.
 */
final class Puffs
{
    /** The width of a part of the air that has its own time, pixels. */
    static final double CELL = 112.0;
    /** The part of the wind that carries them: less than the grains, which go through them. */
    private static final double WIND = 0.5;
    /** Shortest time between two values of a part, seconds. */
    private static final double SHORTEST = 3.0;
    /** Longest time between two values of a part, seconds. */
    private static final double LONGEST = 9.0;
    /** The value under which the air is clear. */
    private static final double CLEAR = 0.2;
    /** The value over which a puff is whole. */
    private static final double WHOLE = 0.6;

    /** The parts of the air, one after the other, then again. */
    private final Swell[] cells;
    /** The way done with the wind, pixels. */
    private double way;
    /** The strength of the ambience. */
    private double strength;

    /**
     * Create the puffs.
     * 
     * @param width The width of the air where they are read, pixels.
     * @param random Their source.
     */
    Puffs(double width, RandomSource random)
    {
        super();

        cells = new Swell[(int) Math.ceil(width / CELL) + 2];
        for (int i = 0; i < cells.length; i++)
        {
            cells[i] = new Swell(random, SHORTEST, LONGEST);
        }
    }

    /**
     * Go one step further.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        for (final Swell cell : cells)
        {
            cell.step();
        }
        way += air.getWind() * WIND;
        strength = air.getStrength();
    }

    /**
     * Get how much dust there is at a column.
     * 
     * @param column The column of the air.
     * @return The part of the most there can be, from 0 to 1.
     */
    double get(double column)
    {
        final double place = (column - way) / CELL;
        final int cell = (int) Math.floor(place);
        final double value = Scale.interpolate(cells[Math.floorMod(cell, cells.length)].get(),
                                               cells[Math.floorMod(cell + 1, cells.length)].get(),
                                               Easing.SMOOTHSTEP.apply(place - cell));
        final double puff = Math.clamp((value - CLEAR) / (WHOLE - CLEAR), 0.0, 1.0);
        return strength * Easing.SMOOTHSTEP.apply(puff);
    }
}
