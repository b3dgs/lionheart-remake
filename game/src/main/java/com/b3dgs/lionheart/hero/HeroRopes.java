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

import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.GroundProbe;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * The ropes and ledges of a hero (docs/reference/specs/hero.md, "13. Walls, ceiling, rope", "Down", "Up", "Swing" and
 * "Climb"): he catches one with his hands, hangs, turns and swings, climbs up and down, and lets it go at its end.
 */
final class HeroRopes
{
    /** Distance from the hands to the feet of a hanging hero, m (hero.md, "Variables", {@code spec_flags}: 52). */
    static final double HANG_DEPTH = Scale.toMeters(52.0);
    /** First picture along a rope (hero.md, "Left and right": 23). */
    private static final int PICTURE_ROPE = 23;
    /** Last picture along a rope (hero.md, "19. Picture", case 4: 31). */
    private static final int ROPE_LAST = 31;
    /** Picture of the turn at a ledge (hero.md, "Left and right": 40). */
    private static final int PICTURE_LEDGE_TURN = 40;
    /** Hands above the feet, m (collisions.md, "Walls, ceiling, ropes": {@code heroY - 49}). */
    private static final double HANDS = Scale.toMeters(49.0);
    /** Middle picture of the swing, position 0 (hero.md, "Swing": 35). */
    private static final int SWING = 35;
    /**
     * Highest position of the swing, and the most whole speed counted at a catch (hero.md, "Swing" and "13. Walls,
     * ceiling, rope": 3).
     */
    private static final int SWING_MAX = 3;
    /** First position of the swing for the pictures 23 to 31 (hero.md, "Left and right", {@code InitiateSwinging}). */
    private static final int[] SWING_START =
    {
        2, 3, 3, 3, 2, -2, -3, -3, -2
    };
    /** First picture of the climb (hero.md, "Climb": 39). */
    private static final int CLIMB = 39;
    /** Picture at a ledge (hero.md, "Swing": 39). */
    private static final int LEDGE = 39;
    /** Value of the counter of the pictures at a ledge, m (hero.md, "Swing": 15.0). */
    private static final double LEDGE_COUNT = Scale.toMeters(15.0);
    /** Distance under which two heights are the same, m: a tolerance of the remake. */
    private static final double EPSILON = 1.0E-6;
    /** Margin of the counters of the pictures, pixels: a tolerance of the remake. */
    private static final double EPSILON_PIXELS = 1.0E-6;
    /** Tables of the moves. */
    private final Moves moves;
    /** Search of the line the hands cross. */
    private final GroundProbe probe;
    /** Result of the probe. */
    private final GroundContact contact = new GroundContact();

    /**
     * Create the ropes and ledges.
     * 
     * @param moves The tables of the moves.
     * @param collision The collision of the play.
     */
    HeroRopes(Moves moves, CollisionSystem collision)
    {
        super();

        this.moves = moves;
        probe = new GroundProbe(collision);
    }

    /**
     * Catch a rope or a ledge with the hands (collisions.md, "Walls, ceiling, ropes"; hero.md, "Catches a rope or
     * ledge"): in the air or from an object, not rising, down released, the hands crossed its line in this step.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param ground The ground under the feet.
     * @return {@code true} if caught.
     */
    boolean catchLine(Hero hero, Transformable transformable, HeroGround ground)
    {
        boolean caught = false;
        if (canCatch(hero))
        {
            caught = findLine(hero, transformable, ground);
        }
        return caught;
    }

    /**
     * Tell whether he may catch a line: in the air or from an object, not hanging, not rising, down released.
     * 
     * @param hero The hero.
     * @return {@code true} if he may catch.
     */
    private static boolean canCatch(Hero hero)
    {
        final boolean free = hero.air || hero.step.oldGround < 0;
        return free && !hero.hang && !hero.stick.down && hero.step.storedSpeedY <= 0.0;
    }

    /**
     * Find a rope or a ledge whose line the hands crossed in this step, and hang from it.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param ground The ground under the feet.
     * @return {@code true} if caught.
     */
    private boolean findLine(Hero hero, Transformable transformable, HeroGround ground)
    {
        final double start = hero.step.startFeet + HANDS;
        final double end = HeroSystem.feet(transformable) + HANDS;
        boolean found = false;
        if (end <= start)
        {
            probe.probe(transformable.getX(), start + EPSILON, 0.0, EPSILON, start - end + 2.0 * EPSILON, contact);
            found = contact.isFound(GroundContact.LEFT)
                    && (contact.getMarks(GroundContact.LEFT) & (Marks.ROPE | Marks.CLIMBING)) != 0;
            if (found)
            {
                grab(hero,
                     transformable,
                     contact.getHeight(GroundContact.LEFT),
                     contact.getMarks(GroundContact.LEFT),
                     ground);
            }
        }
        return found;
    }

