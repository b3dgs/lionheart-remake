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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * The level of the water of a stage, step by step (docs/reference/specs/camera-display.md, "Level, each step"): the
 * rest line, its rise, the wave and the parity of the pictures of the waves, and the wobble of the lines under the
 * surface ({@link WaterWobble}) if the water of the theme has it. Lines in pixels of the map from its top, Y down; the
 * rest line in 1/65536 pixel.
 */
public final class WaterLevel
{
    /** Entries of the sine table, a period. */
    public static final int SINE_ENTRIES = 512;
    /** Amplitude of the sine table. */
    public static final int SINE_AMPLITUDE = 16_384;
    /** Advance of the place in the sine table by step. */
    public static final int WAVE_SPEED = 2;
    /** Line of the wave before the first step of a start: under any map. */
    public static final int NONE = 32_767;
    /** Rise of the water by unit of speed, in 1/65536 pixel by step. */
    public static final int CLIMB_BY_SPEED = 536;
    /**
     * Lines between the line of the wave and the first line drawn under the water (camera-display.md, "What is
     * drawn").
     */
    public static final int DRAWN = 17;
    /** Seed of the random source of the wobble, a source of the drawing (game.md, "Rules of the code"). */
    public static final long WOBBLE_SEED = 0x5EE_D0F7_A7E4L;
    /** Bits of the fraction of the rest line. */
    private static final int FRACTION = 16;
    /** Shift of an entry of the sine table to its high byte. */
    private static final int HIGH_BYTE = 8;
    /** The sine table: {@code (int) (16384 x sin(2 pi i / 512))}, the table {@code sinus} of the original. */
    private static final int[] SINE = new int[SINE_ENTRIES];

    static
    {
        for (int i = 0; i < SINE_ENTRIES; i++)
        {
            SINE[i] = (int) (SINE_AMPLITUDE * StrictMath.sin(2.0 * StrictMath.PI * i / SINE_ENTRIES));
        }
    }

    /** The water of the theme. */
    private final ThemeWater water;
    /** Height of the map, in pixels. */
    private final int mapHeight;
    /** The wobble of the lines under the surface, {@code null} if the water does not wobble or is not drawn. */
    private final WaterWobble wobble;
    /** Rest line, 16.16 ({@code waterLine}). */
    private int restLine;
    /** Speed of the rise ({@code waterClimbSpeed}). */
    private int climb;
    /** Line of the wave ({@code realWaterLine}). */
    private int line = NONE;
    /** Place in the sine table ({@code waveCounter}). Not reset at a start. */
    private int counter;
    /** Parity of the waves ({@code show_wave}): the waves are shown when it is {@code false}. Not reset at a start. */
    private boolean parity;

    /**
     * Create the water of a stage, at its rest line.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     */
    public WaterLevel(ThemeWater water, int mapHeight)
    {
        this(water, mapHeight, null);
    }

    /**
     * Create the water of a stage drawn in a view, at its rest line, with its wobble if the water of the theme has it.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     * @param lines The height of the view.
     * @param frameLines The height of the logical frame.
     */
    public WaterLevel(ThemeWater water, int mapHeight, int lines, int frameLines)
    {
        this(water,
             mapHeight,
             water.wobble() ? new WaterWobble(new RandomSource(WOBBLE_SEED), lines, frameLines) : null);
    }

    /**
     * Create the water of a stage, at its rest line.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     * @param wobble The wobble of the lines under the surface, {@code null} for none.
     */
    private WaterLevel(ThemeWater water, int mapHeight, WaterWobble wobble)
    {
        super();

        this.water = water;
        this.mapHeight = mapHeight;
        this.wobble = wobble;
        start();
    }

    /**
     * Get an entry of the sine table.
     * 
     * @param index The index, from 0 to {@value #SINE_ENTRIES} excluded.
     * @return The entry.
     */
    public static int sine(int index)
    {
        return SINE[index];
    }

    /**
     * Start or restart the stage: the rest line and the rise of the theme, no wave until the next step.
     */
    public void start()
    {
        restLine = mapHeight + water.line() << FRACTION;
        climb = water.climb();
        line = NONE;
    }

    /**
     * Move the water by one step.
     */
    public void step()
    {
        restLine -= climb * CLIMB_BY_SPEED;
        parity = !parity;
        counter = (counter + WAVE_SPEED) % SINE_ENTRIES;
        final int high = SINE[counter] >> HIGH_BYTE;
        line = (restLine >> FRACTION) + (high >> water.shift());
        if (wobble != null)
        {
            wobble.step();
        }
    }

    /**
     * Set the rest line, as a trigger of 7_1 or a checkpoint of 3_2 does.
     * 
     * @param rest The rest line, in pixels from the top of the map.
     */
    public void setRestLine(int rest)
    {
        restLine = rest << FRACTION;
    }

    /**
     * Set the speed of the rise.
     * 
     * @param speed The speed, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step.
     */
    public void setClimb(int speed)
    {
        climb = speed;
    }

    /**
     * Get the rest line.
     * 
     * @return The rest line, 16.16 pixels from the top of the map.
     */
    public int getRestLine()
    {
        return restLine;
    }

    /**
     * Get the line of the wave ({@code realWaterLine}).
     * 
     * @return The line, in pixels from the top of the map, {@value #NONE} before the first step.
     */
    public int getLine()
    {
        return line;
    }

    /**
     * Get the surface for a camera: the line of the wave from the camera, at least 0.
     * 
     * @param screenY The vertical camera, in pixels from the top of the map.
     * @return The surface, in lines.
     */
    public int getSurface(int screenY)
    {
        return Math.max(0, line - screenY);
    }

    /**
     * Get the first line of the map drawn under the water.
     * 
     * @return The line, in pixels from the top of the map.
     */
    public int getFirstDrawnLine()
    {
        return line + DRAWN;
    }

    /**
     * Tell if the waves are shown in this step ({@code show_wave} is 0).
     * 
     * @return {@code true} on the steps with waves.
     */
    public boolean isWaveStep()
    {
        return !parity;
    }

    /**
     * Get the place in the sine table.
     * 
     * @return The place, from 0 to {@value #SINE_ENTRIES} excluded.
     */
    public int getCounter()
    {
        return counter;
    }

    /**
     * Get the wobble of the lines under the surface.
     * 
     * @return The wobble, {@code null} if the water does not wobble or is not drawn.
     */
    public WaterWobble getWobble()
    {
        return wobble;
    }

    /**
     * Get the water of the theme.
     * 
     * @return The water.
     */
    public ThemeWater getWater()
    {
        return water;
    }
}
