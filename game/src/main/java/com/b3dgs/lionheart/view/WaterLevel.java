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
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.core.Sine;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * The level of the water of a stage as drawn (docs/reference/specs/camera-display.md, "Level, each step"): the line of
 * the wave and the place in the sine table read from the line of the play ({@link WaterLine}, a state of the logic
 * step that this drawing never steps), the parity of the pictures of the waves, and the wobble of the lines under the
 * surface ({@link WaterWobble}) if the water of the theme has it. A picture drawn without a play has a line of its own,
 * which it steps itself. Lines in pixels of the map from its top, Y down; the rest line in 1/65536 pixel.
 */
public final class WaterLevel
{
    /** Entries of the sine table, a period. */
    public static final int SINE_ENTRIES = WaterLine.SINE_ENTRIES;
    /** Amplitude of the sine table. */
    public static final int SINE_AMPLITUDE = WaterLine.SINE_AMPLITUDE;
    /** Advance of the place in the sine table by step. */
    public static final int WAVE_SPEED = WaterLine.WAVE_SPEED;
    /** Line of the wave before the first step of a start: under any map. */
    public static final int NONE = 32_767;
    /** Rise of the water by unit of speed, in 1/65536 pixel by step. */
    public static final int CLIMB_BY_SPEED = WaterLine.CLIMB_BY_SPEED;
    /**
     * Lines between the line of the wave and the first line drawn under the water (camera-display.md, "What is
     * drawn").
     */
    public static final int DRAWN = 17;
    /** Seed of the random source of the wobble, a source of the drawing (game.md, "Rules of the code"). */
    public static final long WOBBLE_SEED = 0x5EE_D0F7_A7E4L;

    /** The water of the theme. */
    private final ThemeWater water;
    /** The line of the water: of the play, or of its own. */
    private final WaterLine source;
    /** {@code true} if the line is its own: stepped and started by this level. */
    private final boolean own;
    /** The wobble of the lines under the surface, {@code null} if the water does not wobble or is not drawn. */
    private final WaterWobble wobble;
    /** Line of the wave ({@code realWaterLine}) of the last step drawn. */
    private int line = NONE;
    /** Place in the sine table ({@code waveCounter}) of the last step drawn. */
    private int counter;
    /** Parity of the waves ({@code show_wave}): the waves are shown when it is {@code false}. Not reset at a start. */
    private boolean parity;

    /**
     * Create the water of a stage drawn without a play, with a line of its own at its rest line.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     */
    public WaterLevel(ThemeWater water, int mapHeight)
    {
        this(water, own(water, mapHeight), true, null);
    }

    /**
     * Create the water of a stage drawn without a play in a view, with a line of its own at its rest line and its
     * wobble if the water of the theme has it.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     * @param lines The height of the view.
     * @param frameLines The height of the logical frame.
     */
    public WaterLevel(ThemeWater water, int mapHeight, int lines, int frameLines)
    {
        this(water, own(water, mapHeight), true, wobble(water, lines, frameLines));
    }

    /**
     * Create the water of a play drawn in a view: the line of the play, read at each step, and the wobble if the water
     * of the theme has it.
     * 
     * @param water The water of the theme.
     * @param source The line of the play, stepped by the play.
     * @param lines The height of the view.
     * @param frameLines The height of the logical frame.
     */
    public WaterLevel(ThemeWater water, WaterLine source, int lines, int frameLines)
    {
        this(water, source, false, wobble(water, lines, frameLines));
    }

    /**
     * Create the water of a stage.
     * 
     * @param water The water of the theme.
     * @param source The line of the water.
     * @param own {@code true} if the line is its own.
     * @param wobble The wobble of the lines under the surface, {@code null} for none.
     */
    private WaterLevel(ThemeWater water, WaterLine source, boolean own, WaterWobble wobble)
    {
        super();

        this.water = water;
        this.source = source;
        this.own = own;
        this.wobble = wobble;
    }

    /**
     * Create a line of its own for the water of a theme, at its rest line.
     * 
     * @param water The water of the theme.
     * @param mapHeight The height of the map, in pixels.
     * @return The line.
     */
    private static WaterLine own(ThemeWater water, int mapHeight)
    {
        final WaterLine line = WaterLine.create();
        line.setWater(mapHeight, mapHeight + water.line(), water.shift(), water.climb());
        return line;
    }

    /**
     * Create the wobble of the water of a theme.
     * 
     * @param water The water of the theme.
     * @param lines The height of the view.
     * @param frameLines The height of the logical frame.
     * @return The wobble, {@code null} if the water does not wobble.
     */
    private static WaterWobble wobble(ThemeWater water, int lines, int frameLines)
    {
        return water.wobble() ? new WaterWobble(new RandomSource(WOBBLE_SEED), lines, frameLines) : null;
    }

    /**
     * Get an entry of the sine table.
     * 
     * @param index The index, from 0 to {@value #SINE_ENTRIES} excluded.
     * @return The entry.
     */
    public static int sine(int index)
    {
        return Sine.get(index);
    }

    /**
     * Start or restart the stage drawn without a play: the rest line and the rise of the theme, no wave until the next
     * step. The line of a play is started by the play.
     */
    public void start()
    {
        if (own)
        {
            source.start();
        }
        line = NONE;
    }

    /**
     * Take the water of the step: its line and its place in the sine table, stepped before by the play (or here for a
     * line of its own), the parity of the waves and the wobble.
     */
    public void step()
    {
        if (own)
        {
            source.step();
        }
        parity = !parity;
        counter = source.getCounter();
        line = source.getRealLine();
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
        source.setRest(rest);
    }

    /**
     * Set the speed of the rise.
     * 
     * @param speed The speed, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step.
     */
    public void setClimb(int speed)
    {
        source.setClimb(speed);
    }

    /**
     * Get the rest line.
     * 
     * @return The rest line, 16.16 pixels from the top of the map.
     */
    public int getRestLine()
    {
        return source.getRestFixed();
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
