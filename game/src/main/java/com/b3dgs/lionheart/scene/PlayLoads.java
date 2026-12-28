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
package com.b3dgs.lionheart.scene;

/**
 * The loads of a stage of a play scene: their count, and whether one took time since it was last asked, so that the
 * loop does not catch that time up ({@link FrameRender}). A stage passed to without interruption is none.
 */
final class PlayLoads
{
    /** The loads started. */
    private int count;
    /** {@code true} after a load, until {@link #take()}. */
    private boolean loaded;

    /**
     * Create the count, without a load.
     * 
     * @return The count.
     */
    static PlayLoads create()
    {
        return new PlayLoads();
    }

    /**
     * Private constructor.
     */
    private PlayLoads()
    {
        super();
    }

    /**
     * Count a load that starts, its loading picture included.
     */
    void start()
    {
        count++;
        loaded = true;
    }

    /**
     * Tell that the files of the stage were loaded.
     */
    void end()
    {
        loaded = true;
    }

    /**
     * Tell once that a stage was loaded since the last call.
     * 
     * @return {@code true} if one was.
     */
    boolean take()
    {
        final boolean taken = loaded;
        loaded = false;
        return taken;
    }

    /**
     * Get the count of the loads.
     * 
     * @return The count.
     */
    int getCount()
    {
        return count;
    }
}
