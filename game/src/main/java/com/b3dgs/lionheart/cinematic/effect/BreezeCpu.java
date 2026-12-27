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
package com.b3dgs.lionheart.cinematic.effect;

import java.util.List;

import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.render.FilterParameter;

/**
 * The CPU version of the breaths of wind ({@code cinematics/effects/breeze.frag}), those of the sixth world
 * ({@code view.ambience.WindDrawing}, with its numbers): long thin lines run to the left along a slow wave of the air,
 * by pieces of 4 pixels, fading at both ends. Each lives a short time, then comes back elsewhere after a pause, or
 * stays away while the wind is low. Nothing is kept from a frame to the next: the numbers of a line are those of its
 * place in the table of the lines and of the count of its lives.
 * 
 * <p>
 * Parameters: {@code width} and {@code height} (the screen the lines cross, pixels), {@code lines} (the most lines at
 * once), {@code wind} (the speed of the mean wind, pixels per second), {@code flight} (the speed of the air to the left
 * as the view flies through it, pixels per second). The place of the effect is the top left of that screen, on a whole
 * pixel.
 * </p>
 */
final class BreezeCpu extends CpuEffect
{
    /** Most lines. */
    static final int MOST = 24;
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("width",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("height",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lines", 0.0F, 0.0F, MOST),
                                                        new FilterParameter("wind",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("flight",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the wind. */
    private static final int WIND = 3;
    /** Index of the flight. */
    private static final int FLIGHT = 4;
    /** Numbers between two lines. */
    private static final int NUMBERS = 11;
    /** Place of the number of a line for its presence. */
    private static final int PRESENCE = 3;
    /** Place of the number of a line for its speed. */
    private static final int SPEED = 4;
    /** Place of the number of a line for its length. */
    private static final int SPAN = 5;
    /** Place of the number of a line for its column. */
    private static final int COLUMN = 6;
    /** Place of the number of a line for the length of its wave. */
    private static final int WAVE = 7;
    /** Place of the number of a line for the height of its wave. */
    private static final int WAVE_HEIGHT = 8;
    /** Place of the number of a line for its row. */
    private static final int ROW = 9;
    /** Place of the number of a line for its opacity. */
    private static final int OPACITY = 10;
    /** Shortest time from a life of a line to the next, seconds: the longest life. */
    private static final double TURN = 2.8;
    /** Time the slowest line has more from a life to the next, seconds. */
    private static final double PAUSE = 0.4;
    /** Shortest life, and what the longest one has more, seconds. */
    private static final double LIFE = 1.4;
    /** Time between two strengths of the wind, seconds. */
    private static final double BREATH = 7.5;
    /** Place of the strengths of the wind. */
    private static final double STRENGTHS = 71.0;
    /** Share of the wind left by the lowest strength. */
    private static final double LOW = 0.3;
    /** Share of the lines that come at the lowest strength. */
    private static final double FEWEST = 0.6;
    /** Share of the wind the highest strength adds. */
    private static final double FASTER = 1.4;
    /** Shortest line, pixels. */
    private static final double SHORT = 60.0;
    /** Length the longest line has more, pixels. */
    private static final double LONGER = 90.0;
    /** Length of a piece of a line, pixels. */
    private static final int PIECE = 4;
    /** Shortest wave, pixels. */
    private static final double WAVE_SHORT = 110.0;
    /** Length the longest wave has more, pixels. */
    private static final double WAVE_LONGER = 150.0;
    /** Highest wave, pixels. */
    private static final double WAVE_HIGHEST = 7.0;
    /** A turn, radians. */
    private static final double FULL_TURN = 6.2832;
    /** Factor of the smooth step. */
    private static final double SMOOTH = 3.0;
    /** Red of the air; its green and its blue are full. */
    private static final double RED = 0.8667;

    /** The number of the line shaded. */
    private int line;
    /** The lives the line shaded lived. */
    private double count;
    /** The time since the line shaded came, seconds. */
    private double time;
    /** The life of the line shaded, seconds. */
    private double duration;

    /**
     * Create the effect.
     */
    BreezeCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get a number of the line shaded in its present life.
     * 
     * @param index The place of the number.
     * @return The number, from 0 to 1.
     */
    private double number(int index)
    {
        return Shading.number((double) line + index, count);
    }

    /**
     * Get the strength of the wind: it goes slowly from a value to another one.
     * 
     * @param breath The time, in times between two values.
     * @return The strength, from 0 to 1.
     */
    private static double force(double breath)
    {
        final double part = Shading.fract(breath);
        final double cell = Math.floor(breath);
        return Values.lerp(Shading.number(STRENGTHS, cell),
                           Shading.number(STRENGTHS, cell + 1.0),
                           part * part * (SMOOTH - 2.0 * part));
    }

    /**
     * Draw the line shaded, piece by piece.
     * 
     * @param force The strength of the wind as the line came.
     */
    private void draw(double force)
    {
        final double speed = value(WIND) * (LOW + FASTER * force) * (1.0 + Shading.HALF * number(SPEED))
                             + value(FLIGHT);
        final double span = SHORT + LONGER * number(SPAN);
        final double middle = value(0) * number(COLUMN) - speed * (time - duration * Shading.HALF);
        final double head = Math.floor(middle - span * Shading.HALF + Shading.HALF);
        final int pieces = (int) (span / PIECE);
        final double angle = FULL_TURN / (WAVE_SHORT + WAVE_LONGER * number(WAVE));
        final double wave = WAVE_HIGHEST * number(WAVE_HEIGHT);
        final double row = value(1) * number(ROW);
        final double opacity = Shading.HALF * (1.0 - Shading.HALF * number(OPACITY))
                               * Math.sin(Math.PI * time / duration) * getStrength();
        for (int i = 0; i < pieces; i++)
        {
            final double column = head + (double) i * PIECE;
            final double rise = wave * Math.sin((column + value(FLIGHT) * getClock()) * angle);
            final int y = (int) (getOriginY() + Math.floor(row + rise + Shading.HALF));
            if (y >= 0 && y < getHeight())
            {
                final int left = Math.clamp((long) (getOriginX() + column), 0, getWidth());
                final int right = Math.clamp((long) (getOriginX() + column) + PIECE, 0, getWidth());
                final double shown = Math.sin(Math.PI * (i + Shading.HALF) / pieces);
                drawPiece(y * getWidth() + left, right - left, opacity * shown);
            }
        }
    }

    /**
     * Give pixels of a row a part of the colour of the air.
     * 
     * @param first The first pixel.
     * @param pixels The number of pixels.
     * @param air The part, from 0 to 1.
     */
    private void drawPiece(int first, int pixels, double air)
    {
        final int[] target = getTarget();
        for (int i = first; i < first + pixels; i++)
        {
            target[i] = Shading.pack(Values.lerp(Shading.red(target[i]), RED, air),
                                     Values.lerp(Shading.green(target[i]), 1.0, air),
                                     Values.lerp(Shading.blue(target[i]), 1.0, air));
        }
    }

    @Override
    void shade()
    {
        for (int i = 0; i < MOST && i < value(2); i++)
        {
            line = i * NUMBERS;
            final double turn = TURN + PAUSE * Shading.number(line, 1.0);
            final double shift = Shading.number(line, 2.0);
            final double lives = getClock() / turn + shift;
            count = Math.floor(lives);
            duration = LIFE + LIFE * number(1);
            time = (lives - count) * turn - (turn - duration) * number(2);
            final double force = force((count - shift) * turn / BREATH);
            if (time > 0.0 && time < duration && number(PRESENCE) < Values.lerp(FEWEST, 1.0, force))
            {
                draw(force);
            }
        }
    }
}
