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
package com.b3dgs.lionheart.menu;

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextAlign;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.menu.MenuPage.Look;

/**
 * The drawing of a page of the menu: the frame, the crown or the logo, the hero of the continue, the texts, in the
 * colours of the original palettes (menu.md, "Display and palettes") through the {@link MenuFade}. The bitmap of the
 * original is drawn at half its size, centred in the frame ({@link MenuLayout}). The texts use the font of 11 lines of
 * the loading pictures, which has the glyphs of the large font of the original at half their size, accents included.
 */
public final class MenuScreen implements AutoCloseable
{
    /** Layer of the frame picture. */
    public static final int LAYER_BACKGROUND = 80;
    /** Layer of the crown, the logo and the hero. */
    public static final int LAYER_PICTURE = 81;
    /** Layer of the texts. */
    public static final int LAYER_TEXT = 82;
    /** Colour 1 of the palettes, white. */
    public static final int WHITE = 0xFFFFFF;
    /** Colour 8 of the palettes, grey. */
    public static final int GREY = 0x888888;
    /** Colour 9 of the palettes, light blue. */
    public static final int BLUE = 0xAACCEE;
    /** Index of the grey in the palettes. */
    public static final int COLOR_GREY = 8;
    /** Index of the light blue in the palettes. */
    public static final int COLOR_BLUE = 9;
    /** Key of the font. */
    private static final ResourceKey FONT = new ResourceKey("panel/fonts/font-loading.fnt");
    /** Folder of the pictures. */
    private static final String FOLDER = "menu/";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** The alpha of an opaque colour. */
    private static final int OPAQUE = 0xFF000000;
    /** Scale of the logo: its pixels are those of the high resolution. */
    private static final float HALF_SCALE = 0.5F;

    /** The cache of the images. */
    private final ImageCache cache;
    /** The texture store. */
    private final TextureStore textures;
    /** The sheets of the font. */
    private final SheetGroup group;
    /** The font. */
    private final BitmapFont glyphs;
    /** The height of the frame, pixels. */
    private final int lines;
    /** The pictures loaded, by name. */
    private final Map<String, MenuImage> images = new HashMap<>();

    /**
     * Load the font; the pictures are loaded when first drawn.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store.
     * @param lines The height of the frame, pixels.
     */
    public MenuScreen(Resources resources, TextureStore textures, int lines)
    {
        super();

        this.textures = textures;
        this.lines = lines;
        cache = new ImageCache(resources, textures);
        group = new SheetGroup(cache);
        glyphs = new FontLoader(resources).load(group, FONT);
        glyphs.setLayer(LAYER_TEXT);
    }

    /**
     * Get the width of a text as drawn.
     * 
     * @param text The text.
     * @return The width, pixels of the frame.
     */
    public int getWidth(String text)
    {
        return glyphs.getWidth(text, 1);
    }

    /**
     * Get a colour of the palettes.
     * 
     * @param index The index of the colour: 1 white, 8 grey, 9 light blue.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public static int getColor(int index)
    {
        return switch (index)
        {
            case COLOR_GREY -> GREY;
            case COLOR_BLUE -> BLUE;
            default -> WHITE;
        };
    }

    /**
     * Get a position of a picture in the frame.
     * 
     * @param origin The left or the top of the screen in the frame, pixels.
     * @param offset The offset in the bitmap of the high resolution.
     * @return The position, pixels of the frame.
     */
    private static float place(int origin, int offset)
    {
        final int position = origin + offset / MenuLayout.HALF;
        return (float) position;
    }

    /**
     * Get a picture, loaded the first time.
     * 
     * @param name The name of the picture in the folder {@code menu/}.
     * @return The picture.
     */
    private MenuImage image(String name)
    {
        return images.computeIfAbsent(name,
                                      key -> new MenuImage(new ResourceKey(FOLDER + key + PNG),
                                                           cache,
                                                           textures,
                                                           lines));
    }

