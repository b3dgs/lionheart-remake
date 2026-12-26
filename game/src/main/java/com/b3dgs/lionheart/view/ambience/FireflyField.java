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
 * Fireflies over the grounds of a level ({@link Floors}): each one wanders around a place of the level on a slow curve
 * and shines now and then, dark most of the time. Its life starts and ends in the dark. One that the camera leaves
 * behind comes ahead of it, out of the view, at any time of its life there: a fast ride meets as many as a camera that
 * does not move, and none starts to shine at an edge.
 */
final class FireflyField
{
    /** Fewest steps of a life. */
    static final int SHORTEST_LIFE = 6 * Scale.RATE;
    /** Most steps of a life. */
    static final int LONGEST_LIFE = 20 * Scale.RATE;
    /** Fewest steps of a light. */
    static final int SHORTEST_LIGHT = 2 * Scale.RATE / 5;
    /** Most steps of a light. */
    static final int LONGEST_LIGHT = 6 * Scale.RATE / 5;
    /** Fewest steps between two lights. */
    static final int SHORTEST_DARK = Scale.RATE;
    /** Most steps between two lights, but for one that waits until another one near it is dark. */
    static final int LONGEST_DARK = 4 * Scale.RATE;
    /** Steps in which a light comes. */
    static final int COMING = 8;
    /** Steps in which it goes. */
    static final int GOING = 12;
    /** Most pixels from a firefly to the middle of its curve, on each axis. */
    static final int WANDER = 12;
    /** Fewest lines from a firefly to the ground under it. */
    static final int OVER_GROUND = 16;
    /** Fewest lines from a firefly to the surface of the water. */
    static final int OVER_WATER = 14;
    /** Fewest pixels between two fireflies when one starts to shine. */
    static final double APART = 48.0;
    /** The part of the time that a firefly shines, the half of a light that comes or goes not counted. */
    private static final double SHINING =
                                        (double) (SHORTEST_LIGHT + LONGEST_LIGHT - COMING - GOING)
                                          / (SHORTEST_LIGHT + LONGEST_LIGHT + SHORTEST_DARK + LONGEST_DARK);
    /** Lines over the lowest place over a ground where a firefly may be, fewer and fewer upwards. */
    private static final int RANGE = 144;
    /** Pixels out of the view on each side where a firefly may be. */
    private static final int BESIDE = 80;
    /** Pixels out of the view from which one may shine when it comes: more than a camera goes in a step. */
    private static final int HIDDEN = 50;
    /** Places tried in a step. */
    private static final int TRIES = 8;
    /** Fewest steps before other places are tried. */
    private static final int SHORTEST_WAIT = 5;
    /** Most steps before other places are tried. */
    private static final int LONGEST_WAIT = 25;
    /** Steps after which a light is tried again when another one shines near it. */
    private static final int LATER = 15;
    /** Pixels between two places of the ground looked at. */
    private static final int LOOK = 8;
    /** The width of the first turn of a curve, a part of {@value #WANDER}, the other turn having the rest. */
    private static final double FIRST = 0.65;
    /** Shortest turn of a curve, steps. */
    private static final double SHORTEST_TURN = 14.0 * Scale.RATE;
    /** Longest turn of a curve, steps. */
    private static final double LONGEST_TURN = 26.0 * Scale.RATE;
    /** How much faster the second turn is. */
    private static final double FASTER = 2.3;
    /** A whole turn, radians. */
    private static final double TURN = 2.0 * Math.PI;
    /** The part of the fireflies behind the tiles. */
    private static final double BEHIND = 0.4;
    /** Pixels in a square meter. */
    private static final double SQUARE = Scale.PIXELS_PER_METER * Scale.PIXELS_PER_METER;

