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
import com.b3dgs.lionheart.core.Scale;

/**
 * The banks of a fog in the {@link Air}. A bank comes at a random time over the ground of a random column of the level,
 * in the view or around it, away from the others, so there is clear air beside it. It is made of {@value #CLOUDS}
 * clouds: each one comes, stays and goes in its own time and drifts at its own speed, so the bank changes its shape and
 * none is seen twice. When the camera goes on, the banks of the columns and of the lines where it arrives are there
 * before the view reaches them.
 */
final class FogField
{
    /** Clouds of a bank. */
    static final int CLOUDS = 3;
    /** Most clouds at once. */
    static final int COUNT = 8 * CLOUDS;
    /** Mean way between two banks in a level with a ground everywhere, pixels, before those too near another one. */
    private static final double APART = 420.0;
    /** Shortest way between two banks at the same height, pixels: more than a bank, so there is clear air between. */
    private static final double CLEAR = 360.0;
    /** Lines between two banks at different heights. */
    private static final double CLEAR_LINES = 128.0;
    /** Columns of the air out of the view where banks come: more than half a bank. */
    private static final double BORDER = 224.0;
    /** Lines of the air out of the view where banks come: more than the height of a cloud over its ground. */
    private static final double BORDER_LINES = 72.0;
    /** Pixels after the border where a cloud is lost. */
    private static final double LOST = 128.0;
    /** Longest way from the middle of a bank to the middle of a cloud, pixels. */
    private static final double SPREAD = 64.0;
    /** Shortest part of the longest way. */
    private static final double NEAREST = 0.5;
    /** Shortest time in which a cloud comes or goes, seconds. */
    private static final double SHORT_FADE = 4.0;
    /** Longest time in which a cloud comes or goes, seconds. */
    private static final double LONG_FADE = 7.0;
    /** Shortest time of a cloud between both, seconds. */
    private static final double SHORT_STAY = 3.0;
    /** Longest time of a cloud between both, seconds. */
    private static final double LONG_STAY = 14.0;
    /** Mean time of a cloud, seconds. */
    private static final double MEAN = SHORT_FADE + LONG_FADE + (SHORT_STAY + LONG_STAY) / 2.0;
    /** Slowest drift without wind, pixels by step. */
    private static final double SLOW = 0.05;
    /** Fastest drift without wind, pixels by step. */
    private static final double FAST = 0.15;
    /** Longest wait, a part of the mean one. */
    private static final double LONGEST_WAIT = 4.0;

    /** The source of the banks. */
    private final RandomSource random;
    /** The columns of the middle of the clouds in the air. */
    private final double[] x = new double[COUNT];
    /** The columns at the start of the step. */
    private final double[] previousX = new double[COUNT];
    /** The lines of the ground of the clouds in the air, y downwards. */
    private final double[] y = new double[COUNT];
    /** The speeds without wind, pixels by step, positive to the right. */
    private final double[] speed = new double[COUNT];
    /** The steps since each cloud came. */
    private final double[] age = new double[COUNT];
    /** The steps in which each cloud comes. */
    private final double[] coming = new double[COUNT];
    /** The step when each cloud starts to go. */
    private final double[] leaving = new double[COUNT];
    /** The steps in which each cloud goes. */
    private final double[] going = new double[COUNT];
    /** The opacity of each cloud, 0 for none. */
    private final double[] opacity = new double[COUNT];
    /** The opacity at the start of the step. */
    private final double[] previousOpacity = new double[COUNT];
    /** The picture of each cloud. */
    private final int[] picture = new int[COUNT];
    /** {@code true} for a cloud in the air. */
    private final boolean[] here = new boolean[COUNT];
    /** The column of the middle of the view at the end of the last step. */
    private double lastX;
    /** The line of the middle of the view at the end of the last step. */
    private double lastY;
    /** {@code true} once the view was seen. */
    private boolean started;
    /** The banks expected before the next one comes: the first one is there from the start. */
    private double wait;

