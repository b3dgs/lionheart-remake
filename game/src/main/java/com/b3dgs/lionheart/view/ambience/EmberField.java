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

import com.b3dgs.lionengine.Easing;
import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionheart.core.Scale;

/**
 * Embers that a lava throws, the water of the stage; without water, the grounds of the level: at random times one of
 * them or a burst leaves a place of its surface, rises, sways and cools: its glow goes out first, then its tail, then
 * its heart, a dark point at the end. They stay in the
 * {@link Air} where they are while the surface goes up and down, none is ever under it.
 */
final class EmberField
{
    /** Fewest steps of a life. */
    static final int SHORTEST_LIFE = 2 * Scale.RATE;
    /** Most steps of a life. */
    static final int LONGEST_LIFE = 5 * Scale.RATE;
    /** Smallest speed upwards, pixels by step. */
    static final double SLOWEST = 22.0 * Scale.STEP_SECONDS;
    /** Largest speed upwards. */
    static final double FASTEST = 66.0 * Scale.STEP_SECONDS;
    /** Most pixels of the sway on each side. */
    static final double SWAY = 5.0;
    /** Fewest embers of a burst. */
    static final int SMALLEST_BURST = 3;
    /** Most embers of a burst. */
    static final int LARGEST_BURST = 8;
    /** Pixels of a tail. */
    static final int TAIL = 3;
    /** Number of tones, from the light one of the birth to the dark one. */
    static final int TONES = 3;
    /** Meters over the surface in which the density counts all the embers, those that go higher too. */
    private static final double RANGE = 10.0;
    /** The part of the bursts, the others being embers alone. */
    private static final double BURSTS = 0.4;
    /** Embers of a burst or of one alone, on average. */
    private static final double MEAN = 1.0 - BURSTS + BURSTS * (SMALLEST_BURST + LARGEST_BURST) / 2.0;
    /** Longest wait, times the mean one. */
    private static final double LONGEST_WAIT = 4.0;
    /** Most steps from the first ember of a burst to the last one. */
    private static final int BURST_STEPS = 24;
    /** Most pixels from the middle of a burst to its embers. */
    private static final double BURST_WIDTH = 5.0;
    /** Pixels of the side of a large ember. */
    private static final int LARGEST = 2;
    /** Most pixels aside from the middle of a burst to an ember, without wind. */
    private static final double ASIDE = BURST_WIDTH + SWAY + LARGEST;
    /** Columns out of the view where an ember may leave the surface. */
    private static final int BESIDE = 32;
    /** Room for more embers than on average. */
    private static final double ROOM = 1.8;
    /** Smallest sway, a part of the largest. */
    private static final double LEAST_SWAY = 0.4;
    /** Shortest turn of a sway, steps. */
    private static final double SHORTEST_TURN = 1.2 * Scale.RATE;
    /** Longest turn of a sway, steps. */
    private static final double LONGEST_TURN = 2.6 * Scale.RATE;
    /** Shortest turn of a flicker, steps. */
    private static final double SHORTEST_FLICKER = 9.0;
    /** Longest turn of a flicker, steps. */
    private static final double LONGEST_FLICKER = 24.0;
    /** The part of the glow and of the tail that a flicker takes. */
    private static final double FLICKER = 0.35;
    /** Steps in which an ember comes. */
    private static final int COMING = 4;
    /** The part of its life in which its glow goes out: the start, then the end. */
    private static final double[] GLOW = {0.45, 0.6};
    /** The part of its life in which its tail goes out. */
    private static final double[] TAILS = {0.6, 0.75};
    /** The part of its life in which its heart goes out. */
    private static final double[] HEART = {0.8, 1.0};
    /** The part of its life after which it is a point. */
    private static final double SMALLER = 0.88;
    /** The opacity of the pixels of a tail, from the one next to the heart. */
    private static final double[] BEHIND = {0.6, 0.4, 0.2};
    /** Pixels over the surface in which a glow comes, over the ones that it has under its heart. */
    static final double RISING = 6.0;
    /** The part of its life after which it is cooler, on average. */
    private static final double COOLER = 0.18;
    /** The part of its life after which it is dark, on average. */
    private static final double DARK = 0.75;
    /** How much sooner or later it cools. */
    private static final double COOLING = 0.08;
    /** The part of the wind that carries an ember. */
    private static final double WIND = 0.6;
    /** The part of the large embers. */
    private static final double LARGE = 0.8;
    /** A whole turn, radians. */
    private static final double TURN = 2.0 * Math.PI;

