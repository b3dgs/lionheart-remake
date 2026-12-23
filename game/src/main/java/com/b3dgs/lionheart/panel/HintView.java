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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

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
 * Draws a hint of the stage over the play: its lines centred in the lower part of the view, white in the font of the
 * loading pictures, on a dark band as wide as the longest one, so that they are read on any background
 * (docs/remake/training.md). A text with a line wider than the view is cut again
 * between its words. Call {@link #close()} at the end of
 * the scene.
 */
public final class HintView implements AutoCloseable
{
    /** Layer of the band, under the panel and over the world. */
    public static final int LAYER = PanelView.LAYER - 2;
    /** Pixels kept between the band and each side of the view. */
    public static final int MARGIN = 6;
    /** Pixels between the band and the bottom of the view. */
    public static final int BOTTOM = 8;
    /** Pixels between the sides of the band and the longest line. */
    public static final int PADDING_X = 6;
    /** Pixels between the top or the bottom of the band and the lines. */
    public static final int PADDING_Y = 4;
    /** Colour of the band: black, three quarters opaque. */
    static final int BAND = 0xC0000000;
    /** What separates two words of a text: a space or the end of a line. */
    private static final Pattern WORDS = Pattern.compile("[ \\n]");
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
    /** The text whose lines are kept, {@code null} before the first. */
    private String text;
    /** The width the lines are kept for. */
    private int width;
    /** The lines kept. */
    private List<String> lines = List.of();

    /**
     * Load the font and create the band.
     * 
     * @param cache The cache of the pictures.
     * @param resources The resources of the game.
     * @param textures The textures of the renderer.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public HintView(ImageCache cache, Resources resources, TextureStore textures)
    {
        super();

        this.textures = textures;
        group = new SheetGroup(cache);
        bitmapFont = new FontLoader(resources).load(group, FONT);
        bandTexture = textures.create(1, 1, new int[]
        {
            BAND
        });
    }

    /**
     * Get the width the lines of a hint have in a view.
     * 
     * @param viewWidth The width of the view, pixels.
     * @return The most pixels of a line.
     */
    public static int getLineWidth(int viewWidth)
    {
        return viewWidth - 2 * (MARGIN + PADDING_X);
    }

    /**
     * Get the lines of a text in a view: its own lines when they all fit, else its words from the first to the last,
     * as many as fit in each line. A word wider than the view alone stays whole.
     * 
     * @param hint The text, its lines separated by a line feed.
     * @param viewWidth The width of the view, pixels.
     * @return The lines.
     */
    public List<String> getLines(String hint, int viewWidth)
    {
        if (!hint.equals(text) || viewWidth != width)
        {
            final int most = getLineWidth(viewWidth);
            final List<String> own = List.of(hint.split("\n"));
            lines = own.stream().allMatch(line -> bitmapFont.getWidth(line, 1) <= most) ? own : cut(hint, most);
            text = hint;
            width = viewWidth;
        }
        return lines;
    }

    /**
     * Cut a text between its words.
     * 
     * @param hint The text.
     * @param most The most pixels of a line.
     * @return The lines.
     */
    private List<String> cut(String hint, int most)
    {
        final List<String> cut = new ArrayList<>();
        String line = "";
        for (final String word : WORDS.split(hint))
        {
            final String longer = line.isEmpty() ? word : line + ' ' + word;
            if (!line.isEmpty() && bitmapFont.getWidth(longer, 1) > most)
            {
                cut.add(line);
                line = word;
            }
            else
            {
                line = longer;
            }
        }
        cut.add(line);
        return List.copyOf(cut);
    }

    /**
     * Draw a hint in a view.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param hint The text, its lines separated by a line feed.
     * @param view The place of the view in the frame.
     */
    public void render(CommandBuffer frame, String hint, Viewport view)
    {
        final int height = getLines(hint, view.width()).size() * bitmapFont.getLineHeight();
        render(frame, hint, view, view.y() + view.height() - BOTTOM - PADDING_Y - height);
    }

    /**
     * Draw a text in the middle of a view: the end of a speedrun (docs/remake/speedrun.md).
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param message The text, its lines separated by a line feed.
     * @param view The place of the view in the frame.
     */
    public void renderMiddle(CommandBuffer frame, String message, Viewport view)
    {
        final int height = getLines(message, view.width()).size() * bitmapFont.getLineHeight();
        render(frame, message, view, view.y() + (view.height() - height) / 2);
    }

    /**
     * Draw a text in a view, on its band.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param hint The text, its lines separated by a line feed.
     * @param view The place of the view in the frame.
     * @param top The top of the first line, pixels of the frame.
     */
    private void render(CommandBuffer frame, String hint, Viewport view, int top)
    {
        final List<String> shown = getLines(hint, view.width());
        int widest = 0;
        for (final String line : shown)
        {
            widest = Math.max(widest, bitmapFont.getWidth(line, 1));
        }
        final int height = shown.size() * bitmapFont.getLineHeight();
        final int left = view.x() + (view.width() - widest) / 2 - PADDING_X;
        final int bandTop = top - PADDING_Y;
        final int bandWidth = widest + 2 * PADDING_X;
        final int bandHeight = height + 2 * PADDING_Y;
        frame.add(bandTexture, 0, 0, 1, 1)
             .pivot(0, 0)
             .position((float) left, (float) bandTop)
             .scale((float) bandWidth, (float) bandHeight)
             .layer(LAYER);
        for (int i = 0; i < shown.size(); i++)
        {
            final String line = shown.get(i);
            final int x = view.x() + (view.width() - bitmapFont.getWidth(line, 1)) / 2;
            bitmapFont.draw(frame, line, x, (double) top + i * bitmapFont.getLineHeight(), textStyle);
        }
    }

    @Override
    public void close()
    {
        textures.release(bandTexture);
        group.release();
    }
}
