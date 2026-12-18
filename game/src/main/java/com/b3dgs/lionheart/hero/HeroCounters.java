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
 * The counters that drive the pictures of a hero (hero.md, "Variables"): the run and the rope, the climb, the swing
 * on a rope or a ledge and the wobble at an edge or on a rope.
 */
final class HeroCounters
{
    /** Counter of the pictures of the run and of the rope, m. */
    double animCount;
    /** Progress of a climb. */
    int climbCount;
    /** Direction before a climb up. */
    boolean climbRight;
    /** Position of the swing, -3 to 3. */
    int swingFrame;
    /** Target of the swing. */
    int swingPower;
    /** Delay of the swing. */
    int swingLock;
    /** Picture of the wobble, 0 to 3. */
    int wackFrame;
    /** Delay of the wobble. */
    int wackCount;

    /**
     * Create the counters of the start of a life.
     */
    HeroCounters()
    {
        super();
    }

    /**
     * Put the counters of the start of a life: all at 0, the climb to the right.
     */
    void reset()
    {
        animCount = 0.0;
        climbCount = 0;
        climbRight = true;
        swingFrame = 0;
        swingPower = 0;
        swingLock = 0;
        wackFrame = 0;
        wackCount = 0;
    }
}
