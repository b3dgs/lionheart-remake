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
package com.b3dgs.lionheart.actor.ground;

import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * The line of the water of a play, a state of the step (docs/reference/formats/copper.md, "Water: 28966-29602";
 * docs/reference/specs/camera-display.md, "Level, each step"): the rest line ({@code waterLine}), its rise
 * ({@code waterClimbSpeed}), the place in the sine table ({@code waveCounter}) and the line of the wave
 * ({@code realWaterLine}). The stage gives the water of its theme ({@link #setWater(int, int, int, int)}), starts it at
 * each start and restart ({@link #start()}) and steps it before the heroes and the actors ({@link #step()}); the heroes
 * drown under it, the floating platforms, the stone heads and the leapers read it ({@link #getLine()}), the view draws
 * it and never steps it. A line without wave can be set instead ({@link #set(double)}).
 *
 * <p>
 * The lines of the water are in pixels from the top of the map, y downwards, as in the specs; {@link #getLine()} gives
 * meters, y upwards.
 */
public final class WaterLine
{
    /** Entries of the sine table, a period (objects-castle-flight.md, "Sine"). */
    public static final int SINE_ENTRIES = 512;
    /** Amplitude of the sine table. */
    public static final int SINE_AMPLITUDE = 16_384;
    /** Advance of the place in the sine table by step (copper.md, "Water", step 2). */
    public static final int WAVE_SPEED = 2;
    /** Rise of the water by unit of speed, in 1/65536 pixel by step (copper.md, "Water", step 1). */
    public static final int CLIMB_BY_SPEED = 536;
    /** Bits of the fraction of the rest line. */
    public static final int FRACTION = 16;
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

    /** The line without wave, meters, y upwards, {@link Double#NaN} for none; used while the water does not move. */
    private double line = Double.NaN;
    /** {@code true} once the water of a theme is given: it moves at each step. */
    private boolean moving;
    /** Height of the map, pixels. */
    private int mapHeight;
    /** Rest line at each start, pixels from the top of the map. */
    private int startRest;
    /** Speed of the rise at each start. */
    private int startClimb;
    /** Shift of the wave ({@code waterHeight}): up to {@code 64 >> shift} pixels. */
    private int shift;
    /** Rest line, 16.16 pixels from the top of the map ({@code waterLine}). */
    private int rest;
    /** Speed of the rise ({@code waterClimbSpeed}). */
    private int climb;
    /** Place in the sine table ({@code waveCounter}), never reset by a start. */
    private int counter;
    /** Line of the wave, pixels from the top of the map ({@code realWaterLine}). */
    private int real;
    /** {@code true} when the water is lava ({@code lava}, the stage of the last boss): it hurts, nobody drowns. */
    private boolean lava;

    /**
     * Get the line of a play.
     * 
     * @param actors The actors of the play.
     * @return The line, created at the first call.
     */
    public static WaterLine get(Actors actors)
    {
        return actors.getShared(WaterLine.class, WaterLine::new);
    }

    /**
     * Create a line of its own, for a picture of a stage drawn without a play.
     * 
     * @return The line, none.
     */
    public static WaterLine create()
    {
        return new WaterLine();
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
     * Create the line: none.
     */
    private WaterLine()
    {
        super();
    }

    /**
     * Set a line that does not move: no wave, no rise.
     * 
     * @param line The line, meters, y upwards, {@link Double#NaN} for none.
     */
    public void set(double line)
    {
        this.line = line;
        moving = false;
    }

    /**
     * Give the water of the theme of a stage and start it (copper.md, "Water", the table of the stages).
     * 
     * @param mapHeight The height of the map, pixels.
     * @param rest The rest line at each start, pixels from the top of the map.
     * @param shift The shift of the wave ({@code waterHeight}).
     * @param climb The speed of the rise at each start, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step.
     */
    public void setWater(int mapHeight, int rest, int shift, int climb)
    {
        this.mapHeight = mapHeight;
        startRest = rest;
        this.shift = shift;
        startClimb = climb;
        moving = true;
        start();
    }

    /**
     * Start or restart the stage (game-loop.md, "Start and restart", point 7): the rest line and the speed of the rise
     * of the theme; the line of the wave is the rest line until the next step. The place in the sine table goes on.
     */
    public void start()
    {
        if (moving)
        {
            rest = startRest << FRACTION;
            climb = startClimb;
            real = startRest;
        }
    }

    /**
     * Move the water by one step (copper.md, "Water", steps 1 to 3): the rise, the place in the sine table, the line
     * of the wave. Nothing for a line that does not move.
     */
    public void step()
    {
        if (moving)
        {
            rest -= climb * CLIMB_BY_SPEED;
            counter = (counter + WAVE_SPEED) % SINE_ENTRIES;
            final int high = SINE[counter] >> HIGH_BYTE;
            real = (rest >> FRACTION) + (high >> shift);
        }
    }

    /**
     * Set the rest line and the speed of its rise: a marker of the stream, the lava of the last boss.
     * 
     * @param rest The rest line, pixels from the top of the map.
     * @param climb The speed of the rise, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step, positive
     *            upwards.
     */
    public void setLine(int rest, int climb)
    {
        setRest(rest);
        setClimb(climb);
    }

    /**
     * Set the rest line, its fraction cleared.
     * 
     * @param rest The rest line, pixels from the top of the map.
     */
    public void setRest(int rest)
    {
        this.rest = rest << FRACTION;
    }

    /**
     * Set the speed of the rise.
     * 
     * @param climb The speed, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step, positive upwards.
     */
    public void setClimb(int climb)
    {
        this.climb = climb;
    }

    /**
     * Tell that the water is lava (hero.md, "4. Water and lava"): a hero whose feet are 20 pixels under its line is
     * hurt and thrown up, and does not drown; given by the last boss at each start of its stage.
     *
     * @param lava {@code true} for lava.
     */
    public void setLava(boolean lava)
    {
        this.lava = lava;
    }

    /**
     * Tell if the water is lava.
     *
     * @return {@code true} for lava.
     */
    public boolean isLava()
    {
        return lava;
    }

    /**
     * Tell if the line is the water of a theme, which moves at each step.
     * 
     * @return {@code true} once {@link #setWater(int, int, int, int)} was called and until {@link #set(double)}.
     */
    public boolean isMoving()
    {
        return moving;
    }

    /**
     * Tell if the water rises at each start: its speed at each start is not 0.
     * 
     * @return {@code true} for a rising water.
     */
    public boolean isRising()
    {
        return moving && startClimb != 0;
    }

    /**
     * Get the height of the map of the water.
     * 
     * @return The height, pixels.
     */
    public int getMapHeight()
    {
        return mapHeight;
    }

    /**
     * Get the rest line ({@code waterLine}), its whole pixels.
     * 
     * @return The line, pixels from the top of the map.
     */
    public int getRest()
    {
        return rest >> FRACTION;
    }

    /**
     * Get the rest line with its fraction.
     * 
     * @return The line, 16.16 pixels from the top of the map.
     */
    public int getRestFixed()
    {
        return rest;
    }

    /**
     * Get the speed of the rise ({@code waterClimbSpeed}).
     * 
     * @return The speed, in units of {@value #CLIMB_BY_SPEED} / 65536 pixel by step.
     */
    public int getClimb()
    {
        return climb;
    }

    /**
     * Get the place in the sine table ({@code waveCounter}).
     * 
     * @return The place, from 0 to {@value #SINE_ENTRIES} excluded.
     */
    public int getCounter()
    {
        return counter;
    }

    /**
     * Get the line of the wave ({@code realWaterLine}).
     * 
     * @return The line, pixels from the top of the map.
     */
    public int getRealLine()
    {
        return real;
    }

    /**
     * Get the line of the wave: the one the heroes drown under and the actors float on.
     * 
     * @return The line, meters, y upwards, {@link Double#NaN} for none.
     */
    public double getLine()
    {
        if (moving)
        {
            return Scale.toMetersY(real, mapHeight);
        }
        return line;
    }
}
