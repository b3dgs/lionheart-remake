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
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionheart.core.Scale;

/**
 * Drops of water that fall now and then from the ceilings of a level ({@link Ceilings}). A few leaks at once in the
 * view, each at a random place for one drop or for some of them: a drop swells there, falls faster and faster, and ends
 * on the first ground, slope or water under it in a splash. Then the leak rests and comes elsewhere.
 */
final class DropField
{
    /** Steps of a picture of a splash. */
    static final int SPLASH_STEPS = 2;
    /** Fewest steps in which the smallest drop swells. */
    static final int SHORTEST_SWELL = 30;
    /** Steps more by size. */
    static final int SWELL_BY_SIZE = 25;
    /** Most steps in which a drop swells, a part of the fewest. */
    static final double LONGEST_SWELL = 1.6;
    /** Fewest steps between two drops of a place. */
    static final int SHORTEST_PAUSE = 20;
    /** Most steps between two drops of a place. */
    static final int LONGEST_PAUSE = 130;
    /** Most drops of a place. */
    static final int MOST_DROPS = 9;
    /** How much a drop falls faster by step, pixels by step. */
    static final double GRAVITY = 0.09;
    /** The largest speed of the smallest drop, pixels by step. */
    static final double FASTEST = 4.5;
    /** Pixels by step more by size. */
    static final double FASTER = 0.6;
    /** Fewest drops of a place that drips again. */
    private static final int FEWEST_DROPS = 3;
    /** The part of the places that drip again. */
    private static final double AGAIN = 0.4;
    /** Fewest steps before a leak comes elsewhere. */
    private static final int SHORTEST_REST = 40;
    /** Most steps before a leak comes elsewhere. */
    private static final int LONGEST_REST = 220;
    /** Steps before a leak looks for a place again. */
    private static final int LOOK = 10;
    /** The part of the drops that are not over each size, from the smallest. */
    private static final double[] PARTS = {0.3, 0.6, 0.85};
    /** Columns out of the view where a leak may be. */
    private static final int AROUND = 24;
    /** Lines over the view where a leak may be: its drops fall through the view. */
    private static final int OVER = 72;
    /** Fewest lines from a leak to the bottom of the view and to the water. */
    private static final int LEAST_FALL = 32;
    /** Lines out of the view where a drop that falls is lost. */
    private static final int LOST = 96;
    /** Pixels in a square meter. */
    private static final double SQUARE = Scale.PIXELS_PER_METER * Scale.PIXELS_PER_METER;

    /** The leaks by square meter of the view. */
    private final double density;
    /** The source of the drops. */
    private final RandomSource random;
    /** What each leak does. */
    private final Phase[] phases;
    /** Steps since the start of the phase. */
    private final int[] steps;
    /** Steps of the rest or of the swelling. */
    private final int[] lengths;
    /** Drops left at the place. */
    private final int[] drops;
    /** The size of the drop. */
    private final int[] sizes;
    /** The column of the place in the air. */
    private final double[] columns;
    /** The line of the place in the air, the first one of a drop that hangs. */
    private final double[] places;
    /** The line of the head of the drop in the air. */
    private final double[] heads;
    /** The line of the head at the start of the step. */
    private final double[] previousHeads;
    /** The speed of the drop, pixels by step. */
    private final double[] speeds;
    /** The columns of the splashes in the air. */
    private final double[] splashColumns;
    /** The lines of the grounds of the splashes in the air, {@link Double#POSITIVE_INFINITY} on the water. */
    private final double[] splashLines;
    /** The sizes of the splashes. */
    private final int[] splashSizes;
    /** The steps since each splash. */
    private final int[] splashSteps;

    /**
     * Create the leaks, all at rest.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The leaks at once by square meter of the view.
     * @param random The source of the drops.
     */
    DropField(AmbienceSetup setup, double density, RandomSource random)
    {
        super();

        this.density = density;
        this.random = random;
        final int count = getCount(setup.width(), setup.height());
        phases = new Phase[count];
        steps = new int[count];
        lengths = new int[count];
        drops = new int[count];
        sizes = new int[count];
        columns = new double[count];
        places = new double[count];
        heads = new double[count];
        previousHeads = new double[count];
        speeds = new double[count];
        splashColumns = new double[count];
        splashLines = new double[count];
        splashSizes = new int[count];
        splashSteps = new int[count];
        Arrays.fill(phases, Phase.REST);
        Arrays.fill(splashSteps, DropPictures.SPLASHES * SPLASH_STEPS);
        for (int i = 0; i < count; i++)
        {
            lengths[i] = random.nextInt(LONGEST_REST);
        }
    }