    /** The embers in the air by square meter, as if all were in the {@value #RANGE} meters over the surface. */
    private final double density;
    /** The source of the embers. */
    private final RandomSource random;
    /** The steps since the birth, before 1 for one of a burst that did not leave the surface yet. */
    private final int[] ages;
    /** The steps of the life, 0 for none. */
    private final int[] lives;
    /** The columns in the air, without the sway. */
    private final double[] x;
    /** The columns in the air at the start of the step. */
    private final double[] previousX;
    /** The lines of the bottoms in the air. */
    private final double[] y;
    /** The lines in the air at the start of the step. */
    private final double[] previousY;
    /** The speeds upwards, pixels by step. */
    private final double[] speeds;
    /** The sways on each side, pixels. */
    private final double[] sways;
    /** The turns of the sways by step, radians. */
    private final double[] turns;
    /** The places in the sways and in the flickers at the birth, radians. */
    private final double[] phases;
    /** The turns of the flickers by step, radians. */
    private final double[] flickers;
    /** How much sooner or later they cool, a part of the life. */
    private final double[] warmths;
    /** The sides, pixels. */
    private final int[] sizes;
    /** The steps to the next ember or to the next burst. */
    private double wait;
    /** The cuts of the air at the last step. */
    private int cuts;

    /**
     * Create the embers, none in the air.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The embers by square meter, as if all were in the {@value #RANGE} meters over the surface.
     * @param random The source of the embers.
     */
    EmberField(AmbienceSetup setup, double density, RandomSource random)
    {
        super();

        this.density = density;
        this.random = random;
        final int count = LARGEST_BURST + (int) Math.ceil(ROOM * getMean(setup.width()));
        ages = new int[count];
        lives = new int[count];
        x = new double[count];
        previousX = new double[count];
        y = new double[count];
        previousY = new double[count];
        speeds = new double[count];
        sways = new double[count];
        turns = new double[count];
        phases = new double[count];
        flickers = new double[count];
        warmths = new double[count];
        sizes = new int[count];
    }

    /**
     * Get the number of embers at once, on average, of a view and beside it.
     * 
     * @param width The width of the view.
     * @return The number.
     */
    private double getMean(int width)
    {
        return density * RANGE * Scale.toMeters(width + 2.0 * BESIDE);
    }

    /**
     * Move by one step.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        final boolean cut = cuts != air.getCuts();
        cuts = air.getCuts();
        for (int i = 0; i < lives.length; i++)
        {
            if (lives[i] > 0)
            {
                move(air, i, cut);
            }
        }
        wait -= air.getStrength() * getMean(air.getDrawnWidth()) / MEAN * 2.0 / (SHORTEST_LIFE + LONGEST_LIFE);
        if (wait <= 0.0)
        {
            wait += Math.min(LONGEST_WAIT, -Math.log(1.0 - random.nextDouble()));
            start(air);
        }
    }

    /**
     * Move an ember by one step, over the surface. One whose place is inside a ground when it leaves is lost.
     * 
     * @param air The air.
     * @param index The index of the ember.
     * @param cut {@code true} if the level changed under the air: an ember under the surface there is lost.
     */
    private void move(Air air, int index, boolean cut)
    {
        ages[index]++;
        if (ages[index] <= 1)
        {
            // It leaves the lava where it is now, or its ground
            y[index] = air.getSurface() < Double.POSITIVE_INFINITY ? air.getSurface() : y[index];
            previousY[index] = y[index];
        }
        else
        {
            previousX[index] = x[index];
            previousY[index] = y[index];
            x[index] += air.getWind() * WIND;
            y[index] = Math.min(y[index] - speeds[index], air.getSurface());
        }
        final boolean lost = cut && previousY[index] > air.getSurface()
                             || ages[index] == 1 && AirGround.isGround(air, x[index], y[index] - 1.0);
        if (ages[index] >= lives[index] || lost)
        {
            lives[index] = 0;
        }
    }

