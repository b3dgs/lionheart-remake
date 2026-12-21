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
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextAlign;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * A loading picture of a world, with its story text and "Push button", drawn with the fades of a {@link LoadingFade}
 * (hud-text.md, "Loading pictures"): the picture is 320 x 169 at line 17 of a window of 320 x 240, the story at lines
 * 190, 202 and 214, "Push button" at (120, 230). The window is centred on the frame; a frame smaller than it cuts
 * it, except that the window is raised to keep "Push button" whole. Each line of the story is centred in the width of
 * the window by the width of the font.
 * The colours of the picture are replaced at each step through a palette, as the copper does. Call {@link #close()} at
 * the end.
 */
public final class LoadingPicture implements AutoCloseable
{
    /** Layer of the picture. */
    public static final int LAYER = 60;
    /** Width of the window of the original. */
    public static final int WINDOW_WIDTH = 320;
    /** Height of the window of the original. */
    public static final int WINDOW_HEIGHT = 240;
    /** Line of the picture. */
    public static final int PICTURE_Y = 17;
    /** Line of the first line of the story. */
    public static final int STORY_Y = 190;
    /** Distance between the lines of the story. */
    public static final int STORY_STEP = 12;
    /** Line of "Push button". */
    public static final int PUSH_Y = 230;
    /** Key of the text of the button. */
    public static final String PUSH = "loading.push";
    /** Start of the key of the story of a world. */
    public static final String STORY = "story.world.";
    /** White, the colour of "Push button" while it shows. */
    public static final int WHITE = 0xFFFFFFFF;
    /** Opaque. */
    private static final int OPAQUE = 0xFF000000;
    /** Place of the alpha in a pixel. */
    private static final int ALPHA = 24;
    /** Mask of the colour. */
    private static final int RGB = 0x00FFFFFF;
    /** Key of the font of the texts. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-loading.fnt");

    /** The textures. */
    private final TextureStore textures;
    /** The sheets of the font. */
    private final SheetGroup group;
    /** The font. */
    private final BitmapFont bitmapFont;
    /** The story, lines. */
    private final String[] storyLines;
    /** The button. */
    private final String pushText;
    /** The colours of the picture. */
    private final int[] colors;
    /** The table of the palette, the same colours on each line. */
    private final int[] table;
    /** The texture. */
    private final int texture;
    /** The index map. */
    private final int indexMap;
    /** The palette. */
    private final int palette;
    /** Width of the picture. */
    private final int width;
    /** Height of the picture. */
    private final int height;
    /** Lines of the palette. */
    private final int lines;

    /**
     * Load the picture, the font and the texts.
     * 
     * @param picture The key of the picture, 32 colours at most.
     * @param world The world, for its story.
     * @param frameHeight The height of the frame, the palette has this many lines.
     * @param cache The cache of the pictures.
     * @param textures The textures of the renderer.
     * @param resources The resources of the game.
     * @param strings The texts: {@value #PUSH} and the story of the world if it has one.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public LoadingPicture(ResourceKey picture,
                          int world,
                          int frameHeight,
                          ImageCache cache,
                          TextureStore textures,
                          Resources resources,
                          StringTable strings)
    {
        super();

        this.textures = textures;
        lines = frameHeight;
        final Image image = cache.load(picture);
        width = image.getWidth();
        height = image.getHeight();
        final int[] pixels = image.copyToBuffer().copyPixels();
        image.release();
        final List<Integer> found = new ArrayList<>();
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            if (pixels[i] >>> ALPHA != 0)
            {
                final Integer rgb = Integer.valueOf(pixels[i] & RGB);
                int index = found.indexOf(rgb);
                if (index < 0)
                {
                    index = found.size();
                    found.add(rgb);
                }
                slots[i] = (byte) (index + 1);
            }
        }
        colors = found.stream().mapToInt(Integer::intValue).toArray();
        table = new int[lines * Math.max(1, colors.length)];
        texture = textures.create(width, height, pixels);
        indexMap = textures.createIndexMap(0, 0, width, height, Math.max(1, colors.length), slots);
        palette = textures.createLinePalette(Math.max(1, colors.length), lines, table);
        group = new SheetGroup(cache);
        bitmapFont = new FontLoader(resources).load(group, FONT);
        bitmapFont.setLayer(LAYER + 1);
        final String key = STORY + world;
        storyLines = strings.has(key) ? strings.get(key).split("\n") : new String[0];
        pushText = strings.get(PUSH);
    }

    /**
     * Draw the picture and the texts at this step of the fade.
     * 
     * @param frame The frame.
     * @param fade The fade.
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    public void render(CommandBuffer frame, LoadingFade fade, int frameWidth, int frameHeight)
    {
        final int left = (frameWidth - WINDOW_WIDTH) / 2;
        final int top = windowTop(frameHeight, bitmapFont.getLineHeight());
        final int count = Math.max(1, colors.length);
        for (int c = 0; c < colors.length; c++)
        {
            final int rgb = fade.getPictureColor(colors[c]);
            for (int line = 0; line < lines; line++)
            {
                table[line * count + c] = rgb;
            }
        }
        textures.update(palette);
        final int pictureTop = top + PICTURE_Y;
        frame.add(texture, 0, 0, width, height)
             .pivot(0, 0)
             .position((float) left, (float) pictureTop)
             .layer(LAYER)
             .raster(indexMap, palette);
        final int tint = OPAQUE | fade.getTextColor();
        for (int i = 0; i < storyLines.length; i++)
        {
            final double y = (double) top + STORY_Y + i * STORY_STEP;
            final int x = left + centred(bitmapFont.getWidth(storyLines[i], 1));
            bitmapFont.draw(frame, storyLines[i], x, y, TextAlign.LEFT, 1, tint);
        }
        if (fade.isPushVisible())
        {
            final double x = (double) left + getPushX();
            bitmapFont.draw(frame, pushText, x, (double) top + PUSH_Y, TextAlign.LEFT, 1, WHITE);
        }
    }

    /**
     * Get the left of a line of the window, centred in its width.
     * 
     * @param textWidth The width of the line in pixels.
     * @return The left of the line in the window, 0 for a line as wide as the window or wider.
     */
    public static int centred(int textWidth)
    {
        return Math.max(0, (WINDOW_WIDTH - textWidth) / 2);
    }

    /**
     * Get the left of "Push button" in the window: centred by its own width in the language of the strings, as the
     * lines of the story are ({@link #centred(int)}).
     * 
     * @return The column of the window.
     */
    public int getPushX()
    {
        return centred(getPushWidth());
    }

    /**
     * Get the width of "Push button" in the language of the strings.
     * 
     * @return The width, pixels.
     */
    public int getPushWidth()
    {
        return bitmapFont.getWidth(pushText, 1);
    }

    /**
     * Get the top of the window in the frame: centred, raised when the frame is too short to show the whole of "Push
     * button" (its line at {@value #PUSH_Y} and the height of the font).
     * 
     * @param frameHeight The height of the frame.
     * @param lineHeight The height of a line of the font.
     * @return The top of the window, negative when it is raised.
     */
    public static int windowTop(int frameHeight, int lineHeight)
    {
        return Math.min((frameHeight - WINDOW_HEIGHT) / 2, frameHeight - PUSH_Y - lineHeight);
    }

    /**
     * Get the colours of the picture, in the order of their slots.
     * 
     * @return The colours, {@code 0xRRGGBB}.
     */
    public int[] getColors()
    {
        return Arrays.copyOf(colors, colors.length);
    }

    @Override
    public void close()
    {
        textures.release(palette);
        textures.release(indexMap);
        textures.release(texture);
        group.release();
    }
}
