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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * Things of a dust that the wind carries over a floor, in the {@link Air}: grains, fewer and fewer with the height, or
 * clouds that lie on it. The floor is the surface of the water, of a lava, for a dust that belongs to it; else the
 * ground of the level, that they follow up and down its slopes, and the water where there is none. They are seen where
 * the {@link Puffs} are.
 */
final class DustField
{
    /** Pixels above and under the view where a ground has dust. */
    private static final double BORDER_LINES = 72.0;
    /** Pixels above and under its floor where a thing looks for it after a step: less than a tile. */
    private static final double REACH = 12.0;
    /** The most that the ground goes up or down in a step, pixels: more is a wall or an edge. */
    private static final double SLOPE = 6.0;
    /** The part of the opacity that comes or goes in a step. */
    private static final double FADE = 0.04;
    /** The largest height, times the mean one. */
    private static final double HIGHEST = 6.0;
    /** The least and the most of the speed, a part of the one of the depth. */
    private static final double SPREAD = 0.3;
    /** Height of the wave of a grain, a part of the mean height. */
    private static final double WAVE = 0.15;
    /** Steps of the shortest wave. */
    private static final double SHORT_WAVE = 90.0;
    /** Steps of the longest wave. */
    private static final double LONG_WAVE = 240.0;
    /** A turn. */
    private static final double FULL_TURN = 2.0 * Math.PI;

    /** How the things look. */
    private final Look look;
    /** {@code true} for a dust of the ground, {@code false} for one of the surface of the water. */
    private final boolean grounded;
    /** The puffs. */
    private final Puffs puffs;
    /** The source of the things. */
    private final RandomSource random;
    /** The width of the air where they are, pixels. */
    private final double width;
    /** The columns in the air. */
    private final double[] x;
    /** The columns in the air at the start of the step. */
    private final double[] previousX;
    /** The lines in the air, y downwards. */
    private final double[] y;
    /** The lines in the air at the start of the step. */
    private final double[] previousY;
    /** The lines of the floors in the air. */
    private final double[] floor;
    /** {@code true} for a floor that is the surface of the water. */
    private final boolean[] onWater;
    /** {@code false} for a thing whose floor ended: it goes away. */
    private final boolean[] held;
    /** The heights over the floors, pixels. */
    private final double[] height;
    /** The parts of the wind that carry the things. */
    private final double[] speed;
    /** The turns of the waves by step. */
    private final double[] turn;
    /** The places in the waves. */
    private final double[] phase;
    /** How much dust there must be for a grain to be seen, from 0 to 1. */
    private final double[] rank;
    /** The parts of the opacity. */
    private final double[] shown;
    /** The parts of the opacity at the start of the step. */
    private final double[] previousShown;
    /** {@code true} once the things are around the view. */
    private boolean filled;

    /**
     * Create the things, none before the first step.
     * 
     * @param width The width of the air where they are, more than the largest view, pixels.
     * @param count Their number.
     * @param look How they look.
     * @param grounded {@code true} for a dust of the ground, {@code false} for one of the surface of the water.
     * @param puffs The puffs.
     * @param random The source of the things.
     */
    DustField(double width, int count, Look look, boolean grounded, Puffs puffs, RandomSource random)
    {
        super();

        this.width = width;
        this.look = look;
        this.grounded = grounded;
        this.puffs = puffs;
        this.random = random;
        x = new double[count];
        previousX = new double[count];
        y = new double[count];
        previousY = new double[count];
        floor = new double[count];
        onWater = new boolean[count];
        held = new boolean[count];
        height = new double[count];
        speed = new double[count];
        turn = new double[count];
        phase = new double[count];
        rank = new double[count];
        shown = new double[count];
        previousShown = new double[count];
    }

    /**
     * Move the things by one step. The first one puts them around the view.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        final double left = air.getX() - width / 2.0;
        for (int i = 0; i < x.length; i++)
        {
            if (filled)
            {
                previousX[i] = x[i];
                previousY[i] = y[i];
                previousShown[i] = shown[i];
                move(air, i, left);
            }
            else
            {
                place(air, i, left + random.nextDouble() * width);
                shown[i] = getTarget(i);
                previousShown[i] = shown[i];
            }
        }
        filled = true;
    }

    /**
     * Move a thing by one step. One that leaves the air of the view comes back by the other side; one that lost its
     * floor goes away, then comes elsewhere.
     * 
     * @param air The air.
     * @param index The index of the thing.
     * @param left The left of the air where the things are.
     */
    private void move(Air air, int index, double left)
    {
        x[index] += air.getWind() * speed[index];
        final double column = x[index] - left;
        final double around = column - Math.floor(column / width) * width;
        if (Double.compare(around, column) != 0)
        {
            place(air, index, left + around);
            shown[index] = getTarget(index);
            previousShown[index] = shown[index];
            return;
        }
        if (held[index])
        {
            follow(air, index);
        }
        else if (shown[index] <= 0.0)
        {
            place(air, index, left + random.nextDouble() * width);
        }
        phase[index] += turn[index];
        y[index] = getLine(index);
        shown[index] += Math.clamp(getTarget(index) - shown[index], -FADE, FADE);
    }

