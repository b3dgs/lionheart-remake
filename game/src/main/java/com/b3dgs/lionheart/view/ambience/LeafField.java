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
 * The leaves of a depth. A leaf comes at a random time, out of the view, at an edge that the air goes through: the
 * upper one, the one of the wind, the one where the camera goes. So many come by each edge that the view has about the
 * same number of leaves in it at rest and in a run, few at once, sometimes none; a strong gust brings two or three at
 * once. Each one swings at its own pace while it falls, slower at both ends of its swing, until it is out of the view,
 * on the ground, where it stays a moment, or in the water, where it sinks.
 */
final class LeafField
{
    /** The leaves of the background. */
    static final Depth FAR = new Depth(0.6, 0.28, 0.6, false);
    /** The leaves of the foreground, at the depth of the tiles. */
    static final Depth NEAR = new Depth(1.0, 0.45, 1.0, true);
    /** Most leaves of a depth at once. */
    static final int COUNT = 16;
    /** Largest part added to the speed of a leaf and to the width of its swing. */
    private static final double SPREAD = 0.6;
    /** Width of the swing of a slow leaf of the foreground on each side, pixels. */
    private static final double SWING = 9.0;
    /** Shortest time of a swing, seconds. */
    private static final double SHORTEST = 2.2;
    /** Longest time of a swing, seconds. */
    private static final double LONGEST = 3.8;
    /** Part of the fall that stops at the ends of a swing. */
    private static final double HANG = 0.55;
    /** Lines under the surface of the water where a leaf is seen no more. */
    private static final double SINK = 14.0;
    /** Part of its speed that a leaf keeps in the water. */
    private static final double WATER = 0.4;
    /** Shortest time of a leaf on the ground, seconds. */
    private static final double SHORT_REST = 1.0;
    /** Longest time of a leaf on the ground, seconds. */
    private static final double LONG_REST = 3.0;
    /** Time in which a leaf on the ground goes away, seconds. */
    private static final double LEAVE = 0.6;
    /** Pixels out of the view where a leaf comes. */
    private static final double BORDER = 8.0;
    /** Pixels out of the view where a leaf is lost: more than the place of the last one of a gust. */
    private static final double LOST = 80.0;
    /** Strength of the wind from which leaves come together. */
    private static final double GUST = 0.85;
    /** Most leaves that come with another one in a gust. */
    private static final int COMPANIONS = 2;
    /** Longest way between two leaves of a gust, pixels. */
    private static final double APART = 30.0;
    /** Longest wait, a part of the mean one. */
    private static final double LONGEST_WAIT = 4.0;
    /** A turn. */
    private static final double TURN = 2.0 * Math.PI;

    /** The leaves in a pixel of the air, on average. */
    private final double density;
    /** The depth. */
    private final Depth look;
    /** The source of the leaves. */
    private final RandomSource random;
    /** The columns in the air at this depth. */
    private final double[] x = new double[COUNT];
    /** The lines in the air, y downwards. */
    private final double[] y = new double[COUNT];
    /** The columns at the start of the step. */
    private final double[] previousX = new double[COUNT];
    /** The lines at the start of the step. */
    private final double[] previousY = new double[COUNT];
    /** The place of each leaf in its swing, radians. */
    private final double[] phase = new double[COUNT];
    /** The pace of the swing, radians by step. */
    private final double[] pace = new double[COUNT];
    /** The size of the swing and the speed of the leaf in its fall. */
    private final double[] vigour = new double[COUNT];
    /** The shape of each leaf. */
    private final int[] shape = new int[COUNT];
    /** {@code true} for a leaf in the air. */
    private final boolean[] here = new boolean[COUNT];
    /** The steps that a leaf still stays on the ground, 0 for one that falls. */
    private final int[] rest = new int[COUNT];
    /** The column of the middle of the view at the end of the last step, in the air at the depth of the level. */
    private double lastX;
    /** The line of the middle of the view at the end of the last step. */
    private double lastY;
    /** {@code true} once the view was seen. */
    private boolean started;
    /** The leaves expected before the next one comes. */
    private double wait;

    /**
     * Create the leaves of a depth, none in the air.
     * 
     * @param density The leaves by square meter of the view, on average.
     * @param look The depth.
     * @param random The source of the leaves.
     */
    LeafField(double density, Depth look, RandomSource random)
    {
        super();

        this.density = density / (Scale.PIXELS_PER_METER * Scale.PIXELS_PER_METER);
        this.look = look;
        this.random = random;
        wait = nextWait();
    }

