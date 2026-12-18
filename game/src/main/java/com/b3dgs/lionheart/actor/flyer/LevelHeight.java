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
package com.b3dgs.lionheart.actor.flyer;

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Simulation;

/**
 * The height of the level of a play: the flyers turn the targets of their records, tiles counted downwards from the
 * top of the map as in the original (docs/reference/specs/objects-swamp-tower.md, "Type 23: straight flyer"), into
 * heights. Set by the stage; until then the top of the bounds of the first camera, or 0 without bounds.
 */
public final class LevelHeight
{
    /** The height, meters, {@link Double#NaN} until set. */
    private double height = Double.NaN;

    /**
     * Get the height of a play.
     * 
     * @param actors The actors of the play.
     * @return The height, created at the first call.
     */
    public static LevelHeight get(Actors actors)
    {
        return actors.getShared(LevelHeight.class, LevelHeight::new);
    }

    /**
     * Create the height: not set.
     */
    private LevelHeight()
    {
        super();
    }

    /**
     * Set the height of the level.
     * 
     * @param height The height, meters: the bottom of the level is at 0.
     */
    public void set(double height)
    {
        this.height = height;
    }

    /**
     * Get the height of the level.
     * 
     * @param simulation The play, for its first camera when the height is not set.
     * @return The height, meters.
     */
    public double getHeight(Simulation simulation)
    {
        double read = height;
        if (Double.isNaN(read))
        {
            final Camera camera = simulation.getCameraCount() > 0 ? simulation.getCamera(0) : null;
            read = camera != null && camera.hasBounds() ? camera.getBoundsMaxY() : 0.0;
        }
        return read;
    }
}
