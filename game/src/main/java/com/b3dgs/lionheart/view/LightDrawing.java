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
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeSky;

/**
 * The drawing of the light behind the playfields, with the colours of the sky shifted down
 * (docs/reference/specs/copper.md, "Moon").
 */
final class LightDrawing
{
    /** The light of the theme. */
    private final ThemeLight source;
    /** The sky of the theme. */
    private final ThemeSky sky;
    /** Picture of the light. */
    private final IndexedPicture picture;
    /** Line palette of the light. */
    private final int palette;
    /** Colours of the palette, by line of the frame. */
    private final int[] table;
    /** The view. */
    private final PlayerView view;
    /** The lines of the picture. */
    private final Copper copper;
    /** The store of the textures. */
    private final TextureStore textures;
    /** The height of the logical frame. */
    private final int frameHeight;

    /**
     * Create the drawing of the light.
     * 
     * @param parts The parts of the theme, with a light.
     * @param given What the renderer was given.
     * @param view The view of the player.
     * @param copper The lines of the picture.
     * @param textures The texture store of the renderer.
     */
    LightDrawing(ThemeParts parts, StageTextures given, PlayerView view, Copper copper, TextureStore textures)
    {
        super();

        source = parts.light();
        sky = parts.sky();
        picture = given.getLight();
        palette = given.getLightPalette();
        table = given.getLightTable();
        frameHeight = given.getSkyTable().length;
        this.view = view;
        this.copper = copper;
        this.textures = textures;
    }

    /**
     * Compute the colours of the light on its lines: those of the sky shifted down, the colour of the sky shown, the
     * mean in the modern mode (copper.md, "Moon"; camera-display.md, "Modern mode").
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param shown The sky shown, as {@link SkyAlternation#getShown}.
     */
    void fill(int frameLine, SkyColor shown)
    {
        final int line = source.line() + copper.getShiftY();
        final int colors = source.sources().length;
        final int entry = Copper.SKY_LINE - copper.getHorizon();
        for (int j = 0; j < picture.height(); j++)
        {
            final int row = frameLine + line + j;
            if (row >= 0 && row < frameHeight)
            {
                for (int k = 0; k < colors; k++)
                {
                    table[row * colors + k] = sky.color(entry + source.offsets()[k] + j, shown);
                }
            }
        }
    }

    /**
     * Slide the colours computed to those of the light of another theme, of the same picture at the same place,
     * computed for the same frame.
     * 
     * @param other The light of the other theme.
     * @param frameLine The line of the frame of the first line of the view.
     * @param part The part of the other theme, from 0 to 1.
     */
    void mix(LightDrawing other, int frameLine, double part)
    {
        final int colors = source.sources().length;
        final int first = Math.max(0, frameLine + source.line() + copper.getShiftY());
        final int last = Math.min(frameHeight, frameLine + source.line() + copper.getShiftY() + picture.height());
        ThemeColor.mix(table, other.table, first * colors, last * colors, part);
    }

    /**
     * Draw the light with the colours computed. It is fixed on the screen: at the same distance from the middle of the
     * view as in the view of the original (copper.md, "Position": the middle of the moon 45 pixels right of the
     * middle), whatever the camera and its limits; vertically it follows the sky.
     * 
     * @param commands The buffer.
     * @param opacity The opacity, 1 for the light of the only theme shown.
     */
    void render(CommandBuffer commands, float opacity)
    {
        textures.update(palette);
        final int line = source.line() + copper.getShiftY();
        final int x = getLightX(source, view.getWidth()) + view.getGuardLeft();
        commands.add(picture.texture(), 0, 0, picture.width(), picture.height())
                .position((float) x, (float) line)
                .alpha(opacity)
                .layer(StagePicture.LAYER_LIGHT)
                .raster(picture.indexMap(), palette);
    }

    /**
     * Get the column of the view of the left side of the light, fixed on the screen: its column in the picture of the
     * original, moved by half the columns the view adds to the original (copper.md, "Position").
     * 
     * @param light The light of the theme.
     * @param width The width of the view.
     * @return The column of the view.
     */
    static int getLightX(ThemeLight light, int width)
    {
        return light.x() + Math.floorDiv(width - PlayerView.ORIGINAL_WIDTH, 2);
    }
}