    /**
     * Hang from the line caught: hands on it, both speeds 0, the swing started by the speed he had.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param y The line, m.
     * @param found The marks of the line.
     * @param ground The ground under the feet, which reads the slope of the line.
     */
    private static void grab(Hero hero, Transformable transformable, double y, int found, HeroGround ground)
    {
        HeroSystem.place(transformable, transformable.getX(), y);
        hero.speedX = 0.0;
        hero.speedY = 0.0;
        hero.hang = true;
        hero.air = false;
        hero.landed = 0;
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.assist.coyote = 0;
        hero.ledge = (found & Marks.CLIMBING) != 0;
        hero.ground = ground.slope(transformable.getX(), y);
        hero.entry = hero.ground;
        hero.entryHang = true;
        if (hero.ground == 0)
        {
            final int d = (int) Math.floor(Scale.toPixels(hero.step.storedSpeedX * Scale.STEP_SECONDS));
            if (d != 0)
            {
                hero.right = d > 0;
            }
            hero.counters.swingPower = Math.min(Math.abs(d) + 1, SWING_MAX);
        }
        else
        {
            hero.counters.swingPower = SWING_MAX;
        }
    }

    /**
     * Let go of a rope (hero.md, "Down", then "Starts to fall"): no move and no test of the map in this step; the
     * hero drops after the collision ({@link HeroContacts}).
     * 
     * @param hero The hero.
     */
    static void letGo(Hero hero)
    {
        hero.step.letGo = true;
    }

    /**
     * Let the line go to start a fall, at the end of a rope as on down (hero.md, "15. Stands, falls or lands",
     * "Starts to fall").
     * 
     * @param hero The hero, hanging.
     * @return The drop to add to the one of the fall, from the hands to the feet, m.
     */
    static double release(Hero hero)
    {
        hero.hang = false;
        hero.ledge = false;
        hero.climb = false;
        return HANG_DEPTH;
    }

    /**
     * Down on a rope (hero.md, "Down"): he starts to climb down.
     * 
     * @param hero The hero, on a rope.
     */
    void climbDown(Hero hero)
    {
        hero.climb = true;
        hero.right = true;
        hero.speedX = 0.0;
        hero.jumpPower = 0.0;
        hero.counters.climbCount = moves.pictures.climbDown;
    }

    /**
     * Up while hanging: he climbs up, from a horizontal rope or a ledge, if up was released.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    static void climbUp(Hero hero, double rest)
    {
        if (!hero.climb && hero.jumpPower < 0.0 && Double.compare(rest, 0.0) == 0)
        {
            hero.counters.climbRight = hero.right;
            hero.climb = true;
            hero.right = true;
            hero.speedX = 0.0;
            hero.jumpPower = 0.0;
            hero.counters.climbCount = -1;
        }
    }

    /**
     * Turn round while hanging: the first picture along the rope, or the turn at a ledge.
     * 
     * @param hero The hero.
     */
    void turnHanging(Hero hero)
    {
        hero.picture = PICTURE_ROPE;
        if (hero.ledge)
        {
            hero.picture = PICTURE_LEDGE_TURN;
            hero.counters.swingFrame = 0;
            hero.counters.swingLock = moves.pictures.ledge;
        }
    }

    /**
     * Start the swing from the picture along the rope (hero.md, "Left and right").
     * 
     * @param hero The hero.
     */
    static void initiateSwinging(Hero hero)
    {
        if (hero.picture >= PICTURE_ROPE && hero.picture <= ROPE_LAST)
        {
            hero.counters.swingLock = 0;
            hero.counters.swingFrame = SWING_START[hero.picture - PICTURE_ROPE];
            hero.counters.swingPower = hero.counters.swingFrame;
        }
    }