    /**
     * Get the number of leaks of a view.
     * 
     * @param width Its width.
     * @param height Its height.
     * @return The number.
     */
    private int getCount(int width, int height)
    {
        return Math.max(1, (int) Math.round(density * width * height / SQUARE));
    }

    /**
     * Move by one step.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        final int count = getCount(air.getDrawnWidth(), air.getHeight());
        for (int i = 0; i < phases.length; i++)
        {
            splashSteps[i]++;
            steps[i]++;
            if (phases[i] == Phase.FALL)
            {
                fall(air, i);
            }
            else if (phases[i] == Phase.SWELL)
            {
                swell(air, i);
            }
            else if (steps[i] >= lengths[i] && i < count)
            {
                start(air, i);
            }
        }
    }

    /**
     * Start a drop, at the same place or elsewhere, or rest again without any place.
     * 
     * @param air The air.
     * @param index The index of the leak.
     */
    private void start(Air air, int index)
    {
        if (drops[index] > 0 && isPlace(air, index) || move(air, index))
        {
            final double draw = random.nextDouble();
            sizes[index] = 0;
            while (sizes[index] < PARTS.length && draw >= PARTS[sizes[index]])
            {
                sizes[index]++;
            }
            final int shortest = SHORTEST_SWELL + SWELL_BY_SIZE * sizes[index];
            change(index, Phase.SWELL, random.nextInt(shortest, (int) (shortest * LONGEST_SWELL)));
        }
        else
        {
            change(index, Phase.REST, LOOK);
        }
    }

    /**
     * Go to another phase.
     * 
     * @param index The index of the leak.
     * @param phase The phase.
     * @param length Its steps, 0 for a fall, that ends by itself.
     */
    private void change(int index, Phase phase, int length)
    {
        phases[index] = phase;
        steps[index] = 0;
        lengths[index] = length;
    }

    /**
     * Choose another place of the ceilings in the view or near it.
     * 
     * @param air The air.
     * @param index The index of the leak.
     * @return {@code true} if there is one.
     */
    private boolean move(Air air, int index)
    {
        final Places ceilings = air.getPlaces();
        final int left = (int) Math.floor(air.getLevelX(air.getLeft()));
        final double middle = air.getLevelY(air.getY());
        final double half = air.getHeight() / 2.0;
        final double water = air.getLevelY(air.getSurface());
        final int place = ceilings.choose(random,
                                          left - AROUND,
                                          left + air.getDrawnWidth() + AROUND,
                                          (int) Math.ceil(Math.max(middle - half, water)) + LEAST_FALL,
                                          (int) Math.floor(middle + half) + OVER);
        drops[index] = 0;
        if (place < 0)
        {
            return false;
        }
        columns[index] = ceilings.getColumn(place) - air.getLevelX(0.0);
        places[index] = air.getLevelY(0.0) - ceilings.getHeight(place);
        drops[index] = random.nextDouble() < AGAIN ? random.nextInt(FEWEST_DROPS, MOST_DROPS) : 1;
        return true;
    }

    /**
     * Tell if a drop can still hang from a leak: the level changes, the camera goes away and the water rises.
     * 
     * @param air The air.
     * @param index The index of the leak.
     * @return {@code true} if it can.
     */
    private boolean isPlace(Air air, int index)
    {
        final double column = columns[index] - air.getLeft();
        final boolean near = column >= -AROUND && column <= air.getDrawnWidth() + (double) AROUND;
        return near
               && Math.abs(places[index] - air.getY()) <= air.getHeight() / 2.0 + OVER
               && places[index] + DropPictures.HEIGHT < air.getSurface()
               && air.getPlaces()
                     .isPlace((int) Math.round(air.getLevelX(columns[index])),
                              (int) Math.round(air.getLevelY(places[index])));
    }

    /**
     * Swell, then fall.
     * 
     * @param air The air.
     * @param index The index of the leak.
     */
    private void swell(Air air, int index)
    {
        if (!isPlace(air, index))
        {
            leave(index);
        }
        else if (steps[index] >= lengths[index])
        {
            change(index, Phase.FALL, 0);
            heads[index] = places[index] + DropPictures.getLength(sizes[index]);
            previousHeads[index] = heads[index];
            speeds[index] = 0.0;
        }
    }

    /**
     * Leave the place of a leak.
     * 
     * @param index The index of the leak.
     */
    private void leave(int index)
    {
        drops[index] = 0;
        change(index, Phase.REST, random.nextInt(LOOK, SHORTEST_REST));
    }

