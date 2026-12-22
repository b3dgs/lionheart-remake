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
 * the vanishing point, pixels), {@code lightReach} (where its light ends, pixels).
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
                                                                            -EffectFilter.FARTHEST,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightY",
                                                                            0.0F,
                                                                            -EffectFilter.FARTHEST,
                                                                            EffectFilter.FARTHEST),
                                                        new FilterParameter("lightReach",
                                                                            1.0F,
                                                                            1.0F,
                                                                            EffectFilter.FARTHEST));
    /** Index of the horizontal place of the light. */
    private static final int LIGHT_X = 2;
    /** Index of the vertical place of the light. */
    private static final int LIGHT_Y = 3;
    /** Index of the reach of the light. */
    private static final int LIGHT_REACH = 4;
    /** Sheets of motes. */
    private static final int SHEETS = 6;
    /** Distance of the farthest sheet, in distances of the screen. */
    private static final float FAR = 7.0F;
    /** Distance from the farthest sheet to the nearest, in distances of the screen. */
    private static final float RANGE = 5.4F;
    /** Size of a cell of a sheet, pixels at the distance of the screen. */
    private static final float CELL = 30.0F;
    /** Height over the floor under which the motes float, pixels at the distance of the screen. */
    private static final float BAND = 80.0F;
    /** Shift of the cells of a sheet. */
    private static final float SHIFT = 7.3F;
    /** Size of the drift, cells. */
    private static final float DRIFT = 0.15F;
    /** Speed of the drift, radians per second. */
    private static final float DRIFT_SPEED = 0.31F;
    /** Phase of the drift of a sheet. */
    private static final float DRIFT_PHASE = 1.7F;
    /** Place of the first number of a cell, by sheet. */
    private static final float FIRST = 31.0F;
    /** Place of the second number of a cell. */
    private static final float SECOND = 57.0F;
    /** Place of the second number of a cell, by sheet. */
    private static final float SECOND_SHEET = 13.0F;
    /** Place of the third number of a cell. */
    private static final float THIRD = 11.0F;
    /** Place of the third number of a cell, by sheet. */
    private static final float THIRD_SHEET = 5.0F;
    /** Place of the third number of a cell, vertically. */
    private static final float THIRD_ROW = 91.0F;
    /** Share of the cells without a mote. */
    private static final float EMPTY = 0.62F;
    /** Margin of a mote in its cell. */
    private static final float MARGIN = 0.2F;
    /** Room of a mote in its cell. */
    private static final float ROOM = 0.6F;
    /** Half the size a mote gains from the farthest to the nearest, pixels. */
    private static final float GROWTH = 0.75F;
    /** Factor of the fade of the farthest motes. */
    private static final float FADE_IN = 5.0F;
    /** Factor of the fade of the nearest motes. */
    private static final float FADE_OUT = 4.0F;
    /** Lowest light of a twinkling mote. */
    private static final float TWINKLE = 0.6F;
    /** Slowest twinkle. */
    private static final float TWINKLE_SPEED = 1.5F;
    /** A turn, radians. */
    private static final float TURN = 6.2832F;
    /** Light of a mote away from the light. */
    private static final float DARK = 0.5F;
    /** Red of a mote. */
    private static final float RED = 0.21F;
    /** Green of a mote. */
    private static final float GREEN = 0.18F;
    /** Blue of a mote. */
    private static final float BLUE = 0.12F;

    /** The sheet shaded. */
    private float sheet;
    /** The share of its way the sheet shaded has come, 0 for the farthest. */
    private float come;
    /** The distance of the sheet shaded, in distances of the screen. */
    private float far;
    /** The horizontal shift of the cells of the sheet shaded. */
    private float shift;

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
    private float mote(int x, int y)
    {
        final float qx = (x + Shading.HALF - getOriginX()) * far / CELL + shift;
        final float qy = (y + Shading.HALF - getOriginY()) * far / CELL;
        final float cellX = (float) Math.floor(qx);
        final float cellY = (float) Math.floor(qy);
        final float first = Shading.hash(cellX + sheet * FIRST, cellY);
        final float second = Shading.hash(cellX + SECOND, cellY + sheet * SECOND_SHEET);
        final float third = Shading.hash(cellX + THIRD + sheet * THIRD_SHEET, cellY + THIRD_ROW);
        final float offX = (qx - cellX - (MARGIN + ROOM * first)) * CELL / far;
        final float offY = (qy - cellY - (MARGIN + ROOM * second)) * CELL / far;
        final float height = value(1) - (cellY + MARGIN + ROOM * second) * CELL;
        final boolean floats = third >= EMPTY && height >= 0.0F && height <= BAND;
        float light = 0.0F;
        if (floats && Math.max(Math.abs(offX), Math.abs(offY)) <= Shading.HALF + come * GROWTH)
        {
            final float fade = Math.min(come * FADE_IN, 1.0F) * Math.min((1.0F - come) * FADE_OUT, 1.0F);
            final double phase = getClock() * (TWINKLE_SPEED + first * 2.0F) + second * TURN;
            light = fade * (TWINKLE + (1.0F - TWINKLE) * (float) Math.sin(phase));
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
    private void add(float cellX, float cellY, float[] sums)
    {
        final float first = Shading.hash(cellX + sheet * FIRST, cellY);
        final float second = Shading.hash(cellX + SECOND, cellY + sheet * SECOND_SHEET);
        final float centerX = getOriginX() + (cellX + MARGIN + ROOM * first - shift) * CELL / far;
        final float centerY = getOriginY() + (cellY + MARGIN + ROOM * second) * CELL / far;
        final int left = Math.clamp((long) Math.floor(centerX) - 2, 0, getWidth());
        final int right = Math.clamp((long) Math.floor(centerX) + 2 + 1, 0, getWidth());
        final int top = Math.clamp((long) Math.floor(centerY) - 2, 0, getHeight());
        final int bottom = Math.clamp((long) Math.floor(centerY) + 2 + 1, 0, getHeight());
        for (int y = top; y < bottom; y++)
        {
            for (int x = left; x < right; x++)
            {
                if ((float) Math.floor((x + Shading.HALF - getOriginX()) * far / CELL + shift) == cellX
                    && (float) Math.floor((y + Shading.HALF - getOriginY()) * far / CELL) == cellY)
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
    private void addSheet(int index, float[] sums)
    {
        sheet = index;
        come = Shading.fract((value(0) + sheet * RANGE / SHEETS) / RANGE);
        far = FAR - come * RANGE;
        shift = sheet * SHIFT + (float) Math.sin(getClock() * DRIFT_SPEED + sheet * DRIFT_PHASE) * DRIFT;
        final int firstX = (int) Math.floor((Shading.HALF - getOriginX()) * far / CELL + shift);
        final int lastX = (int) Math.floor((getWidth() - Shading.HALF - getOriginX()) * far / CELL + shift);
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
     * Shade a pixel a mote lights.
     * 
     * @param pixel The pixel.
     * @param sum The light of the motes.
     * @param dx The pixel from the light, horizontally.
     * @param dy The pixel from the light, vertically.
     * @return The pixel shaded.
     */
    private int shade(int pixel, float sum, float dx, float dy)
    {
        final float near = Shading.clamp(1.0F - (float) Math.sqrt(dx * dx + dy * dy) / value(LIGHT_REACH));
        final float light = getStrength() * sum * (DARK + (1.0F - DARK) * near);
        return Shading.pack(Shading.red(pixel) + light * RED,
                            Shading.green(pixel) + light * GREEN,
                            Shading.blue(pixel) + light * BLUE);
    }

    @Override
    void shade()
    {
        final float[] sums = getSums();
        for (int i = 0; i < SHEETS; i++)
        {
            addSheet(i, sums);
        }
        final int[] target = getTarget();
        final float lightX = getOriginX() + value(LIGHT_X) - Shading.HALF;
        final float lightY = getOriginY() + value(LIGHT_Y) - Shading.HALF;
        for (int i = 0; i < sums.length; i++)
        {
            if (sums[i] > 0.0F)
            {
                target[i] = shade(target[i], sums[i], i % getWidth() - lightX, i / getWidth() - lightY);
                sums[i] = 0.0F;
            }
        }
    }
}
