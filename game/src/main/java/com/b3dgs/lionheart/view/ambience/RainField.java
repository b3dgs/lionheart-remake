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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * The drops of a rain, all of them before the tiles, wherever the view is in the level. A drop falls to the first
 * ground, slope or water under it and ends there in a splash. Another one starts a little under that ground, before the
 * stones, so it rains as much under a bridge or a floating rock as over it; none falls in the water.
 */
final class RainField extends DriftField
{
    /** Number of pictures of a splash. */
    static final int SPLASHES = 4;
    /** Steps of a picture of a splash. */
    static final int SPLASH_STEPS = 3;
    /** Splashes held at once: more than those of the strongest rain in the largest view. */
    static final int SPLASH_COUNT = 384;
    /** The speed of a drop of a drizzle, pixels by step. */
    private static final double SLOW = 5.0;
    /** The speed of a drop of a downpour, pixels by step. */
    private static final double FAST = 9.0;
    /** The part of the speed that a drop may have more or less than the others. */
    private static final double SPREAD = 0.2;
    /** Fewest lines from a ground to the start of the next drop under it: more than a step of a drop. */
    private static final double NEAREST = 12.0;
    /** Most lines from a ground to the start of the next drop under it. */
    private static final double FARTHEST = 72.0;
    /** Lines in which a drop that starts under a ground comes. */
    private static final double FADE = 24.0;
    /** Pixels around the view where a splash is not lost. */
    private static final double AROUND = 16.0;

    /** The most splashes heard in a second as the rain comes: 2 in a drizzle of {@link Showers#DRIZZLE}. */
    private static final double FEWEST = 1.3;
    /** The most splashes heard in a second of the strongest rain. */
    private static final double MOST = 7.0;
    /** The part of a rest by which it may be longer, so that the splashes are never a beat. */
    private static final double LONGER = 0.5;

    /** The source of the drops. */
    private final RandomSource random;
    /** The speed and the size of each drop, a part of those of the others. */
    private final double[] vigour;
    /** {@code true} for a drop of the rain, {@code false} for one that waits for a stronger one. */
    private final boolean[] here;
    /** The line of the air from which each drop is seen. */
    private final double[] from;
    /** The columns of the splashes in the air. */
    private final double[] splashX = new double[SPLASH_COUNT];
    /** The lines of the splashes in the air. */
    private final double[] splashY = new double[SPLASH_COUNT];
    /** The steps since each splash. */
    private final int[] splashSteps = new int[SPLASH_COUNT];
    /** {@code true} for the splash of a large drop. */
    private final boolean[] splashLarge = new boolean[SPLASH_COUNT];
    /** The size of the drop of each splash, from 0 to 1, beside the others of its rain. */
    private final double[] splashSize = new double[SPLASH_COUNT];
    /** The next splash. */
    private int splash;
    /** The splashes that started in the last step. */
    private int fresh;
    /** The strength of the rain, from 0 to 1. */
    private double strength;

    /**
     * Create the drops.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The drops by square meter in the strongest rain.
     * @param random The source of the drops.
     */
    RainField(AmbienceSetup setup, double density, RandomSource random)
    {
        super(setup, density, 1.0, random);

        this.random = random;
        vigour = new double[getCount()];
        here = new boolean[getCount()];
        from = new double[getCount()];
        Arrays.fill(splashSteps, SPLASHES * SPLASH_STEPS);
    }

    /**
     * Move the drops and the splashes by one step.
     * 
     * @param air The air.
     * @param now The strength of the rain, from 0, no new drop, to 1, all of them.
     */
    void step(Air air, double now)
    {
        strength = now;
        fresh = 0;
        for (int i = 0; i < SPLASH_COUNT; i++)
        {
            splashSteps[i]++;
        }
        step(air);
    }

    @Override
    protected void enter(Air air, int index)
    {
        vigour[index] = random.nextDouble(1.0 - SPREAD, 1.0 + SPREAD);
        here[index] = random.nextDouble() < strength;
        from[index] = getY(index) < air.getSurface() ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
    }

    @Override
    protected void move(Air air, int index)
    {
        final double line = getY(index);
        move(index, air.getWind() * vigour[index], getFall() * vigour[index]);
        final double x = getX(index);
        final double y = getY(index);
        final double surface = air.getSurface();
        final double ground = Math.min(line < surface && surface <= y ? surface : Double.POSITIVE_INFINITY,
                                       AirGround.getCrossed(air, x, line, y));
        if (ground < Double.POSITIVE_INFINITY)
        {
            if (isShown(index))
            {
                addSplash(air, x, ground, vigour[index] * strength > random.nextDouble(), getVigour(index));
            }
            here[index] = random.nextDouble() < strength;
            from[index] = Math.max(from[index], ground + random.nextDouble(NEAREST, FARTHEST));
        }
        if (y >= surface)
        {
            from[index] = Double.POSITIVE_INFINITY;
        }
    }

