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
package com.b3dgs.lionheart.reach;

import com.b3dgs.lionengine.input.Action;

/**
 * Actions held together during steps of a route.
 * 
 * @param keys The actions held, the bit {@code 1 << id} for each ({@link Action#id()}), 0 for none.
 * @param steps The steps they are held, of {@link com.b3dgs.lionheart.core.Scale#STEP_SECONDS} each, at least 1.
 */
public record Hold(int keys, int steps)
{
    /**
     * Create a hold.
     * 
     * @throws IllegalArgumentException If there is no step.
     */
    public Hold
    {
        if (steps < 1)
        {
            throw new IllegalArgumentException("A hold lasts a step at least: " + steps);
        }
    }

    /**
     * Create a hold of actions.
     * 
     * @param steps The steps they are held.
     * @param actions The actions, none to release every one.
     * @return The hold.
     */
    public static Hold of(int steps, Action... actions)
    {
        int keys = 0;
        for (final Action action : actions)
        {
            keys |= bit(action);
        }
        return new Hold(keys, steps);
    }

    /**
     * Get the bit of an action.
     * 
     * @param action The action.
     * @return The bit.
     */
    static int bit(Action action)
    {
        return 1 << action.id();
    }
}
