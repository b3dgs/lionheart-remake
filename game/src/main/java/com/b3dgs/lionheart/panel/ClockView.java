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
package com.b3dgs.lionheart.panel;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Draws the clock of the speedrun over the play: a time in the middle of the top of the view, between the crystals and
 * the amulet of the panel, white in the font of the loading pictures on the dark band of the hints
 * (docs/remake/speedrun.md). Each digit has a place of the same width, so the clock does not move while it runs. Call
 * {@link #close()} at the end of the scene.
 */
public final class ClockView implements AutoCloseable
{
    /** Layer of the band, under the panel and over the world. */
    public static final int LAYER = PanelView.LAYER - 2;
    /** Pixels from the top of the view to the band, as the panel. */
    public static final int TOP = PanelLayout.TOP;
    /** Pixels from the top of the view to the band under a sword of the panel, in the middle of the top. */
    public static final int TOP_UNDER_SWORD = PanelLayout.SWORD_Y + PanelLayout.SWORD_SIZE;
    /** Width of the place of a digit, the widest of the font. */
    public static final int DIGIT_WIDTH = 8;
    /** Pixels between the sides of the band and the time. */
    public static final int PADDING_X = 4;
    /** Pixels between the top or the bottom of the band and the time. */
    public static final int PADDING_Y = 1;
    /** Lines of the letters of the font (hud-text.md, "Glyph table of the loading texts"). */
    public static final int LINES = 11;
    /** Key of the font. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-loading.fnt");

    /** The sheets of the font. */
    private final SheetGroup group;
    /** The font. */
    private final BitmapFont bitmapFont;
    /** The style of the texts. */
    private final TextStyle textStyle = new TextStyle().layer(LAYER + 1).tint(PanelView.WHITE);
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The texture of the band, one pixel. */
    private final int bandTexture;

    /**
     * Load the font and create the band.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param textures The textures of the renderer.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public ClockView(ImageCache cache, Resources resources, TextureStore textures)
    {
        super();

        this.textures = textures;
        group = new SheetGroup(cache);
        bitmapFont = new FontLoader(resources).load(group, FONT);
        bandTexture = textures.create(1, 1, new int[]
        {
            HintView.BAND
        });
    }

    /**
     * Get the width of the place of a character.
     * 
     * @param character The character.
     * @return The pixels, the same for each digit.
     */
    private int getPlace(char character)
    {
        return Character.isDigit(character) ? DIGIT_WIDTH : bitmapFont.getAdvance(character);
    }

    /**
     * Get the width of the band of a time.
     * 
     * @param time The time as the player reads it.
     * @return The pixels.
     */
    public int getWidth(String time)
    {
        int width = 2 * PADDING_X;
        for (int i = 0; i < time.length(); i++)
        {
            width += getPlace(time.charAt(i));
        }
        return width;
    }

    /**
     * Draw the clock in a view.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param time The time as the player reads it.
     * @param view The place of the view in the frame.
     * @param line The line of the clock below the top of the view: {@link #TOP}, or {@link #TOP_UNDER_SWORD} when the
     *            panel of the view shows the sword where the clock would be.
     */
    public void render(CommandBuffer frame, String time, Viewport view, int line)
    {
        final int width = getWidth(time);
        final int height = LINES + 2 * PADDING_Y;
        final int left = view.x() + (view.width() - width) / 2;
        final int top = view.y() + line;
        frame.add(bandTexture, 0, 0, 1, 1)
             .pivot(0, 0)
             .position((float) left, (float) top)
             .scale((float) width, (float) height)
             .layer(LAYER);
        int x = left + PADDING_X;
        for (int i = 0; i < time.length(); i++)
        {
            final char character = time.charAt(i);
            final int place = getPlace(character);
            final int margin = (place - bitmapFont.getAdvance(character)) / 2;
            bitmapFont.draw(frame,
                            String.valueOf(character),
                            (double) x + margin,
                            (double) top + PADDING_Y,
                            textStyle);
            x += place;
        }
    }

    @Override
    public void close()
    {
        textures.release(bandTexture);
        group.release();
    }
}
