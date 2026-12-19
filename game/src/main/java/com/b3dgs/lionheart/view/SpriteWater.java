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

import com.b3dgs.lionengine.graphics.LinePalette;
import com.b3dgs.lionengine.graphics.LineProgram;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.RasterPalette;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The colours of a sprite that is not part of the playfield of the tiles, the hero, by line of the frame: its own
 * colours above the water, the same changed by the fade of the water under it (copper.md, "Water", "Colours under the
 * surface": "The 15 others and those of the hero are the ones of the stage changed by the fade"). The row 0 of the
 * palette keeps the colours of the sprite, the row {@value #UNDER} holds them faded. One by view: call
 * {@link #update(int)} in the drawing of the view, then draw the sprite with {@link #getPalette()}.
 */
public final class SpriteWater implements AutoCloseable
{
    /** Row of the palette of the colours under the water. */
    public static final int UNDER = 1;

    /** The colours by line of the frame. */
    private final LinePalette palette;
    /** The row of each line of the frame. */
    private final LineProgram program;

    /**
     * Create the colours of a sprite in the water.
     * 
     * @param palette The line palette, its row {@value #UNDER} the colours under the water; closed by {@link #close()}.
     */
    public SpriteWater(LinePalette palette)
    {
        super();

        this.palette = palette;
        program = new LineProgram(palette.getLineCount());
    }

    /**
     * Create the colours of a sprite in the water.
     * 
     * @param textures The texture store of the renderer.
     * @param colors The colours of the sprite, all different, {@code 0xRRGGBB}.
     * @param fade The fade of the water, a word ({@link com.b3dgs.lionheart.theme.ThemeWater#fade()}).
     * @param lines The height of the logical frame.
     * @return The colours, closed by the caller.
     */
    public static SpriteWater create(TextureStore textures, int[] colors, int fade, int lines)
    {
        return new SpriteWater(new LinePalette(textures, getPalette(colors, fade), lines));
    }

    /**
     * Get the palette of colours of a sprite in the water: the row 0 its colours, the row {@value #UNDER} the same
     * changed by the fade of the water ({@link ThemeColor#fade(int, int)}).
     * 
     * @param colors The colours of the sprite, all different, {@code 0xRRGGBB}.
     * @param fade The fade of the water, a word.
     * @return The palette.
     */
    public static RasterPalette getPalette(int[] colors, int fade)
    {
        final PixelBuffer pixels = new PixelBuffer(colors.length, UNDER + 1);
        for (int i = 0; i < colors.length; i++)
        {
            pixels.setPixel(i, 0, ThemeColor.OPAQUE | colors[i]);
            pixels.setPixel(i, UNDER, ThemeColor.OPAQUE | ThemeColor.fade(colors[i], fade));
        }
        return RasterPalette.of(pixels);
    }

    /**
     * Give the colours of the water to the lines from a line of the frame down.
     * 
     * @param line The first line of the frame under the water; the line count of the frame or more for none.
     */
    public void update(int line)
    {
        program.clear();
        if (line < program.getLineCount())
        {
            program.split(Math.max(0, line), UNDER);
        }
        palette.resolve(program);
    }

    /**
     * Get the line palette.
     * 
     * @return The line palette.
     */
    public LinePalette getPalette()
    {
        return palette;
    }

    @Override
    public void close()
    {
        palette.close();
    }
}
