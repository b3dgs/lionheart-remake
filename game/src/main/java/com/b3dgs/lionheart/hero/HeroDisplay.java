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
package com.b3dgs.lionheart.hero;

/**
 * The picture shown of a hero and its delay (requirement P6, hero.md, "Change of picture"): a picture wanted is shown
 * once it was wanted for the steps of the delay in a row.
 */
public final class HeroDisplay
{
    /** Steps from the wish of a picture to its display (requirement P6). */
    int delay;
    /** Picture shown. */
    int shown;
    /** Direction of the picture shown. */
    boolean shownRight;
    /** Picture and direction (picture * 2 + 1 to the right) wanted in the previous step. */
    int wished;
    /** Picture and direction (picture * 2 + 1 to the right) being copied. */
    int pending;
    /** Steps the picture waiting was wanted in a row. */
    int pendingSteps;

    /**
     * Create the display of the start of a life.
     */
    HeroDisplay()
    {
        super();
    }

    /**
     * Get the steps from the wish of a picture to its display.
     * 
     * @return The steps.
     */
    public int getDelay()
    {
        return delay;
    }

    /**
     * Set the steps from the wish of a picture to its display: {@link HeroSystem#PICTURE_DELAY} in the remake,
     * {@link HeroSystem#ORIGINAL_PICTURE_DELAY} to compare with the original (requirement P6). A picture must be wanted
     * that many steps in a row to be shown.
     * 
     * @param steps The steps, 0 or more.
     * @throws IllegalArgumentException If negative.
     */
    public void setDelay(int steps)
    {
        if (steps < 0)
        {
            throw new IllegalArgumentException("Negative delay: " + steps);
        }
        delay = steps;
    }

    /**
     * Put the display of the start: the delay of the remake, standing to the right.
     */
    void reset()
    {
        delay = HeroSystem.PICTURE_DELAY;
        shown = Hero.STAND;
        shownRight = true;
        wished = Hero.STAND * 2 + 1;
        pending = wished;
        pendingSteps = 0;
    }
}
