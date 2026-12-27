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
 * The lightnings of a storm: now and then, in the heavy part of its rain, a jagged bolt comes down from the top of the
 * view through the open sky to a ground or to the water, with a branch or two, and goes away in less than half a
 * second. Each one lightens the scene once ({@link #getFlash(double)}), a little and for a short time: at least
 * {@value #SHORTEST} seconds pass between two, for the eyes of the player.
 */
final class Lightning
{
    /** Shortest time between two lightnings, seconds. */
    static final double SHORTEST = 4.0;
    /** Longest time between two lightnings in the heavy part of a storm, seconds. */
    static final double LONGEST = 14.0;
    /** Largest part of the light of a lightning in the colours of the scene. */
    static final double BRIGHTEST = 0.4;
    /** Steps in which the scene is lightened by a lightning. */
    static final int FLASH = 16;
    /** Steps of a lightning. */
    static final int LIFE = 20;
    /** Largest number of pieces of a branch. */
    static final int BRANCH = 5;
    /** Largest number of branches. */
    static final int BRANCHES = 2;
    /** Weakest rain with lightnings. */
    static final double HEAVY = 0.55;
    /** Time before another try when no ground is found, seconds. */
    private static final double RETRY = 0.5;
    /** Columns tried at once. */
    private static final int TRIES = 8;
    /** Lines over the view where a bolt starts. */
    private static final double ABOVE = 32.0;
    /** Shortest bolt in the view, pixels. */
    private static final double LOWEST = 72.0;
    /** Lines over a ground where plants and stones are before the sky. */
    private static final double PLANTS = 40.0;
    /** Fewest columns from the side of the view to the end of a bolt. */
    private static final double SIDE = 12.0;
    /** Least lean of a piece of a branch. */
    private static final int SPREAD = 4;
    /** Steps of the flash before it goes. */
    private static final int HOLD = 2;
    /** Opacity of the bolt by step: it is seen twice, then goes away. */
    private static final double[] SHOWN =
    {
        1.0, 1.0, 1.0, 1.0, 0.8, 0.45, 0.25, 0.25, 1.0, 1.0, 0.9, 0.7, 0.55, 0.42, 0.32, 0.24, 0.17, 0.11, 0.06, 0.03,
        0.0
    };

    /** The source of the lightnings. */
    private final RandomSource random;
    /** The most pieces of a bolt. */
    private final int most;
    /** The columns where the pieces start in the air. */
    private final double[] x;
    /** The lines where the pieces start in the air. */
    private final double[] y;
    /** The lean of the pieces. */
    private final int[] lean;
    /** The shapes of the pieces. */
    private final int[] shape;
    /** The lines of the pieces, all of them but for the last one of the bolt. */
    private final int[] height;
    /** The number of pieces of the bolt. */
    private int trunk;
    /** The number of pieces, those of the branches after those of the bolt. */
    private int count;
    /** The variant of the thunder of the last lightning. */
    private int variant;
    /** The steps since the last lightning. */
    private int age = LIFE;
    /** The steps before the next one. */
    private double wait;

    /**
     * Create the lightnings, none before the first storm.
     * 
     * @param height The largest height of the view.
     * @param random The source of the lightnings.
     */
    Lightning(int height, RandomSource random)
    {
        super();

        this.random = random;
        most = (int) Math.ceil((height + ABOVE) / BoltPictures.HEIGHT);
        final int size = most + BRANCHES * BRANCH;
        x = new double[size];
        y = new double[size];
        lean = new int[size];
        shape = new int[size];
        this.height = new int[size];
        wait = nextWait();
    }

    /**
     * Choose the time before the next lightning.
     * 
     * @return The time, steps.
     */
    private double nextWait()
    {
        return (double) Scale.toSteps(random.nextDouble(SHORTEST, LONGEST));
    }

    /**
     * Go one step further.
     * 
     * @param air The air.
     * @param strength The strength of the rain, 0 when no lightning may fall.
     * @return {@code true} if a lightning falls in this step.
     */
    boolean step(Air air, double strength)
    {
        age = Math.min(LIFE, age + 1);
        wait -= 1.0;
        if (wait > 0.0 || strength < HEAVY || age < LIFE)
        {
            return false;
        }
        boolean found = false;
        for (int i = 0; i < TRIES && !found; i++)
        {
            found = fall(air, air.getLeft() + random.nextDouble() * air.getDrawnWidth());
        }
        if (found)
        {
            addBranches(air);
            // One of the other variants, by the shape of the bolt: no draw, the weather of a stage stays the same
            variant = (variant + 1 + shape[0] % (AmbienceEar.THUNDERS - 1)) % AmbienceEar.THUNDERS;
            age = 0;
            wait = nextWait();
        }
        else
        {
            wait = (double) Scale.toSteps(RETRY);
        }
        return found;
    }

    /**
     * Look for the way of a bolt, to the first ground under it.
     * 
     * @param air The air.
     * @param start The column where it starts, in the air.
     * @return {@code true} if it goes through the sky only and ends in the view.
     */
    private boolean fall(Air air, double start)
    {
        final double top = air.getY() - air.getHeight() / 2.0;
        double column = Math.rint(start);
        double line = Math.rint(top - ABOVE);
        double ground = Double.POSITIVE_INFINITY;
        double covered = Double.POSITIVE_INFINITY;
        trunk = 0;
        while (trunk < most && Double.compare(ground, Double.POSITIVE_INFINITY) == 0)
        {
            place(trunk, column, line, random.nextInt(-BoltPictures.LEAN, BoltPictures.LEAN));
            for (int i = 0; i < BoltPictures.HEIGHT
                            && Double.compare(ground, Double.POSITIVE_INFINITY) == 0; i++)
            {
                final double here = column + BoltPictures.getColumn(lean[trunk], shape[trunk], i);
                covered = AirGround.isSky(air, here, line + i) ? covered : Math.min(covered, line + i);
                final double under = line + i + 1.0;
                ground = under >= air.getSurface() ? under : AirGround.getCrossed(air, here, under, under + 1.0);
                height[trunk] = i + 1;
            }
            column += lean[trunk];
            line += BoltPictures.HEIGHT;
            trunk++;
        }
        count = trunk;
        return ground >= top + LOWEST
               && ground < top + air.getHeight()
               && ground - covered <= PLANTS
               && isInside(air);
    }

    /**
     * Tell if the bolt ends away from the sides of the view.
     * 
     * @param air The air.
     * @return {@code true} if it does.
     */
    private boolean isInside(Air air)
    {
        final double end = getEndX() - air.getLeft();
        return end >= SIDE && end <= air.getDrawnWidth() - SIDE;
    }

    /**
     * Place a piece.
     * 
     * @param index The index of the piece.
     * @param column The column where it starts in the air.
     * @param line The line where it starts in the air.
     * @param aside The columns it goes aside.
     */
    private void place(int index, double column, double line, int aside)
    {
        x[index] = column;
        y[index] = line;
        lean[index] = aside;
        shape[index] = random.nextInt(BoltPictures.SHAPES);
        height[index] = BoltPictures.HEIGHT;
    }

    /**
     * Add the branches of the bolt: each one leaves it between its first pieces in the view and its last ones, to the
     * other side than the one before, and ends in the sky.
     * 
     * @param air The air.
     */
    private void addBranches(Air air)
    {
        final int first = (int) Math.ceil(ABOVE / BoltPictures.HEIGHT);
        int side = random.nextInt(2) == 0 ? 1 : -1;
        final int branches = random.nextInt(1, BRANCHES);
        for (int i = 0; i < branches; i++)
        {
            final int from = random.nextInt(first, Math.max(first, trunk - 2));
            final int pieces = random.nextInt(2, BRANCH);
            double column = x[from];
            double line = y[from];
            for (int j = 0; j < pieces && AirGround.isSky(air, column, line + BoltPictures.HEIGHT); j++)
            {
                place(count, column, line, side * random.nextInt(SPREAD, BoltPictures.LEAN));
                column += lean[count];
                line += BoltPictures.HEIGHT;
                count++;
            }
            side = -side;
        }
    }

    /**
     * Get the number of pieces to draw.
     * 
     * @return The number, 0 without lightning.
     */
    int getCount()
    {
        return age < LIFE ? count : 0;
    }

    /**
     * Tell if a piece is one of a branch.
     * 
     * @param index The index of the piece.
     * @return {@code false} for one of the bolt.
     */
    boolean isBranch(int index)
    {
        return index >= trunk;
    }

    /**
     * Get the column where a piece starts.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the piece.
     * @return The column, pixels from the left of the drawing.
     */
    double getDrawnX(Air air, int index)
    {
        return air.getDrawnX(x[index], 1.0);
    }

    /**
     * Get the line where a piece starts.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the piece.
     * @return The line, pixels from the top of the view.
     */
    double getDrawnY(Air air, int index)
    {
        return air.getDrawnY(y[index], 1.0);
    }

    /**
     * Get the lean of a piece.
     * 
     * @param index The index of the piece.
     * @return The columns it goes aside.
     */
    int getLean(int index)
    {
        return lean[index];
    }

    /**
     * Get the shape of a piece.
     * 
     * @param index The index of the piece.
     * @return The shape, less than {@link BoltPictures#SHAPES}.
     */
    int getShape(int index)
    {
        return shape[index];
    }

    /**
     * Get the lines of a piece.
     * 
     * @param index The index of the piece.
     * @return The lines, fewer for the piece that ends on the ground.
     */
    int getHeight(int index)
    {
        return height[index];
    }

    /**
     * Get the end of the last bolt.
     * 
     * @return Its column in the air.
     */
    double getEndX()
    {
        // A bolt has one piece at least; none before the first one
        final int last = Math.max(0, trunk - 1);
        return x[last] + BoltPictures.getColumn(lean[last], shape[last], height[last] - 1);
    }

    /**
     * Get the ground of the last bolt.
     * 
     * @return Its line in the air.
     */
    double getEndY()
    {
        final int last = Math.max(0, trunk - 1);
        return y[last] + height[last];
    }

    /**
     * Tell if a lightning fell in the last step.
     * 
     * @return {@code true} if its flash starts.
     */
    boolean isFallen()
    {
        return age == 0;
    }

    /**
     * Get the variant of the thunder of the last lightning.
     * 
     * @return The variant, less than {@link AmbienceEar#THUNDERS}, never the one of the lightning before.
     */
    int getVariant()
    {
        return variant;
    }

    /**
     * Get the opacity of the lightning.
     * 
     * @param alpha The part of the step drawn.
     * @return The opacity, from 0 to 1.
     */
    double getOpacity(double alpha)
    {
        final int now = Math.min(age, LIFE);
        return Values.lerp(SHOWN[Math.max(0, now - 1)], SHOWN[now], alpha);
    }

    /**
     * Get the light of the lightning in the scene: at once, then away.
     * 
     * @param alpha The part of the step drawn.
     * @return The part of the light in the colours of the scene, from 0 to {@value #BRIGHTEST}.
     */
    double getFlash(double alpha)
    {
        return BRIGHTEST * Values.lerp(getLight(age - 1), getLight(age), alpha);
    }

    /**
     * Get the light of a step.
     * 
     * @param step The steps since the lightning, -1 before it.
     * @return The part of the largest light, from 0 to 1.
     */
    private static double getLight(int step)
    {
        if (step < 0)
        {
            return 0.0;
        }
        final double left = Math.clamp((double) (FLASH - step) / (FLASH - HOLD), 0.0, 1.0);
        return Easing.SMOOTHSTEP.apply(left);
    }
}