    /** The fireflies that shine at once, by square meter of the view. */
    private final double density;
    /** The source of the fireflies. */
    private final RandomSource random;
    /** What lives. */
    private final boolean[] here;
    /** The steps since the birth, or since the start of the wait for a place. */
    private final int[] steps;
    /** The steps of the life or of the wait. */
    private final int[] lengths;
    /** The steps since the end of the last light. */
    private final int[] times;
    /** The steps from there to the next light. */
    private final int[] darks;
    /** The steps of this light. */
    private final int[] lights;
    /** The middles of the curves in the air, on x. */
    private final double[] columns;
    /** The middles of the curves in the air, on y. */
    private final double[] lines;
    /** The turns of the curves by step on x, radians. */
    private final double[] turnsX;
    /** The turns of the curves by step on y, radians. */
    private final double[] turnsY;
    /** The places in the curves at the birth, radians. */
    private final double[] phases;
    /** What is behind the tiles. */
    private final boolean[] behindTiles;
    /** The sizes. */
    private final int[] sizes;
    /** The number of those that are needed for the view of now, the first ones. */
    private int limit;
    /** The cuts of the air at the last step. */
    private int cuts;

    /**
     * Create the fireflies, none living.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The fireflies that shine at once, by square meter of the view.
     * @param random The source of the fireflies.
     */
    FireflyField(AmbienceSetup setup, double density, RandomSource random)
    {
        super();

        this.density = density;
        this.random = random;
        limit = getCount(setup.width(), setup.height());
        here = new boolean[limit];
        steps = new int[limit];
        lengths = new int[limit];
        times = new int[limit];
        darks = new int[limit];
        lights = new int[limit];
        columns = new double[limit];
        lines = new double[limit];
        turnsX = new double[limit];
        turnsY = new double[limit];
        phases = new double[limit];
        behindTiles = new boolean[limit];
        sizes = new int[limit];
        Arrays.fill(lengths, 1);
    }

    /**
     * Get the number of fireflies, shining or not, in a view and beside it.
     * 
     * @param width The width of the view.
     * @param height The height of the view.
     * @return The number.
     */
    private int getCount(int width, int height)
    {
        return Math.max(1, (int) Math.round(density * (width + 2.0 * BESIDE) * height / SQUARE / SHINING));
    }

    /**
     * Move by one step.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        limit = getCount(air.getDrawnWidth(), air.getHeight());
        final boolean cut = cuts != air.getCuts();
        cuts = air.getCuts();
        for (int i = 0; i < here.length; i++)
        {
            steps[i]++;
            if (here[i])
            {
                live(air, i, cut);
            }
            if (!here[i] && steps[i] >= lengths[i] && i < limit)
            {
                final double left = air.getLeft();
                start(air, i, left - BESIDE, left + air.getDrawnWidth() + BESIDE);
            }
        }
    }

    /**
     * Go on living.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @param cut {@code true} if the level changed under the air.
     */
    private void live(Air air, int index, boolean cut)
    {
        times[index]++;
        if (cut && !isClear(air, columns[index], lines[index]))
        {
            // It goes out, then comes elsewhere
            lengths[index] = steps[index];
            lights[index] = Math.min(lights[index], Math.max(0, times[index] - darks[index]) + GOING);
        }
        final int side = getSide(air, index);
        if (side != 0)
        {
            leave(air, index, side);
        }
        else if (times[index] <= darks[index])
        {
            if (steps[index] >= lengths[index])
            {
                rest(index, 1);
            }
            else if (times[index] == darks[index])
            {
                shine(air, index);
            }
        }
        else if (times[index] >= darks[index] + lights[index])
        {
            wait(index, 0);
        }
    }

    /**
     * Start to shine, or wait if another one shines near it, or stay dark if the life is too short for it.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     */
    private void shine(Air air, int index)
    {
        if (steps[index] + lights[index] > lengths[index])
        {
            // The clock of the lights is ahead of the life for one that came out of the view
            darks[index] = times[index] + lengths[index] - steps[index];
        }
        else if (!isAlone(air, index))
        {
            darks[index] += LATER;
        }
    }

    /**
     * Wait in the dark for the next light.
     * 
     * @param index The index of the firefly.
     * @param time The steps of the wait already done.
     */
    private void wait(int index, int time)
    {
        times[index] = time;
        darks[index] = random.nextInt(SHORTEST_DARK, LONGEST_DARK);
        lights[index] = random.nextInt(SHORTEST_LIGHT, LONGEST_LIGHT);
    }