    /**
     * Throw an ember or a burst from a place of the surface, none from one that is far from the view.
     * 
     * @param air The air.
     */
    private void start(Air air)
    {
        final double left = air.getLeft();
        final double column = random.nextDouble(left - BESIDE, left + air.getDrawnWidth() + BESIDE);
        final int count = random.nextDouble() < BURSTS ? random.nextInt(SMALLEST_BURST, LARGEST_BURST) : 1;
        final double line = getPlace(air, column);
        if (line < Double.POSITIVE_INFINITY)
        {
            int index = 0;
            for (int i = 0; i < count; i++)
            {
                while (index < lives.length && lives[index] > 0)
                {
                    index++;
                }
                if (index < lives.length)
                {
                    start(index, column, line, i);
                }
            }
        }
    }

    /**
     * Get the line of the surface at a column.
     * 
     * @param air The air.
     * @param column The column in the air.
     * @return The line of the lava, or of a ground without lava, {@link Double#POSITIVE_INFINITY} for none, for one
     *         that is inside a ground, for one beside the picture of the level and for one from which no ember would
     *         be seen.
     */
    private double getPlace(Air air, double column)
    {
        final double half = air.getHeight() / 2.0;
        final double farthest = air.getY() + half + FASTEST * LONGEST_LIFE;
        double line = air.getSurface();
        if (Double.compare(line, Double.POSITIVE_INFINITY) == 0)
        {
            line = AirGround.choose(air, random, column, air.getY() - half, farthest);
        }
        else if (line < air.getY() - half || line > farthest || !isOpen(air, column, line))
        {
            line = Double.POSITIVE_INFINITY;
        }
        return line;
    }

    /**
     * Tell if an ember may leave the lava at a column.
     * 
     * @param air The air.
     * @param column The column in the air.
     * @param line The line of the lava.
     * @return {@code false} in a ground and beside the picture of the level.
     */
    private static boolean isOpen(Air air, double column, double line)
    {
        return !AirGround.isGround(air, column, line - 1.0)
               && !AirGround.isBlank(air, column - ASIDE)
               && !AirGround.isBlank(air, column + ASIDE);
    }

    /**
     * Start an ember.
     * 
     * @param index Its index.
     * @param column The column of its burst in the air.
     * @param line The line of the surface in the air.
     * @param rank Its rank in its burst, the first one leaving at once.
     */
    private void start(int index, double column, double line, int rank)
    {
        ages[index] = rank == 0 ? 0 : -random.nextInt(BURST_STEPS);
        lives[index] = random.nextInt(SHORTEST_LIFE, LONGEST_LIFE);
        x[index] = column + random.nextDouble(-BURST_WIDTH, BURST_WIDTH);
        previousX[index] = x[index];
        y[index] = line;
        previousY[index] = line;
        speeds[index] = random.nextDouble(SLOWEST, FASTEST);
        sways[index] = SWAY * random.nextDouble(LEAST_SWAY, 1.0);
        turns[index] = TURN / random.nextDouble(SHORTEST_TURN, LONGEST_TURN);
        phases[index] = random.nextDouble(0.0, TURN);
        flickers[index] = TURN / random.nextDouble(SHORTEST_FLICKER, LONGEST_FLICKER);
        warmths[index] = random.nextDouble(-COOLING, COOLING);
        sizes[index] = random.nextDouble() < LARGE ? LARGEST : 1;
    }

    /**
     * Get the number of embers.
     * 
     * @return The number, in the air or not.
     */
    int getCount()
    {
        return lives.length;
    }

    /**
     * Tell if an ember is in the air.
     * 
     * @param index The index of the ember.
     * @return {@code true} if it is.
     */
    boolean isHere(int index)
    {
        return lives[index] > 0 && ages[index] > 0;
    }

