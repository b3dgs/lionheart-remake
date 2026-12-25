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

import com.b3dgs.lionengine.render.FilterParameter;

/**
 * The CPU version of the dust ({@code cinematics/effects/dust.frag}): motes of one or two pixels float just over the
 * floor of a hall seen from a point, in a few sheets across the view at different distances. Each sheet comes nearer
 * as the view travels, its motes spreading from the vanishing point and sinking out of the view as the floor does,
 * then starts again far away; the motes drift and twinkle, lit by a light.
 * 
 * <p>
 * Parameters: {@code travel} (the way of the view, in distances of the screen), {@code ground} (how far under the
 * vanishing point the floor is at the distance of the screen, pixels), {@code lightX}, {@code lightY} (the light from
 * the vanishing point, pixels), {@code lightReach} (where its light ends, pixels), {@code side}, {@code wall} (from the
 * middle of the hall, pixels at the distance of the screen: the pillars, past which the motes fall into the dark, and
 * the walls, where there is none).
 * </p>
 * 
 * <p>
 * The shader finds, for a pixel and a sheet, the mote of the cell of the sheet the pixel is in. Here each cell on the
 * frame gives its mote, and the pixels around it are tested as the shader tests them.
 * </p>
 */
final class DustCpu extends CpuEffect
{
    /** The parameters of the effect. */
    static final List<FilterParameter> EXTRAS = List.of(new FilterParameter("travel",
                                                                            0.0F,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("ground",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightX",
                                                                            0.0F,
                                                                            EffectFilter.OPPOSITE,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightY",
                                                                            0.0F,
                                                                            EffectFilter.OPPOSITE,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightReach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("side",
                                                                            EffectFilter.FARTHEST,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("wall",
                                                                            EffectFilter.FARTHEST,
                                                                            0.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the horizontal place of the light. */
    private static final int LIGHT_X = 2;
    /** Index of the vertical place of the light. */
    private static final int LIGHT_Y = 3;
    /** Index of the reach of the light. */
    private static final int LIGHT_REACH = 4;
    /** Index of the pillars at the sides. */
    private static final int SIDE = 5;
    /** Index of the walls. */
    private static final int WALL = 6;
    /** Sheets of motes. */
    private static final int SHEETS = 6;
    /** Distance of the farthest sheet, in distances of the screen. */
    private static final double FAR = 7.0;
    /** Distance from the farthest sheet to the nearest, in distances of the screen. */
    private static final double RANGE = 5.4;
    /** Size of a cell of a sheet, pixels at the distance of the screen. */
    private static final double CELL = 30.0;
    /** Height over the floor under which the motes float, pixels at the distance of the screen. */
    private static final double BAND = 80.0;
    /** Shift of the cells of a sheet. */
    private static final double SHIFT = 7.3;
    /** Size of the drift, cells. */
    private static final double DRIFT = 0.15;
    /** Speed of the drift, radians per second. */
    private static final double DRIFT_SPEED = 0.31;
    /** Phase of the drift of a sheet. */
    private static final double DRIFT_PHASE = 1.7;
    /** Place of the first number of a cell, by sheet. */
    private static final double FIRST = 31.0;
    /** Place of the second number of a cell. */
    private static final double SECOND = 57.0;
    /** Place of the second number of a cell, by sheet. */
    private static final double SECOND_SHEET = 13.0;
    /** Place of the third number of a cell. */
    private static final double THIRD = 11.0;
    /** Place of the third number of a cell, by sheet. */
    private static final double THIRD_SHEET = 5.0;
    /** Place of the third number of a cell, vertically. */
    private static final double THIRD_ROW = 91.0;
    /** Share of the cells without a mote. */
    private static final double EMPTY = 0.62;
    /** Margin of a mote in its cell. */
    private static final double MARGIN = 0.2;
    /** Room of a mote in its cell. */
    private static final double ROOM = 0.6;
    /** Half the size a mote gains from the farthest to the nearest, pixels. */
    private static final double GROWTH = 0.75;
    /** Factor of the fade of the farthest motes. */
    private static final double FADE_IN = 5.0;
    /** Factor of the fade of the nearest motes. */
    private static final double FADE_OUT = 4.0;
    /** Lowest light of a twinkling mote. */
    private static final double TWINKLE = 0.6;
    /** Slowest twinkle. */
    private static final double TWINKLE_SPEED = 1.5;
    /** A turn, radians. */
    private static final double TURN = 6.2832;
    /** Light of a mote away from the light. */
    private static final double DARK = 0.5;
    /** Red of a mote. */
    private static final double RED = 0.21;
    /** Green of a mote. */
    private static final double GREEN = 0.18;
    /** Blue of a mote. */
    private static final double BLUE = 0.12;

    /** The sheet shaded. */
    private double sheet;
    /** The share of its way the sheet shaded has come, 0 for the farthest. */
    private double come;
    /** The distance of the sheet shaded, in distances of the screen. */
    private double distance;
    /** The horizontal shift of the cells of the sheet shaded. */
    private double slide;

    /**
     * Create the effect.
     */
    DustCpu()
    {
        super(EXTRAS);
    }

    /**
     * Get the light a mote of the sheet shaded gives a pixel, as the shader does.
     * 
     * @param x The column.
     * @param y The row.
     * @return The light, 0 away from the mote of the cell of the pixel.
     */
    private double mote(int x, int y)
    {
        final double qx = (x + Shading.HALF - getOriginX()) * distance / CELL + slide;
        final double qy = (y + Shading.HALF - getOriginY()) * distance / CELL;
        final double cellX = Math.floor(qx);
        final double cellY = Math.floor(qy);
        final double first = Shading.hash(cellX + sheet * FIRST, cellY);
        final double second = Shading.hash(cellX + SECOND, cellY + sheet * SECOND_SHEET);
        final double third = Shading.hash(cellX + THIRD + sheet * THIRD_SHEET, cellY + THIRD_ROW);
        final double offX = (qx - cellX - (MARGIN + ROOM * first)) * CELL / distance;
        final double offY = (qy - cellY - (MARGIN + ROOM * second)) * CELL / distance;
        final double height = value(1) - (cellY + MARGIN + ROOM * second) * CELL;
        final boolean floats = third >= EMPTY && height >= 0.0 && height <= BAND;
        double light = 0.0;
        if (floats && Math.max(Math.abs(offX), Math.abs(offY)) <= Shading.HALF + come * GROWTH)
        {
            final double fade = Math.min(come * FADE_IN, 1.0) * Math.min((1.0 - come) * FADE_OUT, 1.0);
            final double phase = getClock() * (TWINKLE_SPEED + first * 2.0) + second * TURN;
            light = fade * (TWINKLE + (1.0 - TWINKLE) * Math.sin(phase));
        }
        return light;
    }

    /**
     * Add the mote of a cell of the sheet shaded to the pixels around it.
     * 
     * @param cellX The column of the cell.
     * @param cellY The row of the cell.
     * @param sums The light of each pixel.
     */
    private void add(int cellX, int cellY, double[] sums)
    {
        final double first = Shading.hash(cellX + sheet * FIRST, cellY);
        final double second = Shading.hash(cellX + SECOND, cellY + sheet * SECOND_SHEET);
        final double centerX = getOriginX() + (cellX + MARGIN + ROOM * first - slide) * CELL / distance;
        final double centerY = getOriginY() + (cellY + MARGIN + ROOM * second) * CELL / distance;
        final int left = Math.clamp((long) Math.floor(centerX) - 2, 0, getWidth());
        final int right = Math.clamp((long) Math.floor(centerX) + 2 + 1, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(centerY) - 2, 0, getHeight());
        final int bottom = Math.clamp((long) Math.floor(centerY) + 2 + 1, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            for (int x = left; x < right; x++)
            {
                if ((int) Math.floor((x + Shading.HALF - getOriginX()) * distance / CELL + slide) == cellX
                    && (int) Math.floor((y + Shading.HALF - getOriginY()) * distance / CELL) == cellY)
                {
                    sums[y * getWidth() + x] += mote(x, y);
                }
            }
        }
    }

    /**
     * Add the motes of a sheet: those of the rows of cells that hold the heights where the motes float.
     * 
     * @param index The sheet, from 0.
     * @param sums The light of each pixel.
     */
    private void addSheet(int index, double[] sums)
    {
        sheet = index;
        come = Shading.fract((value(0) + sheet * RANGE / SHEETS) / RANGE);
        distance = FAR - come * RANGE;
        slide = sheet * SHIFT + Math.sin(getClock() * DRIFT_SPEED + sheet * DRIFT_PHASE) * DRIFT;
        final int firstX = (int) Math.floor((Shading.HALF - getOriginX()) * distance / CELL + slide);
        final int lastX = (int) Math.floor((getWidth() - Shading.HALF - getOriginX()) * distance / CELL + slide);
        final int firstY = (int) Math.floor((value(1) - BAND) / CELL) - 1;
        final int lastY = (int) Math.floor(value(1) / CELL);
        for (int cellY = firstY; cellY <= lastY; cellY++)
        {
            for (int cellX = firstX; cellX <= lastX; cellX++)
            {
                if (Shading.hash(cellX + THIRD + sheet * THIRD_SHEET, cellY + THIRD_ROW) >= EMPTY)
                {
                    add(cellX, cellY, sums);
                }
            }
        }
    }

    /**
     * Get the share of the light left at a pixel: less past the pillars, at the place of the floor it shows.
     * 
     * @param x The column.
     * @param y The row.
     * @return The share, from 0 to 1.
     */
    private double open(int x, int y)
    {
        final double under = Math.max(y + Shading.HALF - getOriginY(), 1.0);
        final double away = Math.abs(x + Shading.HALF - getOriginX()) * value(1) / under;
        return Shading.fade(away, value(SIDE), value(WALL));
    }

    /**
     * Shade a pixel a mote lights.
     * 
     * @param pixel The pixel.
     * @param sum The light of the motes.
     * @param dx The pixel from the light, horizontally.
     * @param dy The pixel from the light, vertically.
     * @return The pixel shaded.
     */
    private int shade(int pixel, double sum, double dx, double dy)
    {
        final double near = Shading.clamp(1.0 - Math.sqrt(dx * dx + dy * dy) / value(LIGHT_REACH));
        final double light = getStrength() * sum * (DARK + (1.0 - DARK) * near);
        return Shading.pack(Shading.red(pixel) + light * RED,
                            Shading.green(pixel) + light * GREEN,
                            Shading.blue(pixel) + light * BLUE);
    }

    @Override
    void shade()
    {
        final double[] sums = getSums();
        for (int i = 0; i < SHEETS; i++)
        {
            addSheet(i, sums);
        }
        final int[] target = getTarget();
        final double lightX = getOriginX() + value(LIGHT_X) - Shading.HALF;
        final double lightY = getOriginY() + value(LIGHT_Y) - Shading.HALF;
        for (int y = 0; y < getHeight(); y++)
        {
            for (int x = 0; x < getWidth(); x++)
            {
                final int index = y * getWidth() + x;
                if (sums[index] > 0.0)
                {
                    target[index] = shade(target[index], sums[index] * open(x, y), x - lightX, y - lightY);
                    sums[index] = 0.0;
                }
            }
        }
    }
}