    /**
     * Get the speed of a drop.
     * 
     * @return The speed, pixels by step, the higher the stronger the rain is.
     */
    private double getFall()
    {
        return Scale.interpolate(SLOW, FAST, strength);
    }

    /**
     * Add a splash, if it is in the view or beside it.
     * 
     * @param air The air.
     * @param x Its column in the air.
     * @param y Its line in the air.
     * @param large {@code true} for the one of a large drop.
     * @param size The size of the drop, from 0 to 1, beside the others of its rain.
     */
    void addSplash(Air air, double x, double y, boolean large, double size)
    {
        final double column = x - air.getLeft();
        if (column >= -AROUND
            && column <= air.getDrawnWidth() + AROUND
            && Math.abs(y - air.getY()) <= air.getHeight() / 2.0 + AROUND)
        {
            splashX[splash] = x;
            splashY[splash] = y;
            splashSteps[splash] = 0;
            splashLarge[splash] = large;
            splashSize[splash] = size;
            fresh = Math.min(fresh + 1, SPLASH_COUNT);
            splash = (splash + 1) % SPLASH_COUNT;
        }
    }

    /**
     * Get the size of a drop beside the others of its rain.
     * 
     * @param index The index of the drop.
     * @return The size, from 0, the smallest and slowest ones, to 1.
     */
    private double getVigour(int index)
    {
        return (vigour[index] - 1.0 + SPREAD) / (2.0 * SPREAD);
    }

    /**
     * Tell the splash heard of those that started in the last step: the last one in the view. Which one it is, its size
     * and the rest after it are chosen by its drop, so that no random number is drawn for the sound.
     * 
     * @param air The air.
     * @param ear The listener.
     */
    void tell(Air air, AmbienceEar ear)
    {
        for (int i = 1; i <= fresh; i++)
        {
            final int index = Math.floorMod(splash - i, SPLASH_COUNT);
            final double x = air.getSideX(splashX[index]);
            final double y = air.getSideY(splashY[index]);
            if (Math.abs(x) <= 1.0 && Math.abs(y) <= 1.0)
            {
                final int size = (int) Math.min(AmbienceEar.SPLASHES - 1.0, splashSize[index] * AmbienceEar.SPLASHES);
                ear.hearSplash(size, getRest(splashX[index] - Math.floor(splashX[index])), x, y);
                return;
            }
        }
    }

    /**
     * Get the rest after a splash heard: about two are heard in a second of a drizzle, up to seven in the strongest
     * downpour.
     * 
     * @param part The part of the longer rest that is taken, from 0 to 1.
     * @return The rest, steps, never shorter than the one of the strength of the rain.
     */
    private int getRest(double part)
    {
        final double shortest = Scale.RATE / Scale.interpolate(FEWEST, MOST, strength);
        return (int) Math.ceil(shortest * (1.0 + LONGER * part));
    }

    /**
     * Get the picture of a splash.
     * 
     * @param index The index of the splash.
     * @return The index of the picture, {@value #SPLASHES} or more for one that ended.
     */
    int getSplashPicture(int index)
    {
        return splashSteps[index] / SPLASH_STEPS;
    }

    /**
     * Tell if a splash is the one of a large drop.
     * 
     * @param index The index of the splash.
     * @return {@code true} if it is.
     */
    boolean isSplashLarge(int index)
    {
        return splashLarge[index];
    }

    /**
     * Get the column where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The column, pixels from the left of the drawing.
     */
    double getSplashX(Air air, int index)
    {
        return air.getDrawnX(splashX[index], 1.0);
    }

    /**
     * Get the line where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The line of the ground, pixels from the top of the view.
     */
    double getSplashY(Air air, int index)
    {
        return air.getDrawnY(splashY[index], 1.0);
    }

    /**
     * Get the lean of the drops with the wind.
     * 
     * @param air The air.
     * @return The columns to the right for a line downwards.
     */
    double getLean(Air air)
    {
        return air.getWind() / getFall();
    }

    /**
     * Get the size of a drop.
     * 
     * @param index The index of the drop.
     * @return The size, from 0, the smallest drop of a drizzle, to 1, the largest one of a downpour.
     */
    double getSize(int index)
    {
        return Math.clamp(strength + vigour[index] - 1.0, 0.0, 1.0);
    }

    /**
     * Tell if a drop is seen.
     * 
     * @param index The index of the drop.
     * @return {@code true} if it falls.
     */
    boolean isShown(int index)
    {
        return here[index] && getY(index) > from[index];
    }

    /**
     * Get how much a drop is there: more and more once it started under a ground.
     * 
     * @param index The index of the drop.
     * @return The part of its opacity, from 0 to 1.
     */
    double getOpacity(int index)
    {
        return isShown(index) ? Math.min(1.0, (getY(index) - from[index]) / FADE) : 0.0;
    }
}