    /**
     * Draw a page.
     * 
     * @param frame The frame to draw in.
     * @param width The width of the frame, pixels.
     * @param height The height of the frame, pixels.
     * @param page The page.
     * @param fade The fade of the screen.
     * @param hero The picture of the hero to draw, from 0 to 6, {@code -1} for none.
     */
    public void render(CommandBuffer frame, int width, int height, MenuPage page, MenuFade fade, int hero)
    {
        if (fade.getState() == MenuFade.State.BLACK)
        {
            return;
        }
        final int left = MenuLayout.getLeft(width);
        final int top = MenuLayout.getTop(height);
        final boolean title = page.getLook() == Look.TITLE;
        final float backgroundX = place(left, MenuLayout.BACKGROUND_X);
        final float backgroundY = place(top, MenuLayout.BACKGROUND_Y);
        image(title ? "background-title" : "background").render(frame,
                                                                fade,
                                                                backgroundX,
                                                                backgroundY,
                                                                1.0F,
                                                                LAYER_BACKGROUND);
        if (title)
        {
            image("title").render(frame,
                                  fade,
                                  place(left, MenuLayout.TITLE_X),
                                  place(top, MenuLayout.TITLE_Y),
                                  HALF_SCALE,
                                  LAYER_PICTURE);
        }
        else
        {
            image("emblem").render(frame,
                                   fade,
                                   place(left, MenuLayout.EMBLEM_X),
                                   place(top, MenuLayout.EMBLEM_Y),
                                   1.0F,
                                   LAYER_PICTURE);
        }
        if (hero >= 0)
        {
            image("hero-" + hero).render(frame,
                                         fade,
                                         place(left, MenuLayout.HERO_X),
                                         place(top, MenuLayout.HERO_Y),
                                         1.0F,
                                         LAYER_PICTURE + 1);
        }
        renderTexts(frame, left, top, page, fade);
    }

    /**
     * Draw the texts of a page.
     * 
     * @param frame The frame to draw in.
     * @param left The left of the bitmap in the frame.
     * @param top The top of the bitmap in the frame.
     * @param page The page.
     * @param fade The fade of the screen.
     */
    private void renderTexts(CommandBuffer frame, int left, int top, MenuPage page, MenuFade fade)
    {
        final String heading = page.getHeading();
        if (heading != null)
        {
            centered(frame, left, top, heading, MenuLayout.HEADING_Y, WHITE, fade);
        }
        for (final MenuPage.Text text : page.getTexts())
        {
            centered(frame, left, top, text.text().get(), text.y(), getColor(text.color()), fade);
        }
        for (int i = 0; i < page.getRows().size(); i++)
        {
            final MenuRow row = page.getRows().get(i);
            final int color = i == page.getCursor() && row.isChoice() ? WHITE : GREY;
            final String value = row.getValue();
            if (row.getX() != MenuRow.CENTERED)
            {
                text(frame, left, top, row.getLabel(), row.getX(), row.getY(), color, fade);
            }
            else if (value == null)
            {
                centered(frame, left, top, row.getLabel(), row.getY(), color, fade);
            }
            else
            {
                text(frame, left, top, row.getLabel(), page.getLabelX(), row.getY(), color, fade);
            }
            if (value != null)
            {
                text(frame, left, top, value, page.getValueX(), row.getY(), BLUE, fade);
            }
        }
    }

    /**
     * Draw a text centred on the middle of the bitmap.
     * 
     * @param frame The frame to draw in.
     * @param left The left of the bitmap in the frame.
     * @param top The top of the bitmap in the frame.
     * @param text The text.
     * @param y The vertical place, bitmap pixels.
     * @param color The colour, {@code 0xRRGGBB}.
     * @param fade The fade of the screen.
     */
    private void centered(CommandBuffer frame,
                          int left,
                          int top,
                          String text,
                          int y,
                          int color,
                          MenuFade fade)
    {
        text(frame, left, top, text, MenuLayout.CENTER_X - glyphs.getWidth(text, 1), y, color, fade);
    }

    /**
     * Draw a text.
     * 
     * @param frame The frame to draw in.
     * @param left The left of the bitmap in the frame.
     * @param top The top of the bitmap in the frame.
     * @param text The text.
     * @param x The horizontal place, bitmap pixels.
     * @param y The vertical place, bitmap pixels.
     * @param color The colour, {@code 0xRRGGBB}.
     * @param fade The fade of the screen.
     */
    private void text(CommandBuffer frame,
                      int left,
                      int top,
                      String text,
                      int x,
                      int y,
                      int color,
                      MenuFade fade)
    {
        glyphs.draw(frame,
                  text,
                  left + (double) x / MenuLayout.HALF,
                  top + (double) y / MenuLayout.HALF,
                  TextAlign.LEFT,
                  1,
                  OPAQUE | fade.getColor(color));
    }

    @Override
    public void close()
    {
        for (final MenuImage image : images.values())
        {
            image.close();
        }
        images.clear();
        group.release();
    }
}
