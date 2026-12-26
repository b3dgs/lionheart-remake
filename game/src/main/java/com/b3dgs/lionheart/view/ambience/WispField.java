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
package com.b3dgs.lionheart.view.ambience;

import java.util.Arrays;

import com.b3dgs.lionengine.Easing;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * Wisps, small lights that live some seconds in the open air of a level: each one comes slowly at a random place, goes
 * its way on a slow curve, pulses, then goes out and rests before it comes elsewhere. The whole way is chosen at its
 * birth, clear of the walls, of the grounds and of the water: a place where there is none has no wisp.
 */
final class WispField
{
    /** Fewest steps of a life. */
    static final int SHORTEST_LIFE = 6 * Scale.RATE;
    /** Most steps of a life. */
    static final int LONGEST_LIFE = 15 * Scale.RATE;
    /** Fewest steps of a pulse. */
    static final int SHORTEST_PULSE = 2 * Scale.RATE;
    /** Most steps of a pulse. */
    static final int LONGEST_PULSE = 4 * Scale.RATE;
    /** Steps in which a wisp comes. */
    static final int COMING = 2 * Scale.RATE;
    /** Steps in which it goes out. */
    static final int GOING = 5 * Scale.RATE / 2;
    /** Fewest lines from the middle of a wisp to the surface of the water. */
    static final int OVER_WATER = 14;
    /** Fewest steps of a rest. */
    private static final int SHORTEST_REST = 2 * Scale.RATE;
    /** Most steps of a rest. */
    private static final int LONGEST_REST = 12 * Scale.RATE;
    /** Fewest steps before another place is tried, when one was refused. */
    private static final int SHORTEST_WAIT = Scale.RATE / 2;
    /** Most steps before another place is tried. */
    private static final int LONGEST_WAIT = 2 * Scale.RATE;
    /** The part of its time that a wisp lives where all is open air. */
    private static final double LIVING =
                                       (double) (SHORTEST_LIFE + LONGEST_LIFE)
                                         / (SHORTEST_LIFE + LONGEST_LIFE + SHORTEST_REST + LONGEST_REST);
    /** Columns out of the view where a wisp may be: a camera that goes there meets it whole. */
    private static final int BESIDE = 160;
    /** Lines out of the view where a wisp may be. */
    private static final int OVER = 48;
    /** Pixels out of there where a wisp is lost. */
    private static final int LOST = 96;
    /** Most tiles to what is drawn, or to the water, where a wisp comes: none in the high sky. */
    private static final int NEAREST = 5;
    /** Fewest pixels between two wisps when one comes. */
    private static final double APART = 56.0;
    /** Ways tried from a place. */
    private static final int TRIES = 6;
    /** Steps between two places of a way that are looked at. */
    private static final int LOOK = 3;
    /** Largest straight part of the speed on x, pixels by step. */
    private static final double SPEED_X = 0.22;
    /** Largest straight part of the speed on y. */
    private static final double SPEED_Y = 0.1;
    /** Narrowest curve on both sides of the straight way, pixels. */
    private static final double NARROWEST = 7.0;
    /** Widest curve. */
    private static final double WIDEST = 20.0;
    /** Shortest turn of a curve, steps. */
    private static final double SHORTEST_TURN = 5.0 * Scale.RATE;
    /** Longest turn of a curve, steps. */
    private static final double LONGEST_TURN = 10.0 * Scale.RATE;
    /** A whole turn, radians. */
    private static final double TURN = 2.0 * Math.PI;
    /** Pixels in a square meter. */
    private static final double SQUARE = Scale.PIXELS_PER_METER * Scale.PIXELS_PER_METER;

    /** The wisps at once by square meter of open air. */
    private final double density;
    /** The source of the wisps. */
    private final RandomSource random;
    /** The steps since the birth, or since the start of the rest. */
    private final int[] steps;
    /** The steps of the life or of the rest. */
    private final int[] lengths;
    /** What lives. */
    private final boolean[] here;
    /** The way on x. */
    private final Way[] waysX;
    /** The way on y, y downwards. */
    private final Way[] waysY;
    /** The steps of a pulse. */
    private final int[] pulses;
    /** The tones. */
    private final int[] tones;
    /** The sizes. */
    private final int[] sizes;
    /** The cuts of the air at the last step. */
    private int cuts;

    /**
     * Create the wisps, all at rest.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The wisps at once by square meter of open air.
     * @param random The source of the wisps.
     */
    WispField(AmbienceSetup setup, double density, RandomSource random)
    {
        super();

        this.density = density;
        this.random = random;
        final int count = getCount(setup.width(), setup.height());
        steps = new int[count];
        lengths = new int[count];
        here = new boolean[count];
        waysX = new Way[count];
        waysY = new Way[count];
        pulses = new int[count];
        tones = new int[count];
        sizes = new int[count];
        Arrays.setAll(waysX, i -> new Way());
        Arrays.setAll(waysY, i -> new Way());
        Arrays.setAll(lengths, i -> random.nextInt(LONGEST_REST));
    }

