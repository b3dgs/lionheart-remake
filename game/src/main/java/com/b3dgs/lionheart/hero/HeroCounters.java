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
 * on a rope or a ledge and the wobble at an edge or on a rope; with them, the ride of world 5 and the flight of world 6
 * (hero.md, "Ride, world 5", "Flight, world 6"), and the pose of the victory (hero.md, "6. Victory").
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
    /** He sits on the mount of world 5: the line of his ground is the one of the ride ({@code riding}). */
    boolean riding;
    /**
     * He is drawn on the mount, with its offset: {@link #riding} outside a stage of the flight (hero.md, "Position":
     * "World 5, {@code riding}: + offset of the mount"). On the invented ground of the flight, the deck of the metal
     * dragon, {@code riding} gives the pictures of the rider (hero.md, "19. Picture", case 1 goes to case 2) but no
     * offset.
     */
    boolean mounted;
    /** The vertical offset of his drawing over the mount, pixels, y downwards ({@link HeroRide#sit}). */
    int mountOffset;
    /** The offset of the mount when he left it, kept while he is in the air, pixels, y downwards. */
    int leftOffset;
    /** The picture of the mount of the ride, 0 to 13, from the counter of the play. Kept at a restart. */
    int mount;
    /** He stands on his dragon of world 6, or flew from it ({@code flying}). */
    boolean flying;
    /** Order of the dragon: up ({@code flying_up}), for the next step of the dragon. */
    boolean flyingUp;
    /** Order of the dragon: down ({@code flying_down}), for the next step of the dragon. */
    boolean flyingDown;
    /**
     * His dragon is over the line of the metal dragon: his horizontal speed is put to 0 before his stick, unless it is
     * to the left (objects-castle-flight.md, "82 Flugdrache", 2).
     */
    boolean halted;
    /** Fire was pressed with the stick centred on the dragon: up makes him jump ({@code jumpAllowed}). */
    boolean flightJump;
    /** Counter of the pictures on the dragon ({@code blowingInTheWind}). */
    int blowing;
    /** He takes the pose of the victory ({@code happy} not 0, hero.md, "6. Victory"): no control, picture 108. */
    boolean happy;

    /**
     * Create the counters of the start of a life.
     */
    HeroCounters()
    {
        super();
    }

    /**
     * Put the counters of the start of a life: all at 0, the climb to the right, on foot, no pose of the victory (the
     * picture of the mount is kept).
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
        riding = false;
        mounted = false;
        mountOffset = 0;
        leftOffset = 0;
        flying = false;
        flyingUp = false;
        flyingDown = false;
        flightJump = false;
        halted = false;
        happy = false;
    }
}