    /**
     * Fall until a ground or the water.
     * 
     * @param air The air.
     * @param index The index of the leak.
     */
    private void fall(Air air, int index)
    {
        final double from = heads[index];
        previousHeads[index] = from;
        speeds[index] = Math.min(FASTEST + FASTER * sizes[index], speeds[index] + GRAVITY);
        heads[index] += speeds[index];
        final double ground = AirGround.getCrossed(air, columns[index], from, heads[index]);
        if (Math.min(ground, air.getSurface()) <= heads[index])
        {
            splashColumns[index] = columns[index];
            splashLines[index] = ground;
            splashSizes[index] = sizes[index];
            splashSteps[index] = 0;
            drops[index]--;
            change(index,
                   Phase.REST,
                   drops[index] > 0 ? random.nextInt(SHORTEST_PAUSE, LONGEST_PAUSE)
                                    : random.nextInt(SHORTEST_REST, LONGEST_REST));
        }
        else if (Math.abs(heads[index] - air.getY()) > air.getHeight() / 2.0 + LOST
                 || air.getLevelY(heads[index]) < 0.0)
        {
            leave(index);
        }
    }

    /**
     * Get the number of leaks.
     * 
     * @return The number, those of the largest view.
     */
    int getCount()
    {
        return phases.length;
    }

    /**
     * Tell if a leak has a drop.
     * 
     * @param index The index of the leak.
     * @return {@code true} if a drop hangs or falls.
     */
    boolean isShown(int index)
    {
        return phases[index] != Phase.REST;
    }

    /**
     * Tell if the drop of a leak falls.
     * 
     * @param index The index of the leak.
     * @return {@code true} if it falls, {@code false} if it hangs or if there is none.
     */
    boolean isFalling(int index)
    {
        return phases[index] == Phase.FALL;
    }

    /**
     * Get the size of the drop of a leak.
     * 
     * @param index The index of the leak.
     * @return The size, less than {@link DropPictures#SIZES}.
     */
    int getSize(int index)
    {
        return sizes[index];
    }

    /**
     * Get the picture of the drop of a leak.
     * 
     * @param index The index of the leak.
     * @return The index of its cell.
     */
    int getPicture(int index)
    {
        return isFalling(index) ? DropPictures.getFalling(sizes[index], speeds[index] > FASTEST / 2.0)
                                : DropPictures.getSwelling(sizes[index], (double) steps[index] / lengths[index]);
    }

    /**
     * Get the column of a leak.
     * 
     * @param index The index of the leak.
     * @return The column in the air.
     */
    double getColumn(int index)
    {
        return columns[index];
    }

    /**
     * Get the line of the picture of the drop of a leak: its first line if it hangs, the one under its head if it
     * falls.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the leak.
     * @return The line in the air.
     */
    double getLine(Air air, int index)
    {
        return isFalling(index) ? Values.lerp(previousHeads[index], heads[index], air.getAlpha()) : places[index];
    }

    /**
     * Tell if a drop of a leak ended in the last step, in a splash.
     * 
     * @param index The index of the leak.
     * @return {@code true} if its splash starts.
     */
    boolean isSplashed(int index)
    {
        return splashSteps[index] == 0;
    }

    /**
     * Get the picture of the splash of a leak.
     * 
     * @param index The index of the leak.
     * @return The index of the picture, {@link DropPictures#SPLASHES} or more for one that ended.
     */
    int getSplash(int index)
    {
        return splashSteps[index] / SPLASH_STEPS;
    }

    /**
     * Get the size of the splash of a leak.
     * 
     * @param index The index of the leak.
     * @return The size of its drop.
     */
    int getSplashSize(int index)
    {
        return splashSizes[index];
    }

    /**
     * Get the column of the splash of a leak.
     * 
     * @param index The index of the leak.
     * @return The column in the air.
     */
    double getSplashColumn(int index)
    {
        return splashColumns[index];
    }

    /**
     * Get the line of the splash of a leak, on the water that goes up and down if it is there.
     * 
     * @param air The air.
     * @param index The index of the leak.
     * @return The line of the ground or of the water in the air.
     */
    double getSplashLine(Air air, int index)
    {
        return Math.min(splashLines[index], air.getSurface());
    }

    /**
     * What a leak does.
     */
    private enum Phase
    {
        /** No drop. */
        REST,
        /** A drop hangs and swells. */
        SWELL,
        /** A drop falls. */
        FALL
    }
}