    /**
     * Go where the camera is not: one left behind on a side comes on the other one.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @param side The side of the view where it is lost: -1 at the left, 1 at the right, 2 over or under it.
     */
    private void leave(Air air, int index, int side)
    {
        final double left = air.getLeft();
        final double right = left + air.getDrawnWidth();
        rest(index, 1);
        if (side < 0 && index < limit)
        {
            start(air, index, right + HIDDEN, right + BESIDE);
        }
        else if (side == 1 && index < limit)
        {
            start(air, index, left - BESIDE, left - HIDDEN);
        }
    }

    /**
     * Wait for a place.
     * 
     * @param index The index of the firefly.
     * @param length The steps before places are tried.
     */
    private void rest(int index, int length)
    {
        here[index] = false;
        steps[index] = 0;
        lengths[index] = length;
    }

    /**
     * Come over a ground of a part of the air, in the dark if the place may be seen now, or wait if no place is found.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @param from The first column.
     * @param to The last column.
     */
    private void start(Air air, int index, double from, double to)
    {
        rest(index, random.nextInt(SHORTEST_WAIT, LONGEST_WAIT));
        final double half = air.getHeight() / 2.0 + BESIDE;
        for (int i = 0; i < TRIES && !here[index]; i++)
        {
            final double x = random.nextDouble(from, to);
            final int column = (int) Math.floor(air.getLevelX(x));
            final int ground = air.getPlaces()
                                  .choose(random,
                                          column,
                                          column + 1,
                                          (int) (air.getLevelY(air.getY()) - half) - RANGE,
                                          (int) (air.getLevelY(air.getY()) + half));
            // Fewer and fewer upwards
            final double over = RANGE * (1.0 - Math.sqrt(1.0 - random.nextDouble()));
            if (ground >= 0)
            {
                final double height = air.getPlaces().getHeight(ground) + OVER_GROUND + WANDER + over;
                final double y = air.getLevelY(0.0) - height;
                here[index] = Math.abs(y - air.getY()) < half && isClear(air, x, y);
                columns[index] = x;
                lines[index] = y;
            }
        }
        if (here[index])
        {
            live(air, index);
        }
    }

    /**
     * Choose the life of a firefly that has its place.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     */
    private void live(Air air, int index)
    {
        steps[index] = 0;
        lengths[index] = random.nextInt(SHORTEST_LIFE, LONGEST_LIFE);
        turnsX[index] = TURN / random.nextDouble(SHORTEST_TURN, LONGEST_TURN) * (random.nextInt(2) * 2 - 1);
        turnsY[index] = TURN / random.nextDouble(SHORTEST_TURN, LONGEST_TURN);
        phases[index] = random.nextDouble(0.0, TURN);
        behindTiles[index] = random.nextDouble() < BEHIND;
        sizes[index] = random.nextInt(FireflyPictures.SIZES);
        wait(index, 0);
        final double column = getColumn(index, 1.0) - air.getLeft();
        if (column < -HIDDEN || column > air.getDrawnWidth() + (double) HIDDEN)
        {
            // Out of the view: anywhere between the end of a light and the end of the next one
            times[index] = random.nextInt(darks[index] + lights[index]);
            if (times[index] >= darks[index] && !isAlone(air, index))
            {
                times[index] = 0;
            }
        }
    }

    /**
     * Tell where a firefly is lost.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @return -1 left of the view, 1 right of it, 2 over it or under it, 0 if it is in the view or near it.
     */
    private int getSide(Air air, int index)
    {
        final double column = columns[index] - air.getLeft();
        int side = 0;
        if (column < -BESIDE)
        {
            side = -1;
        }
        else if (column > air.getDrawnWidth() + (double) BESIDE)
        {
            side = 1;
        }
        else if (Math.abs(lines[index] - air.getY()) > air.getHeight() / 2.0 + BESIDE)
        {
            side = 2;
        }
        return side;
    }

