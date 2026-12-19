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
    /** Picture of the pose of the victory (hero.md, "20. End"). */
    static final int HAPPY = 108;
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
     * The picture on the dragon (hero.md, "19. Picture", case 1): on the ground of a stage of the flight he flies
     * outside a boss part; flying, the pictures 117 to 120 go by {@code blowingInTheWind}.
     * 
     * @param hero The hero.
     * @param flight The flight of the stage.
     * @return {@code true} if he flies on the ground: he looks right.
     */
    private static boolean fly(Hero hero, int flight)
    {
        if (flight == HeroFlight.STAGE && !hero.air)
        {
            hero.counters.flying = true;
        }
        final boolean flies = flight != HeroFlight.NONE && hero.counters.flying && !hero.air;
        if (flies)
        {
            hero.counters.blowing++;
            hero.picture = HeroFlight.getPicture(hero.counters.blowing);
        }
        return flies;
    }

    /**
     * Choose the picture of the step (hero.md, "19. Picture"): the first case that applies. On the mount (case 2) he
     * looks right and shows the rider of the picture of the mount; the stroke 10 is chosen by the fight after. On the
     * ground of a stage of the flight (case 1) he flies outside a boss part; flying, he looks right and shows the
     * pictures 117 to 120; the stroke 11 is chosen by the fight after. In the pose of the victory he then shows the
     * picture {@value #HAPPY} to the right (hero.md, "20. End").
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param flight The flight of the stage: {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or
     *            {@link HeroFlight#PART}.
     */
    void update(Hero hero, Transformable transformable, int flight)
    {
        if (fly(hero, flight))
        {
            hero.right = true;
        }
        else if (hero.counters.riding && !hero.air)
        {
            hero.right = true;
            hero.picture = HeroRide.getRider(hero.counters.mount);
        }
        else if (hero.kneel)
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
        if (hero.counters.happy)
        {
            hero.picture = HAPPY;
            hero.right = true;
        }
    }

    /**
     * Show the picture wanted with its direction (hero.md, "Change of picture"): at once without delay; else the wish
     * of a step is copied from the next step on, and shown once it was wanted for the steps of the delay in a row. A
     * copy interrupted by the picture shown is kept.
     * 
     * @param hero The hero.
     */
    static void show(Hero hero)
    {
        final boolean right = hero.right || isRightOnly(hero.picture);
        final int wish = hero.picture * 2 + (right ? 1 : 0);
        if (hero.display.delay == 0)
        {
            hero.display.shown = hero.picture;
            hero.display.shownRight = right;
        }
        else
        {
            final int copy = hero.display.wished;
            hero.display.wished = wish;
            if (copy != hero.display.shown * 2 + (hero.display.shownRight ? 1 : 0))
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
        if (copy == hero.display.pending)
        {
            hero.display.pendingSteps++;
        }
        else
        {
            hero.display.pending = copy;
            hero.display.pendingSteps = 1;
        }
        if (hero.display.pendingSteps >= hero.display.delay)
        {
            hero.display.shown = copy / 2;
            hero.display.shownRight = copy % 2 != 0;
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
        else if (!isLanding(hero))
        {
            move(hero, transformable);
        }
    }

    /**
     * Tell whether the picture of the landing stays: on a flat ground or a gentle slope, the stick to no side.
     * 
     * @param hero The hero.
     * @return {@code true} if the picture of the landing is kept.
     */
    private static boolean isLanding(Hero hero)
    {
        return hero.picture == HeroSystem.PICTURE_LAND
               && hero.ground < HeroContacts.SLOPE_45
               && !hero.stick.left
               && !hero.stick.right;
    }

    /**
     * Moving on the ground: slide down a steep slope, else run.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void move(Hero hero, Transformable transformable)
    {
        if (hero.speedX > 0.0 && hero.ground == HeroContacts.STEEP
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
            hero.counters.animCount = 0.0;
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
        hero.counters.animCount += Math.min(Math.abs(hero.speedX) * Scale.STEP_SECONDS, moves.pictures.runStep);
        if (hero.onRope)
        {
            hero.onRope = false;
            hero.wobble = false;
            hero.air = true;
            HeroSystem.place(transformable, transformable.getX(), HeroSystem.feet(transformable) - Scale.toMeters(1.0));
        }
        if (hero.counters.animCount >= moves.pictures.run - Scale.toMeters(EPSILON_PIXELS))
        {
            hero.counters.animCount -= moves.pictures.run;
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
        if (speed <= moves.pictures.slide)
        {
            hero.picture = SLIDE;
        }
        else if (speed <= moves.pictures.slideFast)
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
     */
    private void climb(Hero hero)
    {
        hero.right = true;
        if (hero.hang)
        {
            hero.counters.climbCount++;
            if (hero.counters.climbCount >= moves.pictures.climbUp)
            {
                endUp(hero);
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
            hero.right = hero.counters.climbRight;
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
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.counters.swingPower = 2;
    }

    /**
     * The wobble (hero.md, "Wobble"): a random next picture, kept for 8 to 15 steps.
     * 
     * @param hero The hero.
     */
    private void wobble(Hero hero)
    {
        hero.counters.wackCount--;
        if (hero.counters.wackCount < 0)
        {
            final int r = random.nextInt(BYTE);
            if (hero.counters.wackFrame == 0)
            {
                hero.counters.wackFrame = 1;
            }
            else if (hero.counters.wackFrame == WOBBLE_LAST)
            {
                hero.counters.wackFrame = WOBBLE_LAST - 1;
            }
            else
            {
                hero.counters.wackFrame += (r & 1) == 1 ? -1 : 1;
            }
            hero.counters.wackCount = moves.pictures.wobble + (r >> 1 & moves.pictures.wobbleRandom);
        }
        hero.picture = WOBBLE + hero.counters.wackFrame;
    }
}
