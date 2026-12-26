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

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Sheets of fog that drift over the tiles, behind the actors, each one at its own speed and growing thicker and
 * thinner at its own time: their banks never meet twice the same way.
 */
final class FogDrawing implements AmbienceEffect
{
    /** Width of a sheet, pixels: more than a view, so a bank is seen once. */
    private static final int WIDTH = 512;
    /** Height of a sheet, pixels. */
    private static final int HEIGHT = 256;
    /** Columns and lines of the first grid of the banks of each sheet: wider than high. */
    private static final int[][] GRIDS =
    {
        {4, 4}, {5, 6}
    };
    /** Speed of each sheet without wind, pixels by step. */
    private static final double[] SPEEDS =
    {
        0.09, -0.13
    };
    /** Part of the wind that carries each sheet. */
    private static final double[] WINDS =
    {
        0.6, 1.0
    };
    /** Part of the opacity that comes and goes. */
    private static final double CHANGE = 0.6;
    /** Shortest time of a change of a sheet, seconds. */
    private static final double SHORTEST = 6.0;
    /** Longest time of a change of a sheet, seconds. */
    private static final double LONGEST = 14.0;
    /** Lines a sheet goes up and down. */
    private static final double RISE_LINES = 24.0;

    /** The sheets. */
    private final Pieces pieces;
    /** The way of each sheet in the air. */
    private final double[] drift = new double[GRIDS.length];
    /** The way of each sheet at the start of the step. */
    private final double[] previousDrift = new double[GRIDS.length];
    /** The strength of each sheet. */
    private final Swell[] thickness = new Swell[GRIDS.length];
    /** The height of each sheet. */
    private final Swell[] rise = new Swell[GRIDS.length];
    /** The colour, opaque. */
    private final int tint;
    /** The opacity of the thickest fog. */
    private final double opacity;
    /** The layer. */
    private final int layer;

    /**
     * Create the fog.
     * 
     * @param theme The ambience of the theme.
     * @param opacity The opacity of the thickest fog, from 0 to 1.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    FogDrawing(ThemeAmbience theme, double opacity, AmbienceSetup setup, RandomSource random)
    {
        super();

        final TextureStore textures = setup.textures();
        final List<IntSupplier> sheets = new ArrayList<>();
        tint = ThemeColor.OPAQUE | theme.color();
        this.opacity = opacity;
        layer = setup.among();
        for (int i = 0; i < GRIDS.length; i++)
        {
            final int[] grid = GRIDS[i];
            sheets.add(() -> textures.create(WIDTH,
                                             HEIGHT,
                                             FogBanks.create(WIDTH, HEIGHT, grid[0], grid[1], random)));
            thickness[i] = new Swell(random, SHORTEST, LONGEST);
            rise[i] = new Swell(random, SHORTEST, LONGEST);
        }
        pieces = new Pieces(textures, sheets);
    }

    @Override
    public void step(Air air)
    {
        for (int i = 0; i < drift.length; i++)
        {
            previousDrift[i] = drift[i];
            drift[i] += SPEEDS[i] + WINDS[i] * air.getWind();
            thickness[i].step();
            rise[i].step();
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < drift.length; i++)
        {
            final double way = previousDrift[i] + (drift[i] - previousDrift[i]) * air.getAlpha();
            final int left = Math.floorMod(Math.round(air.getDrawnX(way, 1.0)), WIDTH) - WIDTH;
            final int top = Math.floorMod(Math.round(air.getDrawnY(rise[i].get() * RISE_LINES, 1.0)), HEIGHT) - HEIGHT;
            final double thick = 1.0 - CHANGE + CHANGE * thickness[i].get();
            final float alpha = (float) (opacity * thick * air.getStrength() * air.getPart());
            for (int y = top; y < air.getHeight(); y += HEIGHT)
            {
                renderRow(commands, air, pieces.get(i), left, y, alpha);
            }
        }
    }

    /**
     * Draw a sheet again and again across the view.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param sheet The sheet.
     * @param left The left of the first one.
     * @param top The top of the sheets.
     * @param alpha The opacity.
     */
    private void renderRow(CommandBuffer commands, Air air, int sheet, int left, int top, float alpha)
    {
        for (int x = left; x < air.getDrawnWidth(); x += WIDTH)
        {
            renderPart(commands, air, sheet, x, top, alpha);
        }
    }

    /**
     * Draw the part of a sheet in the view, if any.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param sheet The sheet.
     * @param x The left of the sheet.
     * @param y The top of the sheet.
     * @param alpha The opacity.
     */
    private void renderPart(CommandBuffer commands, Air air, int sheet, int x, int y, float alpha)
    {
        final int left = Math.max(0, x);
        final int top = Math.max(0, y);
        final int width = Math.min(air.getDrawnWidth(), x + WIDTH) - left;
        final int height = Math.min(air.getHeight(), y + HEIGHT) - top;
        if (width > 0 && height > 0)
        {
            commands.add(sheet, left - x, top - y, width, height)
                    .position((float) left, (float) top)
                    .tint(tint)
                    .alpha(alpha)
                    .layer(layer);
        }
    }

    @Override
    public boolean makeNext()
    {
        return pieces.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        return pieces.getReleases();
    }
}
