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
package com.b3dgs.lionheart.view;

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.scenery.LineScroll;

/**
 * The wobble of the lines under the surface of the water (docs/reference/formats/copper.md, "Water", "Wobble";
 * camera-display.md, "Edge cases"): each group of {@value #GROUP_LINES} lines from the surface down is shifted to the
 * right by its own value, 0 to 6 pixels. The values are a queue, the last one new at each step, so the movement goes
 * up by one group per step. The sprites move as the tiles: each of their lines under the surface by the value of the
 * group of that line.
 * 
 * <p>
 * Each step: {@code count += speed}, from 512 on {@code count -= 512} and {@code speed} is drawn, 7 or 8; the new value
 * is {@code 3 + sinus[count] / strength}; {@code strength} goes by steps of 8 towards a target drawn between 4097 and
 * 8192, and a new target is drawn when it is reached. The original draws from the beam position and a clock, so its
 * sequence is random (A16); this one draws from a seeded source of the drawing.
 * </p>
 * 
 * <p>
 * Each frame of a view: {@link #fill(int, int, int, int)} writes the shift of each line of the frame in a line scroll,
 * {@link #render(CommandBuffer, int)} adds it to the frame after the layer of the hero.
 * </p>
 */
public final class WaterWobble
{
    /** Lines of a group, shifted by one value. */
    public static final int GROUP_LINES = 8;
    /** Values of the queue of the original: 24 groups cover its picture. */
    public static final int QUEUE = 24;
    /** Value at the middle of the wave: the shift at rest. */
    public static final int CENTER = 3;
    /**
     * Largest shift of a line: {@value #CENTER} plus the sine of the largest amplitude divided by the lowest strength,
     * {@value #STRENGTH_MIN}, rounded towards 0 (copper.md, "Wobble": 0 to 6 pixels).
     */
    public static final int MAX_SHIFT = 6;
    /** Lowest speed of the place in the sine table. */
    public static final int SPEED_MIN = 7;
    /** Number of speeds drawn from {@value #SPEED_MIN}. */
    public static final int SPEEDS = 2;
    /** Lowest target of the strength. */
    public static final int STRENGTH_MIN = 4097;
    /** Number of targets of the strength drawn from {@value #STRENGTH_MIN}: up to 8192. */
    public static final int STRENGTHS = 4096;
    /** Change of the strength by step towards its target. */
    public static final int STRENGTH_STEP = 8;
    /** Strength at the start, the highest: the calmest wave (not established, TO BE DEFINED). */
    public static final int STRENGTH_START = STRENGTH_MIN + STRENGTHS - 1;
    /** Speed at the start (not established, TO BE DEFINED). */
    public static final int SPEED_START = SPEED_MIN + SPEEDS - 1;

    /** The random source of the drawing. */
    private final RandomSource random;
    /** The shift of each line of the frame. */
    private final LineScroll scroll;
    /** The values of the groups, from the surface down. */
    private final int[] values;
    /** Place in the sine table. */
    private int count;
    /** Advance of the place by step. */
    private int speed = SPEED_START;
    /** Divisor of the sine. */
    private int strength = STRENGTH_START;
    /** Target of the strength. */
    private int target;

    /**
     * Create the wobble, every group at rest.
     * 
     * @param random The random source of the drawing.
     * @param lines The lines of the view under the surface at most: the queue covers them, at least {@value #QUEUE}
     *            groups as the original.
     * @param frameLines The height of the logical frame, in pixels of the view.
     */
    public WaterWobble(RandomSource random, int lines, int frameLines)
    {
        super();

        this.random = random;
        scroll = new LineScroll(frameLines * DenseTextures.DENSEST);
        values = new int[getGroups(lines)];
        Arrays.fill(values, CENTER);
        target = drawTarget();
    }

    /**
     * Get the number of groups of the queue for a number of lines.
     * 
     * @param lines The lines.
     * @return The groups, at least {@value #QUEUE}.
     */
    public static int getGroups(int lines)
    {
        return Math.max(QUEUE, Math.ceilDiv(lines, GROUP_LINES));
    }

