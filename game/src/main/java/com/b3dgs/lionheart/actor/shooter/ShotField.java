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
package com.b3dgs.lionheart.actor.shooter;

import com.b3dgs.lionheart.actor.Actors;

/**
 * What the shots of a play read of their stage (docs/reference/specs/objects-swamp-tower.md, "Type 19: shot", point
 * 6): the speed of the automatic scrolling ({@code forceX}), that the shots follow except in a boss stage
 * ({@code monster}). Set by the stage at each step; none by default.
 */
public final class ShotField
{
    /** Speed of the automatic scrolling, 16.16 pixels per step, positive to the right. */
    private int forceX;
    /** {@code true} in a boss stage. */
    private boolean boss;

    /**
     * Get the field of a play.
     * 
     * @param actors The actors of the play.
     * @return The field, created at the first call.
     */
    public static ShotField get(Actors actors)
    {
        return actors.getShared(ShotField.class, ShotField::new);
    }

    /**
     * Create the field: no scrolling, not a boss stage.
     */
    private ShotField()
    {
        super();
    }

    /**
     * Set the speed of the automatic scrolling ({@code forceX}).
     * 
     * @param forceX The speed, 16.16 pixels per step, positive to the right.
     */
    public void setForceX(int forceX)
    {
        this.forceX = forceX;
    }

    /**
     * Get the speed of the automatic scrolling.
     * 
     * @return The speed, 16.16 pixels per step, positive to the right.
     */
    public int getForceX()
    {
        return forceX;
    }

    /**
     * Set if the stage is a boss stage ({@code monster}): the shots do not follow the scrolling.
     * 
     * @param boss {@code true} in a boss stage.
     */
    public void setBoss(boolean boss)
    {
        this.boss = boss;
    }

    /**
     * Tell if the stage is a boss stage.
     * 
     * @return {@code true} in a boss stage.
     */
    public boolean isBoss()
    {
        return boss;
    }
}