    /**
     * Choose a wait: times without rule, short ones more often than long ones.
     * 
     * @return The wait, 1 on average.
     */
    private double nextWait()
    {
        return Math.min(LONGEST_WAIT, -Math.log(1.0 - random.nextDouble()));
    }

    /**
     * Move the leaves by one step, and let some come.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        final double moveX = started ? (air.getX() - lastX) * look.depth() : 0.0;
        final double moveY = started ? (air.getY() - lastY) * look.depth() : 0.0;
        lastX = air.getX();
        lastY = air.getY();
        started = true;
        for (int i = 0; i < COUNT; i++)
        {
            previousX[i] = x[i];
            previousY[i] = y[i];
            if (rest[i] > 0)
            {
                rest[i]--;
                here[i] = rest[i] > 0;
            }
            else if (here[i])
            {
                fall(air, i);
            }
        }
        come(air, air.getWind() * look.wind() - moveX, look.fall() * (1.0 + SPREAD / 2.0) - moveY);
    }

    /**
     * Move a leaf that falls.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     */
    private void fall(Air air, int index)
    {
        phase[index] = (phase[index] + pace[index]) % TURN;
        final double across = Math.cos(phase[index]);
        final double way = look.fall() * vigour[index] * (1.0 - HANG + 2.0 * HANG * across * across);
        final double swing = SWING * look.wind() * vigour[index] * pace[index] * across;
        final double free = getDepthInWater(air, index) > 0.0 ? WATER : 1.0;
        x[index] += (swing + air.getWind() * look.wind()) * free;
        y[index] += way * free;
        if (look.lands())
        {
            final double ground = AirGround.getGround(air, x[index], y[index]);
            if (y[index] >= ground && previousY[index] <= ground)
            {
                y[index] = ground;
                rest[index] = (int) Scale.toSteps(random.nextDouble(SHORT_REST, LONG_REST));
            }
        }
        here[index] = getDepthInWater(air, index) < SINK && isAround(air, index);
    }

    /**
     * Tell if a leaf is in the view or near it.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     * @return {@code false} if it is lost.
     */
    private boolean isAround(Air air, int index)
    {
        final double column = x[index] - getLeft(air);
        final double line = y[index] - getTop(air);
        return column >= -LOST
               && column <= air.getDrawnWidth() + LOST
               && line >= -LOST
               && line <= air.getHeight() + LOST;
    }

    /**
     * Get the left of the drawing.
     * 
     * @param air The air.
     * @return The column in the air at this depth, at the end of the step.
     */
    private double getLeft(Air air)
    {
        return air.getLeft() - air.getX() + air.getX() * look.depth();
    }

    /**
     * Get the top of the view.
     * 
     * @param air The air.
     * @return The line in the air at this depth, at the end of the step.
     */
    private double getTop(Air air)
    {
        return air.getY() * look.depth() - air.getHeight() / 2.0;
    }

    /**
     * Let leaves come by the edges that the air goes through, the more the faster it does.
     * 
     * @param air The air.
     * @param speedX The mean speed of the leaves in the view, pixels by step to the right.
     * @param speedY The mean speed of the leaves in the view, pixels by step downwards.
     */
    private void come(Air air, double speedX, double speedY)
    {
        final double aside = Math.abs(speedX) * air.getHeight();
        final double through = aside + Math.abs(speedY) * air.getDrawnWidth();
        wait -= density * through * air.getStrength();
        if (wait <= 0.0)
        {
            wait += nextWait();
            final boolean side = random.nextDouble() * through < aside;
            final double speed = side ? speedX : speedY;
            final double along = random.nextDouble() * (side ? air.getHeight() : air.getDrawnWidth());
            add(air, side, speed, BORDER, along);
            if (air.getStrength() > GUST)
            {
                addCompanions(air, side, speed, along);
            }
        }
    }

    /**
     * Add the leaves that come with another one in a gust.
     * 
     * @param air The air.
     * @param side {@code true} at the left or the right of the view, {@code false} above or under it.
     * @param speed The speed of the leaves through this edge: positive at the left or above.
     * @param along The place of the first leaf along the edge, pixels from its left or its top.
     */
    private void addCompanions(Air air, boolean side, double speed, double along)
    {
        final int companions = random.nextInt(COMPANIONS + 1);
        for (int i = 1; i <= companions; i++)
        {
            add(air,
                side,
                speed,
                BORDER + random.nextDouble(0.0, i * APART),
                along + random.nextDouble(-APART, APART));
        }
    }

