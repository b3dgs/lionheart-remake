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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionheart.actor.Actors;

/**
 * The sway of the boss of the swamp (docs/reference/specs/bosses.md, "Body of boss 1", point 5): each axis moves 1 unit
 * per step towards a random goal, a new goal once reached.
 */
final class BroodSway
{
    /** Horizontal sway: -32 to 31. */
    private static final int SWAY_X = 64;
    /** Vertical sway: -16 to 15. */
    private static final int SWAY_Y = 32;
    /** Shift of the sway into the drawn shift. */
    private static final int SWAY_SHIFT = 2;

    /** Horizontal sway. */
    private int swayX;
    /** Vertical sway. */
    private int swayY;
    /** Goal of the horizontal sway. */
    private int goalX;
    /** Goal of the vertical sway. */
    private int goalY;

    /**
     * Create the sway, still.
     */
    BroodSway()
    {
        super();
    }

    /**
     * Sway for one step: each axis 1 unit towards its goal, a new random goal once reached.
     * 
     * @param actors The actors of the play.
     */
    void step(Actors actors)
    {
        while (swayX == goalX)
        {
            goalX = actors.getRandom().nextInt(SWAY_X) - SWAY_X / 2;
        }
        while (swayY == goalY)
        {
            goalY = actors.getRandom().nextInt(SWAY_Y) - SWAY_Y / 2;
        }
        swayX += Integer.signum(goalX - swayX);
        swayY += Integer.signum(goalY - swayY);
    }

    /**
     * Get the shift in x.
     * 
     * @return The shift, pixels.
     */
    int getShiftX()
    {
        return swayX >> SWAY_SHIFT;
    }

    /**
     * Get the shift in y.
     * 
     * @return The shift, pixels.
     */
    int getShiftY()
    {
        return swayY >> SWAY_SHIFT;
    }
}
