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

import com.b3dgs.lionengine.ecs.World;

/**
 * The step of a hero: his state saved at its start (hero.md, "2. Objects"), the stored one of the spec, and what he met
 * during it, the tiles that stopped him, the object under his feet, the ground that hurts him and the let go of a
 * rope. Written at the start of each step, then by the collision and {@link HeroContacts}.
 */
final class HeroStep
{
    /** Middle of the body at the start of the step, m. */
    double startX;
    /** Feet at the start of the step, m. */
    double startFeet;
    /** Horizontal speed at the start of the step, the stored one of the spec, m/s. */
    double storedSpeedX;
    /** Vertical speed at the start of the step, m/s. */
    double storedSpeedY;
    /** Ground type at the start of the step. */
    int oldGround;
    /** He let go of a rope in this step: no test of the map. */
    boolean letGo;
    /** A tile stopped his rise in this step. */
    boolean ceiling;
    /** A tile stopped him on a side in this step. */
    boolean wall;
    /** A tile carried him up in this step. */
    boolean floor;
    /** The object under his feet in this step, {@link World#NO_OBJECT} for none. */
    long platform = World.NO_OBJECT;
    /** Horizontal speed of the object that carried him, m/s. */
    double platformX;
    /** Vertical speed of the object that carried him, m/s. */
    double platformY;
    /** Marks of the damaging and deadly ground under his feet in this step. */
    int hazard;
    /** He landed in this step. */
    boolean landing;

    /**
     * Create the step of the start of a life.
     */
    HeroStep()
    {
        super();
    }

    /**
     * Put the step of the start of a life: no stored speed, no contact. The place is saved at the start of each step.
     */
    void reset()
    {
        storedSpeedX = 0.0;
        storedSpeedY = 0.0;
        oldGround = 0;
        letGo = false;
        ceiling = false;
        wall = false;
        floor = false;
        platform = World.NO_OBJECT;
        platformX = 0.0;
        platformY = 0.0;
        hazard = 0;
        landing = false;
    }
}