    /**
     * Add a leaf out of the view, if there is room for it: none in the ground nor under the water.
     * 
     * @param air The air.
     * @param side {@code true} at the left or the right of the view, {@code false} above or under it.
     * @param speed The speed of the leaves through this edge: positive at the left or above.
     * @param out The pixels out of the view.
     * @param along The place along the edge, pixels from its left or its top.
     */
    private void add(Air air, boolean side, double speed, double out, double along)
    {
        final int index = getFree();
        if (index == COUNT)
        {
            return;
        }
        final double edge = side ? air.getDrawnWidth() : air.getHeight();
        final double across = speed > 0.0 ? -out : out + edge;
        x[index] = getLeft(air) + (side ? across : along);
        y[index] = getTop(air) + (side ? along : across);
        previousX[index] = x[index];
        previousY[index] = y[index];
        phase[index] = random.nextDouble(0.0, TURN);
        pace[index] = TURN * Scale.STEP_SECONDS / random.nextDouble(SHORTEST, LONGEST);
        vigour[index] = 1.0 + random.nextDouble(0.0, SPREAD);
        shape[index] = look.lands() ? random.nextInt(LeafPictures.SHAPE_COUNT) : LeafPictures.SMALL;
        rest[index] = 0;
        here[index] = getDepthInWater(air, index) <= 0.0
                      && !(look.lands() && AirGround.isGround(air, x[index], y[index]));
    }

    /**
     * Get the first leaf that is not in the air.
     * 
     * @return Its index, {@value #COUNT} for none.
     */
    private int getFree()
    {
        int index = 0;
        while (index < COUNT && here[index])
        {
            index++;
        }
        return index;
    }

    /**
     * Get the lines from the surface of the water to a leaf.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     * @return The lines, positive under the surface.
     */
    private double getDepthInWater(Air air, int index)
    {
        return y[index] - air.getY() * look.depth() - (air.getSurface() - air.getY());
    }

    /**
     * Tell if a leaf is in the air.
     * 
     * @param index The index of the leaf, less than {@value #COUNT}.
     * @return {@code true} if it can be drawn.
     */
    boolean isHere(int index)
    {
        return here[index];
    }

    /**
     * Get the shape of a leaf.
     * 
     * @param index The index of the leaf.
     * @return The row of its pictures in {@link LeafPictures}.
     */
    int getShape(int index)
    {
        return shape[index];
    }

    /**
     * Get the picture of a leaf: flat in the middle of its swing, lifted on the side where it goes at each end; flat on
     * the ground.
     * 
     * @param index The index of the leaf.
     * @return The index of the picture in {@link LeafPictures}.
     */
    int getPicture(int index)
    {
        final int middle = LeafPictures.FLAT;
        return rest[index] > 0 ? middle : middle - (int) Math.round(Math.sin(phase[index]) * middle);
    }

    /**
     * Get the column where a leaf is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the leaf.
     * @return The column of its middle, pixels from the left of the drawing.
     */
    double getDrawnX(Air air, int index)
    {
        return air.getDrawnX(Scale.interpolate(previousX[index], x[index], air.getAlpha()), look.depth());
    }

    /**
     * Get the line where a leaf is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the leaf.
     * @return The line of its middle, pixels from the top of the view.
     */
    double getDrawnY(Air air, int index)
    {
        return air.getDrawnY(Scale.interpolate(previousY[index], y[index], air.getAlpha()), look.depth());
    }

    /**
     * Get the opacity of a leaf: whole in the air, less when it sinks or goes away from the ground.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     * @return The opacity, from 0 to 1.
     */
    double getOpacity(Air air, int index)
    {
        final double sunk = 1.0 - Math.clamp(getDepthInWater(air, index) / SINK, 0.0, 1.0);
        // Whole steps of leaving: the division is an integer one
        final long whole = rest[index] / Scale.toSteps(LEAVE);
        final double left = rest[index] > 0 ? Math.min(1.0, (double) whole) : 1.0;
        return air.getPart() * sunk * left;
    }

    /**
     * How the leaves of a depth move.
     * 
     * @param depth The part of the way of the camera that they follow.
     * @param fall The speed of the fall of a slow leaf, pixels by step.
     * @param wind The part of the wind and of the swing that carries them.
     * @param lands {@code true} if they end on the ground of the level.
     */
    record Depth(double depth, double fall, double wind, boolean lands)
    {
        // Values only
    }
}