    /**
     * Get the value of a place in the sine table for a strength.
     * 
     * @param count The place, 0 to {@value WaterLevel#SINE_ENTRIES} excluded.
     * @param strength The strength.
     * @return The value, {@code 3 + sinus[count] / strength}, rounded towards 0 as the original.
     */
    public static int getValue(int count, int strength)
    {
        return CENTER + WaterLevel.sine(count) / strength;
    }

    /**
     * Draw the next target of the strength.
     * 
     * @return The target.
     */
    private int drawTarget()
    {
        return STRENGTH_MIN + random.nextInt(STRENGTHS);
    }

    /**
     * Move the wobble by one step: every value goes up by one group, a new one enters at the bottom.
     */
    public void step()
    {
        count += speed;
        if (count >= WaterLevel.SINE_ENTRIES)
        {
            count -= WaterLevel.SINE_ENTRIES;
            speed = SPEED_MIN + random.nextInt(SPEEDS);
        }
        System.arraycopy(values, 1, values, 0, values.length - 1);
        values[values.length - 1] = getValue(count, strength);
        if (strength < target)
        {
            strength = Math.min(strength + STRENGTH_STEP, target);
        }
        else if (strength > target)
        {
            strength = Math.max(strength - STRENGTH_STEP, target);
        }
        if (strength == target)
        {
            target = drawTarget();
        }
    }

    /**
     * Get the shift of a group.
     * 
     * @param group The group, 0 for the first {@value #GROUP_LINES} lines under the surface.
     * @return The shift to the right, in pixels, 0 to 6.
     */
    public int getShift(int group)
    {
        return values[Math.clamp(group, 0, values.length - 1)];
    }

    /**
     * Get the shift of a line of a view.
     * 
     * @param line The line of the view.
     * @param first The first line of the view under the surface.
     * @return The shift to the right in pixels: 0 above the surface, else the value of the group of the line, counted
     *         from the first line under the surface.
     */
    public int getShift(int line, int first)
    {
        return line < first ? 0 : getShift((line - first) / GROUP_LINES);
    }

    /**
     * Write the shift of each line of the frame: 0 out of the water of the view, the value of its group under it.
     * 
     * @param frameLine The line of the frame of the first line of the view, in pixels of the view.
     * @param first The first line of the view under the surface.
     * @param height The height of the view.
     * @param density The pixels of the frame for one of the view, on each axis.
     * @return {@code true} if a line of the view is under the surface.
     */
    public boolean fill(int frameLine, int first, int height, int density)
    {
        scroll.clear();
        if (first >= height)
        {
            return false;
        }
        final int start = Math.max(0, frameLine + Math.max(0, first));
        final int end = Math.min(scroll.getLineCount(), (frameLine + height) * density);
        for (int line = start * density; line < end; line++)
        {
            scroll.set(line, getShift(line / density - frameLine, first) * density);
        }
        return true;
    }

    /**
     * Add the shift of the lines to the frame: every line drawn so far, up to the layer, is moved.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param layer The last layer moved.
     */
    public void render(CommandBuffer commands, int layer)
    {
        scroll.render(commands, layer);
    }

    /**
     * Get the shift of each line of the frame, as written by the last {@link #fill(int, int, int, int)}.
     * 
     * @return The line scroll.
     */
    public LineScroll getScroll()
    {
        return scroll;
    }

    /**
     * Get the number of groups.
     * 
     * @return The groups.
     */
    public int getGroups()
    {
        return values.length;
    }

    /**
     * Get the place in the sine table.
     * 
     * @return The place.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get the strength.
     * 
     * @return The divisor of the sine.
     */
    public int getStrength()
    {
        return strength;
    }

    /**
     * Get the speed.
     * 
     * @return The advance of the place by step.
     */
    public int getSpeed()
    {
        return speed;
    }
}
