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
package com.b3dgs.lionheart.actor.ground;

import com.b3dgs.lionheart.actor.Actors;

/**
 * The line of the water of a play that the floating platforms follow ({@code realWaterLine},
 * docs/reference/specs/objects-swamp-tower.md, "Type 22: floating platform"). Set by the stage, at each step if it
 * moves; until then a platform stays at the height of its record.
 */
public final class WaterLine
{
    /** The line, meters, y upwards, {@link Double#NaN} for none. */
    private double line = Double.NaN;

    /**
     * Get the line of a play.
     * 
     * @param actors The actors of the play.
     * @return The line, created at the first call.
     */
    public static WaterLine get(Actors actors)
    {
        return actors.getShared(WaterLine.class, WaterLine::new);
    }

    /**
     * Create the line: none.
     */
    private WaterLine()
    {
        super();
    }

    /**
     * Set the line.
     * 
     * @param line The line, meters, y upwards, {@link Double#NaN} for none.
     */
    public void set(double line)
    {
        this.line = line;
    }

    /**
     * Get the line.
     * 
     * @return The line, meters, y upwards, {@link Double#NaN} for none.
     */
    public double getLine()
    {
        return line;
    }
}
