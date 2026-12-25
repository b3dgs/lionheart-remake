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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * The drawing of the surface of a water in the view of a player: the waves, the bubbles of the remake and, without the
 * flicker of the original game, the second playfield at half opacity under the surface
 * (docs/reference/specs/copper.md, "Water"; camera-display.md, "Alternating effects").
 */
final class WaterSurface
{
    /**
     * Opacity of what the original shows one step out of two, without the flicker of the original game: a choice of the
     * remake (docs/game.md, "Mean of the alternating effects").
     */
    private static final float MEAN = 0.5F;

    /** The water. */
    private final WaterLevel water;
    /** Steps of a picture of the waves. */
    private final int steps;
    /** The view. */
    private final PlayerView view;
    /** Tell if the original game flickers. */
    private final boolean flicker;
    /** Picture of the waves. */
    private final IndexedPicture waves;
    /** Line palette of the waves. */
    private final int palette;
    /** Pictures of a bubble, {@code null} without bubbles. */
    private final IndexedPicture bubblePictures;
    /** The bubbles of the surface, {@code null} without bubbles. */
    private final SurfaceBubbles bubbles;

    /**
     * Create the surface of a water.
     * 
     * @param theme The water of the theme.
     * @param water The water.
     * @param given What the renderer was given.
     * @param view The view of the player.
     * @param flicker {@code true} to flicker as the original game.
     * @param mapWidth The width of the map, in pixels.
     */
    WaterSurface(ThemeWater theme,
                 WaterLevel water,
                 StageTextures given,
                 PlayerView view,
                 boolean flicker,
                 int mapWidth)
    {
        super();

        this.water = water;
        this.view = view;
        this.flicker = flicker;
        steps = theme.steps();
        waves = given.getWaves();
        palette = given.getWavesPalette();
        bubblePictures = given.getBubbles();
        bubbles = SurfaceBubbles.create(theme, bubblePictures, mapWidth);
    }

    /**
     * Move the bubbles by one step.
     */
    void step()
    {
        if (bubbles != null)
        {
            bubbles.step();
        }
    }

    /**
     * Show the second playfield at half opacity from the top of the waves down, without the flicker of the original
     * game (camera-display.md, "Alternating effects": the mean of the step with the playfield and of the step without
     * it): the colour 0 of each line, the sky, drawn over it at half opacity, behind the tiles.
     * 
     * @param commands The buffer.
     * @param sky The picture of the sky.
     * @param skyPalette The line palette of the sky.
     * @param line The line of the view of the top of the waves.
     */
    void renderHalfBackground(CommandBuffer commands, IndexedPicture sky, int skyPalette, int line)
    {
        final int lines = view.getHeight() - line;
        if (lines > 0)
        {
            commands.add(sky.texture(), 0, line, view.getDrawnWidth(), lines)
                    .position(0, (float) line)
                    .alpha(MEAN)
                    .layer(StagePicture.LAYER_BACKGROUND)
                    .raster(sky.indexMap(), skyPalette);
        }
    }

    /**
     * Draw the waves: pictures fixed to the map, from {@code surface - 8} (copper.md, "Water").
     * 
     * @param commands The buffer.
     * @param left The left of the drawing, the view and its guard columns, in pixels of the map.
     * @param line The line of the view of the top of the waves.
     */
    void renderWaves(CommandBuffer commands, int left, int line)
    {
        if (line >= view.getHeight() || line + StagePicture.WAVE_HEIGHT <= 0)
        {
            return;
        }
        final int picture = water.getCounter() / WaterLevel.WAVE_SPEED / steps % StagePicture.WAVE_PICTURES;
        final float alpha = flicker ? 1.0F : MEAN;
        for (int x = -Math.floorMod(left, StagePicture.WAVE_WIDTH);
             x < view.getDrawnWidth();
             x += StagePicture.WAVE_WIDTH)
        {
            commands.add(waves.texture(),
                         0,
                         picture * StagePicture.WAVE_HEIGHT,
                         StagePicture.WAVE_WIDTH,
                         StagePicture.WAVE_HEIGHT)
                    .position((float) x, (float) line)
                    .alpha(alpha)
                    .layer(StagePicture.LAYER_WAVES)
                    .raster(waves.indexMap(), palette);
        }
    }

    /**
     * Draw the bubbles of the surface, if any.
     * 
     * @param commands The buffer.
     * @param left The left of the drawing, the view and its guard columns, in pixels of the map.
     * @param line The line of the view of the top of the waves.
     */
    void renderBubbles(CommandBuffer commands, int left, int line)
    {
        if (bubbles != null)
        {
            bubbles.render(commands,
                           bubblePictures,
                           palette,
                           left,
                           line,
                           view.getDrawnWidth(),
                           view.getHeight());
        }
    }
}
