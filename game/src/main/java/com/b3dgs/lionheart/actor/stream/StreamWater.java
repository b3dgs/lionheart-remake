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
package com.b3dgs.lionheart.actor.stream;

import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ground.WaterLine;

/**
 * The line of the water as the actors of the streams read it, in whole pixels.
 */
final class StreamWater
{
    /**
     * Line of the water of a stage without water, far under any object ({@code realWaterLine} = 32767,
     * camera-display.md, "Level, each step").
     */
    static final int NO_WATER = 32_767;

    /**
     * Get the line of the wave of the water ({@code realWaterLine}), in the pixels of the actors.
     *
     * @param actors The actors of the play.
     * @return The whole pixel, y downwards, {@link #NO_WATER} without water.
     */
    static int water(Actors actors)
    {
        final double line = WaterLine.get(actors).getLine();
        return Double.isNaN(line) ? NO_WATER : ActorUnits.y(line);
    }

    /**
     * Private constructor.
     */
    private StreamWater()
    {
        throw new UnsupportedOperationException();
    }
}