    /**
     * Get the number of wisps, living or at rest, in a view and around it.
     * 
     * @param width The width of the view.
     * @param height The height of the view.
     * @return The number.
     */
    private int getCount(int width, int height)
    {
        final double area = (width + 2.0 * BESIDE) * (height + 2.0 * OVER) / SQUARE;
        return Math.max(1, (int) Math.round(density * area / LIVING));
    }

    /**
     * Move by one step.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        final int count = getCount(air.getDrawnWidth(), air.getHeight());
        final boolean cut = cuts != air.getCuts();
        cuts = air.getCuts();
        for (int i = 0; i < here.length; i++)
        {
            steps[i]++;
            if (here[i] && cut)
            {
                enter(air, i);
            }
            if (here[i])
            {
                live(air, i);
            }
            else if (steps[i] >= lengths[i] && i < count)
            {
                start(air, i);
            }
        }
    }

    /**
     * Go on living: until the end of the life, or until the view is far.
     * 
     * @param air The air.
     * @param index The index of the wisp.
     */
    private void live(Air air, int index)
    {
        final boolean near = isNear(air, getColumn(index, 1.0), getLine(air, index, 1.0), LOST);
        if (steps[index] >= lengths[index] || !near)
        {
            rest(index, SHORTEST_REST, LONGEST_REST);
        }
    }

    /**
     * Go on in another part of the level or in another one, that is under the air since the last step: a wisp under the
     * water there is lost, one that has a wall on its way goes out.
     * 
     * @param air The air.
     * @param index The index of the wisp.
     */
    private void enter(Air air, int index)
    {
        final int left = lengths[index] - steps[index];
        if (waysY[index].get(steps[index]) > air.getSurface() - OVER_WATER)
        {
            rest(index, SHORTEST_WAIT, LONGEST_WAIT);
        }
        else if (left > GOING && !isOpen(air, index, steps[index], lengths[index]))
        {
            lengths[index] = steps[index] + GOING;
        }
    }

    /**
     * Rest.
     * 
     * @param index The index of the wisp.
     * @param shortest The fewest steps.
     * @param longest The most steps.
     */
    private void rest(int index, int shortest, int longest)
    {
        here[index] = false;
        steps[index] = 0;
        lengths[index] = random.nextInt(shortest, longest);
    }

    /**
     * Come at a random place, or wait and try another one if it is not in the open air.
     * 
     * @param air The air.
     * @param index The index of the wisp.
     */
    private void start(Air air, int index)
    {
        final double x = air.getLeft() + random.nextDouble(-BESIDE, (double) air.getDrawnWidth() + BESIDE);
        final double half = air.getHeight() / 2.0 + OVER;
        final double y = air.getY() + random.nextDouble(-half, half);
        final int life = random.nextInt(SHORTEST_LIFE, LONGEST_LIFE);
        boolean found = false;
        if (isOpen(air, x, y) && isLow(air, x, y) && isAlone(x, y))
        {
            for (int i = 0; i < TRIES && !found; i++)
            {
                waysX[index].choose(random, x, SPEED_X);
                waysY[index].choose(random, y, SPEED_Y);
                found = isOpen(air, index, 0, life);
            }
        }
        rest(index, SHORTEST_WAIT, LONGEST_WAIT);
        if (found)
        {
            here[index] = true;
            lengths[index] = life;
            pulses[index] = random.nextInt(SHORTEST_PULSE, LONGEST_PULSE);
            tones[index] = random.nextInt(WispPictures.TONES);
            sizes[index] = random.nextInt(WispPictures.SIZES);
        }
    }

    /**
     * Tell if a place is in the view or near it.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air.
     * @param more The pixels around the place where the wisps come.
     * @return {@code true} if it is.
     */
    private static boolean isNear(Air air, double x, double y, int more)
    {
        final double column = x - air.getLeft();
        return column > -BESIDE - more
               && column < air.getDrawnWidth() + BESIDE + more
               && Math.abs(y - air.getY()) < air.getHeight() / 2.0 + OVER + more;
    }

    /**
     * Tell if a place is among the trees, the grounds and the vines, or over the water.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air.
     * @return {@code false} if there is only the sky beside it, over it and under it.
     */
    private static boolean isLow(Air air, double x, double y)
    {
        boolean sky = y + NEAREST * Scale.PIXELS_PER_METER < air.getSurface();
        for (int i = 1; i <= NEAREST; i++)
        {
            final double far = i * Scale.PIXELS_PER_METER;
            final boolean beside = AirGround.isSky(air, x - far, y) && AirGround.isSky(air, x + far, y);
            sky = sky && beside && AirGround.isSky(air, x, y - far) && AirGround.isSky(air, x, y + far);
        }
        return !sky;
    }

