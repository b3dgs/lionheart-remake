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
import com.b3dgs.lionengine.traits.Hanger;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * The picture of each step of a hero (docs/reference/specs/hero.md, "19. Picture"), and the picture shown after the
 * delay of {@link HeroDisplay#getDelay()} (hero.md, "Change of picture"; requirement P6). The attacks choose their own
 * pictures; hanging and climbing are {@link HeroRopes}'.
 */
final class HeroPoses
{
    /** Picture on his knees (hero.md, "19. Picture", case 3: 50). */
    static final int KNEEL = 50;
    /** Picture of the pose of the victory (hero.md, "20. End": 108). */
    static final int HAPPY = 108;
    /** First picture of the run (hero.md, "19. Picture", case 9: 1). */
    private static final int RUN_FIRST = 1;
    /** First picture of the wobble (hero.md, "Wobble": 19). */
    private static final int WOBBLE = 19;
    /** Last position of the wobble (hero.md, "Wobble": 3). */
    private static final int WOBBLE_LAST = 3;
    /** First picture of the slide (hero.md, "19. Picture", case 10: 16). */
    private static final int SLIDE = 16;
    /** Margin of the counters of the pictures, pixels: a tolerance of the remake. */
    private static final double EPSILON_PIXELS = 1.0E-6;
    /** Bound of a random byte. */
    private static final int BYTE = 256;
    /** First picture of the climb without a picture to the left (hero.md, "Change of picture": 41). */
    private static final int RIGHT_ONLY_FIRST = 41;
    /** Last picture of the climb without a picture to the left (hero.md, "Change of picture": 49). */
    private static final int RIGHT_ONLY_LAST = 49;
    /** First picture of the end without a picture to the left (hero.md, "Change of picture": 104). */
    private static final int RIGHT_ONLY_END = 104;
    /** Tables of the moves. */
    private final Moves moves;
    /** Random of the play. */
    private final RandomSource random;
    /** The ropes and ledges. */
    private final HeroRopes ropes;

    /**
     * Create the pictures.
     * 
     * @param moves The tables of the moves.
     * @param random The random of the play.
     * @param ropes The ropes and ledges, which choose the pictures of hanging and climbing.
     */
    HeroPoses(Moves moves, RandomSource random, HeroRopes ropes)
    {
        super();

        this.moves = moves;
        this.random = random;
        this.ropes = ropes;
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
     * picture {@value #HAPPY} to the right (hero.md, "20. End"), but on his dragon, where he keeps the pictures of the
     * flight (owner): the pose is for a hero on his feet, as on the deck of the metal dragon.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param hanger His hang.
     * @param flight The flight of the stage: {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or
     *            {@link HeroFlight#PART}.
     */
    void update(Hero hero, Transformable transformable, Hanger hanger, int flight)
    {
        final boolean flies = fly(hero, flight);
        if (flies)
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
            ropes.hang(hero);
        }
        else if (hero.climb)
        {
            ropes.climb(hero, hanger, this);
        }
        else if (!hero.air)
        {
            ground(hero, transformable);
        }
        celebrate(hero, flies);
    }

    /**
     * Show the picture of the victory, but on his dragon.
     * 
     * @param hero The hero.
     * @param flies {@code true} if he flies on his dragon: he keeps its pictures.
     */
    private static void celebrate(Hero hero, boolean flies)
    {
        if (hero.counters.happy && !flies)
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
     * The wobble (hero.md, "Wobble"): a random next picture, kept for 8 to 15 steps.
     * 
     * @param hero The hero.
     */
    void wobble(Hero hero)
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