    /**
     * Hanging (hero.md, "19. Picture", case 4): along a horizontal rope, else the swing.
     * 
     * @param hero The hero.
     */
    void hang(Hero hero)
    {
        final boolean flat = Double.compare(moves.hangRest[hero.entry + 1], 0.0) == 0;
        if (flat && !hero.ledge && Double.compare(hero.speedX, 0.0) != 0)
        {
            hero.counters.animCount += Math.abs(hero.speedX) * Scale.STEP_SECONDS;
            if (hero.counters.animCount >= moves.pictures.hang - Scale.toMeters(EPSILON_PIXELS))
            {
                hero.counters.animCount = 0.0;
                hero.picture = nextAlong(hero.picture);
            }
        }
        else
        {
            swing(hero, flat);
        }
    }

    /**
     * Get the next picture along a rope.
     * 
     * @param picture The current picture.
     * @return The next picture, the first one after the last or from another pose.
     */
    private static int nextAlong(int picture)
    {
        final int next = picture + 1;
        if (next < PICTURE_ROPE || next > ROPE_LAST)
        {
            return PICTURE_ROPE;
        }
        return next;
    }

    /**
     * The swing (hero.md, "Left and right"): each position for 6 steps, fading on a horizontal rope.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private void swing(Hero hero, boolean flat)
    {
        hero.counters.swingLock--;
        if (hero.ledge || hero.wobble)
        {
            if (hero.counters.swingLock < 0)
            {
                hero.picture = LEDGE;
                hero.counters.animCount = LEDGE_COUNT;
            }
            return;
        }
        if (hero.counters.swingLock < 0)
        {
            hero.counters.swingLock = moves.pictures.swing;
            nextSwing(hero, flat);
        }
        hero.picture = SWING + hero.counters.swingFrame;
    }

    /**
     * The next position of the swing.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private static void nextSwing(Hero hero, boolean flat)
    {
        final int power = hero.counters.swingPower;
        if (power > 0)
        {
            if (hero.counters.swingFrame == power)
            {
                hero.counters.swingPower = -power;
                hero.counters.swingFrame--;
            }
            else
            {
                hero.counters.swingFrame++;
            }
        }
        else if (power < 0)
        {
            if (hero.counters.swingFrame == power)
            {
                hero.counters.swingPower = -power - (flat ? 1 : 0);
                hero.counters.swingFrame++;
            }
            else
            {
                hero.counters.swingFrame--;
            }
        }
        if (!flat && Math.abs(hero.counters.swingPower) != SWING_MAX)
        {
            hero.counters.swingPower = SWING_MAX;
        }
    }

    /**
     * The climb (hero.md, "Climb"): up from a rope or a ledge, down from a rope.
     * 
     * @param hero The hero.
     * @param poses The pictures, for the wobble at the end on a rope.
     */
    void climb(Hero hero, HeroPoses poses)
    {
        hero.right = true;
        if (hero.hang)
        {
            hero.counters.climbCount++;
            if (hero.counters.climbCount >= moves.pictures.climbUp)
            {
                endUp(hero, poses);
            }
            else if (hero.counters.climbCount % moves.pictures.climb == 0)
            {
                hero.picture = CLIMB + hero.counters.climbCount / moves.pictures.climb;
            }
        }
        else
        {
            hero.counters.climbCount--;
            if (hero.counters.climbCount <= 0)
            {
                endDown(hero);
            }
            else if (hero.counters.climbCount % moves.pictures.climb == 0)
            {
                hero.picture = CLIMB + hero.counters.climbCount / moves.pictures.climb;
            }
        }
    }

    /**
     * The end of the climb up: on the rope, wobbling, or at a ledge standing, looking left.
     * 
     * @param hero The hero.
     * @param poses The pictures.
     */
    private static void endUp(Hero hero, HeroPoses poses)
    {
        hero.climb = false;
        hero.hang = false;
        hero.entryHang = false;
        if (hero.ledge)
        {
            hero.ledge = false;
            hero.right = false;
            hero.picture = Hero.STAND;
        }
        else
        {
            hero.onRope = true;
            hero.wobble = true;
            hero.right = hero.counters.climbRight;
            poses.wobble(hero);
        }
    }

    /**
     * The end of the climb down: he hangs, looking left; the picture is kept in this step.
     * 
     * @param hero The hero.
     */
    private static void endDown(Hero hero)
    {
        hero.onRope = false;
        hero.climb = false;
        hero.wobble = false;
        hero.right = false;
        hero.hang = true;
        hero.entryHang = true;
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.counters.swingPower = 2;
    }
}