    /**
     * Create the banks, none in the air before the first step.
     * 
     * @param random The source of the banks.
     */
    FogField(RandomSource random)
    {
        super();

        this.random = random;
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
     * Move the clouds by one step, and let banks come. The first step fills the air, with one bank at least where
     * there is a ground.
     * 
     * @param air The air.
     */
    void step(Air air)
    {
        for (int i = 0; i < COUNT; i++)
        {
            if (here[i])
            {
                previousX[i] = x[i];
                previousOpacity[i] = opacity[i];
                x[i] += speed[i] + air.getWind();
                age[i]++;
                opacity[i] = getFade(i) * air.getStrength();
                here[i] = age[i] < leaving[i] + going[i] && isAround(air, i);
            }
        }
        final double left = air.getLeft() - BORDER;
        final double width = air.getDrawnWidth() + 2.0 * BORDER;
        final double top = air.getY() - air.getHeight() / 2.0 - BORDER_LINES;
        final double height = air.getHeight() + 2.0 * BORDER_LINES;
        final double moveX = started ? air.getX() - lastX : width;
        final double moveY = started ? air.getY() - lastY : 0.0;
        lastX = air.getX();
        lastY = air.getY();
        started = true;
        final double columns = Math.min(width, Math.abs(moveX));
        final double lines = Math.min(height, Math.abs(moveY));
        come(air, moveX > 0.0 ? left + width - columns : left, columns, top, height, 1.0);
        come(air, left, width, moveY > 0.0 ? top + height - lines : top, lines, 1.0);
        come(air, left, width, top, height, Scale.STEP_SECONDS / MEAN);
    }

    /**
     * Tell if a cloud is in the view or around it.
     * 
     * @param air The air.
     * @param index The index of the cloud.
     * @return {@code false} if it is lost.
     */
    private boolean isAround(Air air, int index)
    {
        final double column = x[index] - air.getLeft();
        return Math.clamp(column, -BORDER - LOST, air.getDrawnWidth() + BORDER + LOST) == column
               && Math.abs(y[index] - air.getY()) <= air.getHeight() / 2.0 + BORDER_LINES + LOST;
    }

    /**
     * Let banks come in a part of the air.
     * 
     * @param air The air.
     * @param left Its first column.
     * @param width The number of its columns.
     * @param top Its first line.
     * @param height The number of its lines, 0 for none.
     * @param part The part of the banks of this part of the air that comes now: 1 where the camera arrives, for banks
     *            that came before, somewhere in their time; less for new ones.
     */
    private void come(Air air, double left, double width, double top, double height, double part)
    {
        if (height > 0.0)
        {
            wait -= width / APART * part;
        }
        while (wait <= 0.0)
        {
            wait += nextWait();
            final double column = left + random.nextDouble() * width;
            final double ground = chooseGround(air, column, top, Math.min(air.getSurface(), top + height));
            if (ground < Double.POSITIVE_INFINITY && isClear(column, ground))
            {
                addBank(air, column, ground, part == 1.0);
            }
        }
    }

    /**
     * Choose a ground of a column, any of them as often.
     * 
     * @param air The air.
     * @param column The column of the air.
     * @param top The first line where it may be.
     * @param bottom The line where it may not be any more.
     * @return The line of the ground in the air, {@link Double#POSITIVE_INFINITY} for none.
     */
    private double chooseGround(Air air, double column, double top, double bottom)
    {
        double chosen = Double.POSITIVE_INFINITY;
        int count = 0;
        for (double line = top; line < bottom + Scale.PIXELS_PER_METER; line += Scale.PIXELS_PER_METER)
        {
            final double ground = AirGround.getGround(air, column, line);
            if (ground >= top
                && ground < bottom
                && !AirGround.isGround(air, column, line - Scale.PIXELS_PER_METER))
            {
                count++;
                if (random.nextInt(count) == 0)
                {
                    chosen = ground;
                }
            }
        }
        return chosen;
    }

    /**
     * Tell if a place is away from every cloud.
     * 
     * @param column The column in the air.
     * @param line The line in the air.
     * @return {@code true} if a bank can come there.
     */
    private boolean isClear(double column, double line)
    {
        boolean clear = true;
        for (int i = 0; i < COUNT; i++)
        {
            clear &= !here[i] || Math.abs(x[i] - column) >= CLEAR || Math.abs(y[i] - line) >= CLEAR_LINES;
        }
        return clear;
    }

    /**
     * Add the clouds of a bank, if there is room for them.
     * 
     * @param air The air.
     * @param column The column of the bank in the air.
     * @param ground The line of its ground in the air.
     * @param old {@code true} for a bank that came before.
     */
    private void addBank(Air air, double column, double ground, boolean old)
    {
        final double way = random.nextInt(2) == 0 ? 1.0 : -1.0;
        int added = 0;
        for (int i = 0; i < COUNT && added < CLOUDS; i++)
        {
            if (!here[i])
            {
                final double aside = SPREAD * (2.0 * added / (CLOUDS - 1) - 1.0);
                x[i] = column + aside * random.nextDouble(NEAREST, 1.0);
                y[i] = ground;
                speed[i] = way * random.nextDouble(SLOW, FAST);
                picture[i] = random.nextInt(FogBanks.COUNT);
                coming[i] = Scale.toSteps(random.nextDouble(SHORT_FADE, LONG_FADE));
                leaving[i] = coming[i] + Scale.toSteps(random.nextDouble(SHORT_STAY, LONG_STAY));
                going[i] = Scale.toSteps(random.nextDouble(SHORT_FADE, LONG_FADE));
                age[i] = old ? random.nextDouble() * (leaving[i] + going[i]) : 0.0;
                opacity[i] = getFade(i) * air.getStrength();
                previousX[i] = x[i];
                previousOpacity[i] = opacity[i];
                here[i] = true;
                added++;
            }
        }
    }

    /**
     * Get how much a cloud is there: more and more, whole, then less and less, slowly at both ends of each.
     * 
     * @param index The index of the cloud.
     * @return The part of its opacity, from 0 to 1.
     */
    private double getFade(int index)
    {
        final double come = Math.min(1.0, age[index] / coming[index]);
        final double go = Math.clamp((age[index] - leaving[index]) / going[index], 0.0, 1.0);
        return Easing.SMOOTHSTEP.apply(come) * (1.0 - Easing.SMOOTHSTEP.apply(go));
    }

    /**
     * Tell if a cloud is in the air.
     * 
     * @param index The index of the cloud, less than {@value #COUNT}.
     * @return {@code true} if it can be drawn.
     */
    boolean isHere(int index)
    {
        return here[index];
    }

    /**
     * Get the picture of a cloud.
     * 
     * @param index The index of the cloud.
     * @return The index of the picture, less than {@link FogBanks#COUNT}.
     */
    int getPicture(int index)
    {
        return picture[index];
    }

    /**
     * Get the column where a cloud is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the cloud.
     * @return The column of its middle, pixels from the left of the drawing.
     */
    double getDrawnX(Air air, int index)
    {
        return air.getDrawnX(Scale.interpolate(previousX[index], x[index], air.getAlpha()), 1.0);
    }

    /**
     * Get the line where a cloud is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the cloud.
     * @return The line of its ground, pixels from the top of the view.
     */
    double getDrawnY(Air air, int index)
    {
        return air.getDrawnY(y[index], 1.0);
    }

    /**
     * Get the opacity of a cloud.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the cloud.
     * @return The part of the opacity of the fog, from 0 to 1.
     */
    double getOpacity(Air air, int index)
    {
        return Scale.interpolate(previousOpacity[index], opacity[index], air.getAlpha()) * air.getPart();
    }
}
