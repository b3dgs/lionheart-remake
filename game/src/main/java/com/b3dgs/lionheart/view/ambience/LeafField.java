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
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionheart.core.Scale;

/**
 * The leaves of a depth. A leaf comes at a random time from a tree ({@link Foliage}) of the view or just beside it,
 * over which it appears little by little: none comes from the sky, and a view without any tree has no new one. As
 * many come as keep the density of the theme in the air of a view with trees, on average, at rest and in a run: few at
 * once, sometimes none; a strong gust takes two or three from a tree at once, and no crown gives many in a short time.
 * Each one swings at its own pace while it
 * falls, slower at both ends of its swing, until it is out of the view, on the ground, where it stays a moment, or in
 * the water, where it sinks.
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
    /** Pixels above the view, and beside it on the side of the wind, where a tree gives leaves that come in. */
    private static final int AROUND = 32;
    /** Places of foliage from which leaves come as often as they can, about half a palm: fewer give fewer leaves. */
    private static final int ENOUGH = 48;
    /**
     * Leaves of the trees for one that crosses the open sky: a crown is nearer to the ground than the top of the view,
     * so its leaves are seen for a shorter time, and more must come for the same number in the air.
     */
    private static final double MORE = 1.315;
    /** Time in which a crown gives a few leaves only, steps. */
    private static final int CROWN_TIME = (int) Scale.toSteps(10.0);
    /** Most leaves of a depth from a crown in this time. */
    private static final int CROWN_LEAVES = 4;
    /** Width of a crown, pixels: two places nearer than this one are of the same crown. */
    private static final int CROWN_WIDTH = 96;
    /** Height of a crown, pixels. */
    private static final int CROWN_HEIGHT = 48;
    /** Tries to find a crown that can give a leaf. */
    private static final int TRIES = 4;
    /** Time in which a leaf appears over its tree, seconds. */
    private static final double APPEAR = 0.4;
    /** Pixels out of the view where a leaf is lost: more than where a tree gives leaves. */
    private static final double LOST = 80.0;
    /** Strength of the wind from which leaves come together. */
    private static final double GUST = 0.85;
    /** Most leaves that come with another one in a gust. */
    private static final int COMPANIONS = 2;
    /** Longest way between two leaves of a gust, pixels on each side and above. */
    private static final int APART = 30;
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
    /** The steps since each leaf came. */
    private final int[] age = new int[COUNT];
    /** The steps that a leaf still stays on the ground, 0 for one that falls. */
    private final int[] rest = new int[COUNT];
    /** The columns of the last places from which leaves came, in the level. */
    private final int[] lastColumns = new int[COUNT];
    /** The heights of the last places, pixels from the bottom of the level. */
    private final int[] lastHeights = new int[COUNT];
    /** The steps when leaves came from the last places. */
    private final int[] lastTimes = new int[COUNT];
    /** The number of leaves that came. */
    private int given;
    /** The steps done. */
    private int time;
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
        time++;
        for (int i = 0; i < COUNT; i++)
        {
            previousX[i] = x[i];
            previousY[i] = y[i];
            age[i]++;
            if (here[i] && rest[i] > 0)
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
     * Let leaves come from the trees of the view, those above it and those on the side of the wind, the more the faster
     * the air goes through the view.
     * 
     * @param air The air.
     * @param speedX The mean speed of the leaves in the view, pixels by step to the right.
     * @param speedY The mean speed of the leaves in the view, pixels by step downwards.
     */
    private void come(Air air, double speedX, double speedY)
    {
        final int left = (int) Math.ceil(air.getLevelX(air.getLeft()));
        final double top = air.getLevelY(air.getY()) + air.getHeight() / 2.0;
        final int from = air.getWind() > 0.0 ? left - AROUND : left;
        final int to = left + air.getDrawnWidth() + (air.getWind() < 0.0 ? AROUND : 0);
        final int low = (int) Math.ceil(Math.max(top - air.getHeight(), air.getLevelY(air.getSurface())));
        final int high = (int) Math.floor(top) + AROUND;
        final int trees = air.getPlaces().count(from, to, low, high);
        final double through = Math.abs(speedX) * air.getHeight() + Math.abs(speedY) * air.getDrawnWidth();
        wait -= MORE * density * through * air.getStrength() * Math.min(1.0, (double) trees / ENOUGH);
        if (trees > 0 && wait <= 0.0)
        {
            wait += nextWait();
            final int place = add(air, from, to, low, high);
            if (place >= 0 && air.getStrength() > GUST)
            {
                addCompanions(air, place, low);
            }
        }
    }

    /**
     * Add the leaves that a gust takes with another one, from the same tree.
     * 
     * @param air The air.
     * @param place The index of the place of the first leaf.
     * @param low The least height where a leaf comes: the bottom of the view or the water.
     */
    private void addCompanions(Air air, int place, int low)
    {
        final int column = air.getPlaces().getColumn(place);
        final int height = air.getPlaces().getHeight(place);
        final int companions = random.nextInt(COMPANIONS + 1);
        for (int i = 0; i < companions; i++)
        {
            add(air, column - APART, column + APART + 1, Math.max(low, height - APART), height + APART);
        }
    }

    /**
     * Add a leaf over a tree, if there is room for it and if a crown did not give enough leaves just before.
     * 
     * @param air The air.
     * @param from The first column of the level where it may come, a place of foliage being in this part.
     * @param to The column after the last one.
     * @param low The least height, pixels from the bottom of the level.
     * @param high The largest height.
     * @return The index of its place of foliage, -1 if none came.
     */
    private int add(Air air, int from, int to, int low, int high)
    {
        final Places trees = air.getPlaces();
        final int count = trees.count(from, to, low, high);
        final int index = getFree();
        for (int i = 0; i < TRIES && index < COUNT; i++)
        {
            final int place = trees.find(random.nextInt(count), from, low, high);
            if (canGive(trees.getColumn(place), trees.getHeight(place)))
            {
                start(air, index, trees.getColumn(place), trees.getHeight(place));
                return place;
            }
        }
        return -1;
    }

    /**
     * Tell if a crown can give a leaf: not too many just before, so no row of leaves falls from it.
     * 
     * @param column The column of the place in the level.
     * @param height Its height, pixels from the bottom of the level.
     * @return {@code true} if it can.
     */
    private boolean canGive(int column, int height)
    {
        int before = 0;
        for (int i = 0; i < Math.min(given, COUNT); i++)
        {
            if (time - lastTimes[i] < CROWN_TIME
                && Math.abs(lastColumns[i] - column) <= CROWN_WIDTH
                && Math.abs(lastHeights[i] - height) <= CROWN_HEIGHT)
            {
                before++;
            }
        }
        return before < CROWN_LEAVES;
    }

    /**
     * Start a leaf over a place of foliage.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     * @param column The column of the place in the level.
     * @param height Its height, pixels from the bottom of the level.
     */
    private void start(Air air, int index, int column, int height)
    {
        x[index] = getLeft(air) + column - air.getLevelX(air.getLeft());
        y[index] = getTop(air) + air.getLevelY(air.getY()) + air.getHeight() / 2.0 - height;
        previousX[index] = x[index];
        previousY[index] = y[index];
        phase[index] = random.nextDouble(0.0, TURN);
        pace[index] = TURN * Scale.STEP_SECONDS / random.nextDouble(SHORTEST, LONGEST);
        vigour[index] = 1.0 + random.nextDouble(0.0, SPREAD);
        shape[index] = look.lands() ? random.nextInt(LeafPictures.SHAPE_COUNT) : LeafPictures.SMALL;
        age[index] = 0;
        rest[index] = 0;
        here[index] = true;
        final int last = given % COUNT;
        lastColumns[last] = column;
        lastHeights[last] = height;
        lastTimes[last] = time;
        given++;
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
        return air.getDrawnX(Values.lerp(previousX[index], x[index], air.getAlpha()), look.depth());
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
        return air.getDrawnY(Values.lerp(previousY[index], y[index], air.getAlpha()), look.depth());
    }

    /**
     * Get the opacity of a leaf: whole in the air, less when it comes, sinks or goes away from the ground.
     * 
     * @param air The air.
     * @param index The index of the leaf.
     * @return The opacity, from 0 to 1.
     */
    double getOpacity(Air air, int index)
    {
        final double sunk = 1.0 - Math.clamp(getDepthInWater(air, index) / SINK, 0.0, 1.0);
        final double left = rest[index] > 0 ? Math.min(1.0, rest[index] / (double) Scale.toSteps(LEAVE)) : 1.0;
        final double come = Math.min(1.0, age[index] / (double) Scale.toSteps(APPEAR));
        return air.getPart() * come * sunk * left;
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
