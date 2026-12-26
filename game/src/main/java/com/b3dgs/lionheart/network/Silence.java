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
package com.b3dgs.lionheart.network;

import com.b3dgs.lionheart.core.Scale;

/**
 * Wait for a machine that is not heard any more: nothing for a second, then the seconds left before the session gives
 * it up ({@link NetworkSchema#TIMEOUT}), or the time of a load while it loads a stage ({@link NetworkSchema#LOADING}).
 * The steps of this machine are counted: the time its own load takes, during which it hears nothing, is not in them.
 */
final class Silence
{
    /** Steps without news of the other machine after which the play waits for it. */
    static final int SHORT = Scale.RATE;

    /**
     * Tell if a machine is given up.
     * 
     * @param steps The steps since the last news.
     * @param loading <code>true</code> while it may load a stage.
     * @return <code>true</code> once the silence is too long.
     */
    static boolean isOver(int steps, boolean loading)
    {
        return steps * Scale.STEP_SECONDS > (loading ? NetworkSchema.LOADING : NetworkSchema.TIMEOUT);
    }

    /**
     * Get the seconds left.
     * 
     * @param steps The steps since the last news.
     * @return The seconds, at least 1 while waiting, 0 when the silence is too short to tell.
     */
    static int getWait(int steps)
    {
        if (steps <= SHORT)
        {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(NetworkSchema.TIMEOUT - steps * Scale.STEP_SECONDS));
    }

    /**
     * Private constructor.
     */
    private Silence()
    {
        throw new UnsupportedOperationException();
    }
}