    /**
     * Get the column of an ember.
     * 
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @return The column in the air.
     */
    double getColumn(int index, double alpha)
    {
        return Values.lerp(previousX[index], x[index], alpha)
               + sways[index] * Math.sin(phases[index] + turns[index] * (ages[index] - 1.0 + alpha));
    }

    /**
     * Get the line of the bottom of an ember.
     * 
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @return The line in the air, over the surface.
     */
    double getLine(int index, double alpha)
    {
        return Values.lerp(previousY[index], y[index], alpha);
    }

    /**
     * Get the opacity of the heart of an ember.
     * 
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @return The opacity, from 0 to 1.
     */
    double getOpacity(int index, double alpha)
    {
        return Math.clamp((ages[index] - 1.0 + alpha) / COMING, 0.0, 1.0) * getLeft(index, alpha, HEART);
    }

    /**
     * Get the strength of the glow of an ember, none around a small one nor under the surface.
     * 
     * @param air The air.
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @return The strength, from 0 to 1.
     */
    double getGlow(Air air, int index, double alpha)
    {
        final double over = air.getSurface() - getLine(index, alpha) - EmberPictures.AROUND;
        final double glow = Math.clamp(over / RISING, 0.0, 1.0) * getLeft(index, alpha, GLOW);
        return sizes[index] < LARGEST ? 0.0 : glow * getFlicker(index, alpha);
    }

    /**
     * Get the opacity of a pixel of the tail of an ember, none under the surface.
     * 
     * @param air The air.
     * @param index The index of the ember.
     * @param rank The pixels under the heart, from 1 to {@value #TAIL}.
     * @param alpha The part of the step, from 0 to 1.
     * @return The opacity, from 0 to 1.
     */
    double getTail(Air air, int index, int rank, double alpha)
    {
        final boolean over = getLine(index, alpha) + rank <= air.getSurface();
        return over ? BEHIND[rank - 1] * getLeft(index, alpha, TAILS) * getFlicker(index, alpha) : 0.0;
    }

    /**
     * Get the column where an ember was when it was at a pixel of its tail.
     * 
     * @param index The index of the ember.
     * @param rank The pixels under the heart.
     * @param alpha The part of the step, from 0 to 1.
     * @return The column in the air.
     */
    double getTailColumn(int index, int rank, double alpha)
    {
        return getColumn(index, alpha - rank / speeds[index]);
    }

    /**
     * Get what a flicker leaves.
     * 
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @return The part, up to 1.
     */
    private double getFlicker(int index, double alpha)
    {
        final double age = ages[index] - 1.0 + alpha;
        return 1.0 - FLICKER * (1.0 + Math.sin(phases[index] + flickers[index] * age)) / 2.0;
    }

    /**
     * Get what is left of a part of an ember that goes out.
     * 
     * @param index The index of the ember.
     * @param alpha The part of the step, from 0 to 1.
     * @param times The parts of the life in which it goes out: the start, then the end.
     * @return 1 before, 0 after.
     */
    private double getLeft(int index, double alpha, double[] times)
    {
        final double age = (ages[index] - 1.0 + alpha) / lives[index];
        return Easing.SMOOTHSTEP.apply(Math.clamp((times[1] - age) / (times[1] - times[0]), 0.0, 1.0));
    }

    /**
     * Get the tone of an ember, cooler and cooler.
     * 
     * @param index The index of the ember.
     * @return The tone, 0 for the dark one, {@value #TONES} - 1 for the light one of its birth.
     */
    int getTone(int index)
    {
        final double age = (double) ages[index] / lives[index] + warmths[index];
        final int cooler = age > COOLER ? 1 : 0;
        return TONES - 1 - (age > DARK ? 2 : cooler);
    }

    /**
     * Get the side of the heart of an ember, a point at its end.
     * 
     * @param index The index of the ember.
     * @return The pixels, 1 or 2.
     */
    int getSize(int index)
    {
        return ages[index] > SMALLER * lives[index] ? 1 : sizes[index];
    }
}