    /**
     * Tell if no other firefly shines near one.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @return {@code true} if there is none.
     */
    private boolean isAlone(Air air, int index)
    {
        final double x = getColumn(index, 1.0);
        final double y = getLine(air, index, 1.0);
        boolean alone = true;
        for (int i = 0; i < here.length; i++)
        {
            final boolean shines = i != index && here[i] && times[i] >= darks[i];
            alone = alone && !(shines && Math.hypot(getColumn(i, 1.0) - x, getLine(air, i, 1.0) - y) < APART);
        }
        return alone;
    }

    /**
     * Tell if a firefly can wander around a place: no ground anywhere on its curve nor just under it, all of it over
     * the water.
     * 
     * @param air The air.
     * @param x The column in the air.
     * @param y The line in the air.
     * @return {@code true} if it can.
     */
    static boolean isClear(Air air, double x, double y)
    {
        boolean clear = y + WANDER + OVER_WATER <= air.getSurface();
        for (int column = -WANDER; column <= WANDER + LOOK && clear; column += LOOK)
        {
            for (int line = -WANDER; line < WANDER + OVER_GROUND + LOOK && clear; line += LOOK)
            {
                clear = !AirGround.isGround(air,
                                            x + Math.min(column, WANDER),
                                            y + Math.min(line, WANDER + OVER_GROUND - 1.0));
            }
        }
        return clear;
    }

    /**
     * Get the number of fireflies, living or not.
     * 
     * @return The number.
     */
    int getCount()
    {
        return here.length;
    }

    /**
     * Tell if a firefly lives.
     * 
     * @param index The index of the firefly.
     * @return {@code true} if it does, shining or not.
     */
    boolean isHere(int index)
    {
        return here[index];
    }

    /**
     * Get the column of a firefly.
     * 
     * @param index The index of the firefly.
     * @param alpha The part of the step, from 0 to 1.
     * @return The column of its middle in the air.
     */
    double getColumn(int index, double alpha)
    {
        return columns[index] + getWay(turnsX[index] * (steps[index] - 1.0 + alpha) + phases[index]);
    }

    /**
     * Get the line of a firefly: a water that rises takes it up.
     * 
     * @param air The air.
     * @param index The index of the firefly.
     * @param alpha The part of the step, from 0 to 1.
     * @return The line of its middle in the air.
     */
    double getLine(Air air, int index, double alpha)
    {
        final double way = getWay(turnsY[index] * (steps[index] - 1.0 + alpha) - phases[index]);
        return Math.min(lines[index] + way, air.getSurface() - OVER_WATER);
    }

    /**
     * Get the place on a curve: two turns, one in the other.
     * 
     * @param turn The angle done, radians.
     * @return The pixels from its middle, {@value #WANDER} at most on both sides.
     */
    private static double getWay(double turn)
    {
        return WANDER * (FIRST * Math.sin(turn) + (1.0 - FIRST) * Math.sin(FASTER * turn));
    }

    /**
     * Get the light of a firefly.
     * 
     * @param index The index of the firefly.
     * @param alpha The part of the step, from 0 to 1.
     * @return The opacity, 0 in the dark, 1 when it shines.
     */
    double getOpacity(int index, double alpha)
    {
        final double age = times[index] - 1.0 + alpha - darks[index];
        return Easing.SMOOTHSTEP.apply(Math.clamp(age / COMING, 0.0, 1.0))
               * Easing.SMOOTHSTEP.apply(Math.clamp((lights[index] - age) / GOING, 0.0, 1.0));
    }

    /**
     * Tell if a firefly is behind the tiles.
     * 
     * @param index The index of the firefly.
     * @return {@code true} behind them, {@code false} before them.
     */
    boolean isBehind(int index)
    {
        return behindTiles[index];
    }

    /**
     * Get the size of a firefly.
     * 
     * @param index The index of the firefly.
     * @return The size, less than {@link FireflyPictures#SIZES}.
     */
    int getSize(int index)
    {
        return sizes[index];
    }
}
