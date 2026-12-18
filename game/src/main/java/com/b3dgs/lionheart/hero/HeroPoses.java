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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * The picture of each step of a hero (docs/reference/specs/hero.md, "19. Picture"), and the picture shown after the
 * delay of {@link Hero#getPictureDelay()} (hero.md, "Change of picture"; requirement P6). The attacks choose their
 * own pictures (batch G07).
 */
final class HeroPoses
{
    /** Picture on his knees. */
    static final int KNEEL = 50;
    /** First picture of the run. */
    private static final int RUN_FIRST = 1;
    /** First picture of the wobble. */
    private static final int WOBBLE = 19;
    /** Last position of the wobble. */
    private static final int WOBBLE_LAST = 3;
    /** Middle picture of the swing, position 0. */
    private static final int SWING = 35;
    /** First picture of the climb. */
    private static final int CLIMB = 39;
    /** Picture at a ledge. */
    private static final int LEDGE = 39;
    /** Value of the counter of the pictures at a ledge, m (hero.md, "Swing": 15.0). */
    private static final double LEDGE_COUNT = Scale.toMeters(15.0);
    /** First picture of the slide. */
    private static final int SLIDE = 16;
    /** Last picture along a rope. */
    private static final int ROPE_LAST = 31;
    /** Highest position of the swing. */
    private static final int SWING_MAX = 3;
    /** Margin of the counters of the pictures, pixels. */
    private static final double EPSILON_PIXELS = 1.0E-6;
    /** Bound of a random byte. */
    private static final int BYTE = 256;
    /** First picture of the climb without a picture to the left (hero.md, "Change of picture"). */
    private static final int RIGHT_ONLY_FIRST = 41;
    /** Last picture of the climb without a picture to the left. */
    private static final int RIGHT_ONLY_LAST = 49;
    /** First picture of the end without a picture to the left. */
    private static final int RIGHT_ONLY_END = 104;

    /** Tables of the moves. */
    private final Moves moves;
    /** Random of the play. */
    private final RandomSource random;

    /**
     * Create the pictures.
     * 
     * @param moves The tables of the moves.
     * @param random The random of the play.
     */
    HeroPoses(Moves moves, RandomSource random)
    {
        super();

        this.moves = moves;
        this.random = random;
    }

    /**
     * Choose the picture of the step (hero.md, "19. Picture"): the first case that applies.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void update(Hero hero, Transformable transformable)
    {
        if (hero.kneel)
        {
            hero.picture = KNEEL;
        }
        else if (hero.hang && !hero.climb)
        {
            hang(hero);
        }
        else if (hero.climb)
        {
            climb(hero);
        }
        else if (!hero.air)
        {
            ground(hero, transformable);
        }
    }

    /**
     * Show the picture wanted with its direction (hero.md, "Change of picture"): at once without delay; else the wish
     * of a step is copied from the next step on, and shown once it was wanted for the steps of the delay in a row. A
     * copy interrupted by the picture shown is kept.
     * 
     * @param hero The hero.
     */
    void show(Hero hero)
    {
        final boolean right = hero.right || isRightOnly(hero.picture);
        final int wish = hero.picture * 2 + (right ? 1 : 0);
        if (hero.delay == 0)
        {
            hero.shown = hero.picture;
            hero.shownRight = right;
        }
        else
        {
            final int copy = hero.wished;
            hero.wished = wish;
            if (copy != hero.shown * 2 + (hero.shownRight ? 1 : 0))
            {
                copy(hero, copy);
            }
        }
    }

    /**
     * Copy a picture wished for the display, shown once wished for the steps of the delay.
     * 
     * @param hero The hero.
     * @param copy The picture and direction wished in the previous step.
     */
    private static void copy(Hero hero, int copy)
    {
        if (copy == hero.pending)
        {
            hero.pendingSteps++;
        }
        else
        {
            hero.pending = copy;
            hero.pendingSteps = 1;
        }
        if (hero.pendingSteps >= hero.delay)
        {
            hero.shown = copy / 2;
            hero.shownRight = copy % 2 != 0;
        }
    }

    /**
     * Tell whether a picture has no version to the left (hero.md, "Change of picture").
     * 
     * @param picture The picture.
     * @return {@code true} if shown to the right only.
     */
    private static boolean isRightOnly(int picture)
    {
        return picture >= RIGHT_ONLY_FIRST && picture <= RIGHT_ONLY_LAST || picture >= RIGHT_ONLY_END;
    }

    /**
     * On the ground: stand, run or slide.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void ground(Hero hero, Transformable transformable)
    {
        if (Double.compare(hero.speedX, 0.0) == 0)
        {
            stand(hero);
        }
        else if (hero.picture == HeroSystem.PICTURE_LAND && hero.ground < HeroContacts.SLOPE_45 && !hero.left
                 && !hero.rightPressed)
        {
            return;
        }
        else if (hero.speedX > 0.0 && hero.ground == HeroContacts.STEEP
                 || hero.speedX < 0.0 && hero.ground == HeroContacts.STEEP + 1)
        {
            slide(hero);
        }
        else
        {
            run(hero, transformable);
        }
    }

    /**
     * No speed (hero.md, "19. Picture", case 8): the landing ends, then he stands or wobbles.
     * 
     * @param hero The hero.
     */
    private void stand(Hero hero)
    {
        hero.landed--;
        if (hero.landed < 0)
        {
            hero.landed = 0;
            hero.animCount = 0.0;
            if (hero.wobble)
            {
                wobble(hero);
            }
            else
            {
                hero.picture = Hero.STAND;
            }
        }
    }

    /**
     * The run (hero.md, "Run"): one picture for each 6 pixels, at most 3 counted in a step. On a rope he falls from it.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void run(Hero hero, Transformable transformable)
    {
        hero.landed = 0;
        hero.animCount += Math.min(Math.abs(hero.speedX) * Scale.STEP_SECONDS, moves.runStep);
        if (hero.onRope)
        {
            hero.onRope = false;
            hero.wobble = false;
            hero.air = true;
            HeroSystem.place(transformable, transformable.getX(), HeroSystem.feet(transformable) - Scale.toMeters(1.0));
        }
        if (hero.animCount >= moves.run - Scale.toMeters(EPSILON_PIXELS))
        {
            hero.animCount -= moves.run;
            hero.picture++;
            if (hero.picture >= Hero.STAND)
            {
                hero.picture = RUN_FIRST;
            }
        }
    }

    /**
     * The slide down a 60 degree slope, by its speed (hero.md, "Slide").
     * 
     * @param hero The hero.
     */
    private void slide(Hero hero)
    {
        final double speed = Math.abs(hero.speedX);
        if (speed <= moves.slide)
        {
            hero.picture = SLIDE;
        }
        else if (speed <= moves.slideFast)
        {
            hero.picture = SLIDE + 1;
        }
        else
        {
            hero.picture = SLIDE + 2;
        }
    }

    /**
     * Hanging (hero.md, "19. Picture", case 4): along a horizontal rope, else the swing.
     * 
     * @param hero The hero.
     */
    private void hang(Hero hero)
    {
        final boolean flat = Double.compare(moves.hangRest[hero.entry + 1], 0.0) == 0;
        if (flat && !hero.ledge && Double.compare(hero.speedX, 0.0) != 0)
        {
            hero.animCount += Math.abs(hero.speedX) * Scale.STEP_SECONDS;
            if (hero.animCount >= moves.hang - Scale.toMeters(EPSILON_PIXELS))
            {
                hero.animCount = 0.0;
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
        if (next < HeroSystem.PICTURE_ROPE || next > ROPE_LAST)
        {
            return HeroSystem.PICTURE_ROPE;
        }
        return next;
    }

    /**
     * The swing (hero.md, "Swing"): each position for 6 steps, fading on a horizontal rope.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private void swing(Hero hero, boolean flat)
    {
        hero.swingLock--;
        if (hero.ledge || hero.wobble)
        {
            if (hero.swingLock < 0)
            {
                hero.picture = LEDGE;
                hero.animCount = LEDGE_COUNT;
            }
            return;
        }
        if (hero.swingLock < 0)
        {
            hero.swingLock = moves.swing;
            nextSwing(hero, flat);
        }
        hero.picture = SWING + hero.swingFrame;
    }

    /**
     * The next position of the swing.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private static void nextSwing(Hero hero, boolean flat)
    {
        final int power = hero.swingPower;
        if (power > 0)
        {
            if (hero.swingFrame == power)
            {
                hero.swingPower = -power;
                hero.swingFrame--;
            }
            else
            {
                hero.swingFrame++;
            }
        }
        else if (power < 0)
        {
            if (hero.swingFrame == power)
            {
                hero.swingPower = -power - (flat ? 1 : 0);
                hero.swingFrame++;
            }
            else
            {
                hero.swingFrame--;
            }
        }
        if (!flat && Math.abs(hero.swingPower) != SWING_MAX)
        {
            hero.swingPower = SWING_MAX;
        }
    }

    /**
     * The climb (hero.md, "Climb"): up from a rope or a ledge, down from a rope.
     * 
     * @param hero The hero.
     */
    private void climb(Hero hero)
    {
        hero.right = true;
        if (hero.hang)
        {
            hero.climbCount++;
            if (hero.climbCount >= moves.climbUp)
            {
                endUp(hero);
            }
            else if (hero.climbCount % moves.climb == 0)
            {
                hero.picture = CLIMB + hero.climbCount / moves.climb;
            }
        }
        else
        {
            hero.climbCount--;
            if (hero.climbCount <= 0)
            {
                endDown(hero);
            }
            else if (hero.climbCount % moves.climb == 0)
            {
                hero.picture = CLIMB + hero.climbCount / moves.climb;
            }
        }
    }

    /**
     * The end of the climb up: on the rope, wobbling, or at a ledge standing, looking left.
     * 
     * @param hero The hero.
     */
    private void endUp(Hero hero)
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
            hero.right = hero.climbRight;
            wobble(hero);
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
        hero.swingFrame = 0;
        hero.swingLock = 0;
        hero.swingPower = 2;
    }

    /**
     * The wobble (hero.md, "Wobble"): a random next picture, kept for 8 to 15 steps.
     * 
     * @param hero The hero.
     */
    private void wobble(Hero hero)
    {
        hero.wackCount--;
        if (hero.wackCount < 0)
        {
            final int r = random.nextInt(BYTE);
            if (hero.wackFrame == 0)
            {
                hero.wackFrame = 1;
            }
            else if (hero.wackFrame == WOBBLE_LAST)
            {
                hero.wackFrame = WOBBLE_LAST - 1;
            }
            else
            {
                hero.wackFrame += (r & 1) == 1 ? -1 : 1;
            }
            hero.wackCount = moves.wobble + (r >> 1 & moves.wobbleRandom);
        }
        hero.picture = WOBBLE + hero.wackFrame;
    }
}