    /**
     * Place a thing over a floor of a column.
     * 
     * @param air The air.
     * @param index The index of the thing.
     * @param column The column in the air.
     */
    private void place(Air air, int index, double column)
    {
        x[index] = column;
        previousX[index] = column;
        final double lines = air.getHeight() / 2.0 + BORDER_LINES;
        final double bottom = air.getY() + lines;
        double line = Double.POSITIVE_INFINITY;
        if (isGrounded(air))
        {
            line = AirGround.choose(air, random, column, air.getY() - lines, Math.min(air.getSurface(), bottom));
        }
        onWater[index] = Double.compare(line, Double.POSITIVE_INFINITY) == 0;
        floor[index] = onWater[index] ? air.getSurface() : line;
        held[index] = floor[index] < Double.POSITIVE_INFINITY;
        height[index] = Math.min(HIGHEST, -Math.log(1.0 - random.nextDouble())) * look.height();
        speed[index] = look.wind() * random.nextDouble(1.0 - SPREAD, 1.0 + SPREAD);
        turn[index] = FULL_TURN / random.nextDouble(SHORT_WAVE, LONG_WAVE);
        phase[index] = random.nextDouble() * FULL_TURN;
        rank[index] = random.nextDouble();
        y[index] = getLine(index);
        previousY[index] = y[index];
        shown[index] = 0.0;
        previousShown[index] = 0.0;
    }

    /**
     * Tell if the dust is the one of the ground.
     * 
     * @param air The air.
     * @return {@code true} if it is, or without water.
     */
    private boolean isGrounded(Air air)
    {
        return grounded || Double.compare(air.getSurface(), Double.POSITIVE_INFINITY) == 0;
    }

    /**
     * Keep a thing over its floor after a step, or let it go where the floor ends or a wall starts.
     * 
     * @param air The air.
     * @param index The index of the thing.
     */
    private void follow(Air air, int index)
    {
        if (onWater[index])
        {
            floor[index] = air.getSurface();
            held[index] = floor[index] < Double.POSITIVE_INFINITY
                          && (!isGrounded(air) || AirGround.isSky(air, x[index], floor[index] - 1.0));
            return;
        }
        final double next = getFloor(air, x[index], floor[index]);
        held[index] = next < Double.POSITIVE_INFINITY
                      && next < air.getSurface()
                      && Math.abs(next - air.getY()) <= air.getHeight() / 2.0 + BORDER_LINES;
        if (held[index])
        {
            floor[index] = next;
        }
    }

    /**
     * Get the floor of a column beside another one.
     * 
     * @param air The air.
     * @param column The column in the air.
     * @param before The line of the floor beside it.
     * @return The line of its floor, {@link Double#POSITIVE_INFINITY} where it ends or where a wall starts.
     */
    static double getFloor(Air air, double column, double before)
    {
        double line = before - REACH;
        while (line < before + REACH && !AirGround.isGround(air, column, line))
        {
            line += REACH;
        }
        final double next = AirGround.getGround(air, column, line);
        return Math.abs(next - before) <= SLOPE ? next : Double.POSITIVE_INFINITY;
    }

    /**
     * Get the line of a thing: over its floor, going up and down a little.
     * 
     * @param index The index of the thing.
     * @return The line in the air.
     */
    private double getLine(int index)
    {
        final double wave = look.height() * WAVE * Math.sin(phase[index]);
        return floor[index] - Math.max(0.0, height[index] + wave);
    }

    /**
     * Get the part of its opacity that a thing goes to.
     * 
     * @param index The index of the thing.
     * @return For a grain all or nothing, more of them where there is more dust; for a cloud, how much dust there is.
     */
    private double getTarget(int index)
    {
        final double dust = held[index] ? puffs.get(x[index]) : 0.0;
        if (look.height() > 0.0)
        {
            return rank[index] < dust ? 1.0 : 0.0;
        }
        return dust;
    }

    /**
     * Get the number of things.
     * 
     * @return The number, seen or not.
     */
    int getCount()
    {
        return x.length;
    }

    /**
     * Get how the things look.
     * 
     * @return The look.
     */
    Look getLook()
    {
        return look;
    }

    /**
     * Get the column of a thing in the air.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The column.
     */
    double getX(Air air, int index)
    {
        return Scale.interpolate(previousX[index], x[index], air.getAlpha());
    }

    /**
     * Get the floor of a thing at the end of the step.
     * 
     * @param index The index of the thing.
     * @return The line in the air.
     */
    double getFloor(int index)
    {
        return floor[index];
    }

    /**
     * Get the column where a thing is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The column, pixels from the left of the drawing.
     */
    double getDrawnX(Air air, int index)
    {
        return air.getDrawnX(getX(air, index), 1.0);
    }

    /**
     * Get the line where a thing is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The line, pixels from the top of the view.
     */
    double getDrawnY(Air air, int index)
    {
        return air.getDrawnY(Scale.interpolate(previousY[index], y[index], air.getAlpha()), 1.0);
    }

    /**
     * Tell if a thing follows the ground, whose slopes are under it.
     * 
     * @param index The index of the thing.
     * @return {@code false} on the surface of the water.
     */
    boolean isOnGround(int index)
    {
        return !onWater[index];
    }

    /**
     * Get the opacity of a thing.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The part of the opacity of its look, from 0 to 1.
     */
    double getOpacity(Air air, int index)
    {
        return Scale.interpolate(previousShown[index], shown[index], air.getAlpha()) * air.getPart();
    }

    /**
     * How the things of a dust look.
     * 
     * @param width The width of a grain, pixels.
     * @param height The mean height over the floor, pixels: at this one a square meter has 0.37 times the grains that
     *            are just over the floor, at twice this one 0.14 times. 0 for clouds, on the floor.
     * @param wind The part of the wind that carries them.
     * @param opacity The largest opacity.
     */
    record Look(int width, double height, double wind, double opacity)
    {
        // Values only
    }
}