    /**
     * Tell if no other wisp is near a place.
     * 
     * @param x The column in the air.
     * @param y The line in the air.
     * @return {@code true} if there is none.
     */
    private boolean isAlone(double x, double y)
    {
        for (int i = 0; i < here.length; i++)
        {
            if (here[i] && Math.hypot(waysX[i].get(steps[i]) - x, waysY[i].get(steps[i]) - y) < APART)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Tell if a way is in the open air.
     * 
     * @param air The air.
     * @param index The index of the wisp.
     * @param from The first step of the way looked at.
     * @param life The last one.
     * @return {@code true} if each place of it is.
     */
    private boolean isOpen(Air air, int index, int from, int life)
    {
        for (int step = from; step < life; step += LOOK)
        {
            if (!isOpen(air, waysX[index].get(step), waysY[index].get(step)))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Tell if a place is in the open air: over the water, in no ground, in a tile without any pixel or beside one, as
     * before a trunk or a vine. Farther inside what is drawn, it is a wall.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air.
     * @return {@code true} if it is.
     */
    static boolean isOpen(Air air, double x, double y)
    {
        boolean sky = false;
        for (int i = -1; i <= 1; i++)
        {
            final double column = x + i * Scale.PIXELS_PER_METER;
            sky = sky
                  || AirGround.isSky(air, column, y)
                  || AirGround.isSky(air, column, y - Scale.PIXELS_PER_METER)
                  || AirGround.isSky(air, column, y + Scale.PIXELS_PER_METER);
        }
        return sky && y <= air.getSurface() - OVER_WATER && air.getLevelY(y) >= 0.0 && !AirGround.isGround(air, x, y);
    }

    /**
     * Get the number of wisps, living or not.
     * 
     * @return The number.
     */
    int getCount()
    {
        return here.length;
    }

    /**
     * Tell if a wisp lives.
     * 
     * @param index The index of the wisp.
     * @return {@code true} if it does.
     */
    boolean isHere(int index)
    {
        return here[index];
    }

    /**
     * Get the column of a wisp.
     * 
     * @param index The index of the wisp.
     * @param alpha The part of the step, from 0 to 1.
     * @return The column of its middle in the air.
     */
    double getColumn(int index, double alpha)
    {
        return waysX[index].get(steps[index] - 1.0 + alpha);
    }

    /**
     * Get the line of a wisp: a water that rises takes it up.
     * 
     * @param air The air.
     * @param index The index of the wisp.
     * @param alpha The part of the step, from 0 to 1.
     * @return The line of its middle in the air.
     */
    double getLine(Air air, int index, double alpha)
    {
        return Math.min(waysY[index].get(steps[index] - 1.0 + alpha), air.getSurface() - OVER_WATER);
    }

    /**
     * Get the opacity of a wisp by its age: it comes and goes out slowly.
     * 
     * @param index The index of the wisp.
     * @param alpha The part of the step, from 0 to 1.
     * @return The opacity, from 0 to 1.
     */
    double getOpacity(int index, double alpha)
    {
        final double age = steps[index] - 1.0 + alpha;
        return Easing.SMOOTHSTEP.apply(Math.clamp(age / COMING, 0.0, 1.0))
               * Easing.SMOOTHSTEP.apply(Math.clamp((lengths[index] - age) / GOING, 0.0, 1.0));
    }

    /**
     * Get the place of a wisp in its pulse.
     * 
     * @param index The index of the wisp.
     * @param alpha The part of the step, from 0 to 1.
     * @return The light of the pulse, from 0, the weakest, to 1.
     */
    double getPulse(int index, double alpha)
    {
        return (1.0 - Math.cos(TURN * (steps[index] - 1.0 + alpha) / pulses[index])) / 2.0;
    }

    /**
     * Get the tone of a wisp.
     * 
     * @param index The index of the wisp.
     * @return The tone, less than {@link WispPictures#TONES}.
     */
    int getTone(int index)
    {
        return tones[index];
    }

    /**
     * Get the size of a wisp.
     * 
     * @param index The index of the wisp.
     * @return The size, less than {@link WispPictures#SIZES}.
     */
    int getSize(int index)
    {
        return sizes[index];
    }

    /**
     * The way of a wisp on an axis: straight on, from side to side by a slow curve.
     */
    private static final class Way
    {
        /** The place at the birth. */
        private double start;
        /** The straight part of the speed, pixels by step. */
        private double speed;
        /** The width of the curve on each side, pixels. */
        private double width;
        /** The turn of the curve by step, radians. */
        private double turn;
        /** The place in the curve at the birth, radians. */
        private double phase;

        /**
         * Create a way.
         */
        Way()
        {
            super();
        }

        /**
         * Choose a way.
         * 
         * @param random The source.
         * @param from The place at the birth.
         * @param fastest The largest straight part of the speed, on both sides.
         */
        void choose(RandomSource random, double from, double fastest)
        {
            start = from;
            speed = random.nextDouble(-fastest, fastest);
            width = random.nextDouble(NARROWEST, WIDEST);
            turn = TURN / random.nextDouble(SHORTEST_TURN, LONGEST_TURN);
            phase = random.nextDouble() * TURN;
        }

        /**
         * Get a place of the way.
         * 
         * @param step The steps since the birth.
         * @return The place.
         */
        double get(double step)
        {
            return start + speed * step + width * (Math.sin(phase + turn * step) - Math.sin(phase));
        }
    }
}
