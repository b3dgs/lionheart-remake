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
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.menu.MenuPage.Look;

/**
 * The drawing of a page of the menu: the frame, the crown or the logo, the hero of the continue, the texts, in the
 * colours of the original palettes (menu.md, "Display and palettes") through the {@link MenuFade}. The bitmap of the
 * original is centred in the frame ({@link MenuFrame}). In the frame of the menu in high resolution it is drawn at its
 * own pixels: the frame and the crown doubled as the original does, every pixel twice across and every line twice, the
 * logo as it is, the hero at 2 x 2 per sprite pixel, the texts in the large font of 22 lines. In the fallback it is
 * drawn at half its size, the texts in the font of 11 lines of the loading pictures, which has the glyphs of the large
 * font at half their size, accents included.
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
    /** Key of the large font of the original, drawn at its own pixels. */
    private static final ResourceKey FONT_LARGE = new ResourceKey("panel/fonts/font-large.fnt");
    /** Key of the large font at half its size, drawn with the bitmap at half its size. */
    private static final ResourceKey FONT_HALF = new ResourceKey("panel/fonts/font-loading.fnt");
    /** Folder of the pictures. */
    private static final String FOLDER = "menu/";
    /** Extension of the pictures. */
    private static final String PNG = ".png";
    /** The alpha of an opaque colour. */
    private static final int OPAQUE = 0xFF000000;

    /** The cache of the images. */
    private final ImageCache cache;
    /** The texture store. */
    private final TextureStore textures;
    /** The sheets of the font. */
    private final SheetGroup group;
    /** The font. */
    private final BitmapFont glyphs;
    /** The style of the texts. */
    private final TextStyle textStyle = createTextStyle();
    /** The frame drawn in. */
    private final MenuFrame place;
    /** The pictures loaded, by name. */
    private final Map<String, MenuImage> images = new HashMap<>();

    /**
     * Create the style of the texts of a menu, in their layer.
     * 
     * @return The style, its tint to set for each text.
     */
    static TextStyle createTextStyle()
    {
        return new TextStyle().layer(LAYER_TEXT);
    }

    /**
     * Load the font of the frame; the pictures are loaded when first drawn.
     * 
     * @param resources The resources of the game.
     * @param textures The texture store.
     * @param place The frame drawn in.
     */
    public MenuScreen(Resources resources, TextureStore textures, MenuFrame place)
    {
        super();

        this.textures = textures;
        this.place = place;
        cache = new ImageCache(resources, textures);
        group = new SheetGroup(cache);
        glyphs = new FontLoader(resources).load(group, place.full() ? FONT_LARGE : FONT_HALF);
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
     * Get the frame drawn in.
     * 
     * @return The frame.
     */
    public MenuFrame getFrame()
    {
        return place;
    }

    /**
     * Get the horizontal place of a text centred on the middle of the bitmap.
     * 
     * @param text The text.
     * @return The left of the text, bitmap pixels.
     */
    public int getCenteredX(String text)
    {
        final int width = getWidth(text);
        return MenuLayout.CENTER_X - (place.full() ? width / MenuFrame.FACTOR : width);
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
                                                           place.height()));
    }

    /**
     * Draw a page.
     * 
     * @param frame The frame to draw in.
     * @param page The page.
     * @param fade The fade of the screen.
     * @param hero The picture of the hero to draw, from 0 to 6, {@code -1} for none.
     */
    public void render(CommandBuffer frame, MenuPage page, MenuFade fade, int hero)
    {
        if (fade.getState() == MenuFade.State.BLACK)
        {
            return;
        }
        final boolean title = page.getLook() == Look.TITLE;
        picture(frame,
                fade,
                title ? "background-title" : "background",
                MenuLayout.BACKGROUND_X,
                MenuLayout.BACKGROUND_Y,
                LAYER_BACKGROUND);
        if (title)
        {
            image("title").render(frame,
                                  fade,
                                  place.getPictureX(MenuLayout.TITLE_X),
                                  place.getPictureY(MenuLayout.TITLE_Y),
                                  place.getHighScale(),
                                  LAYER_PICTURE);
        }
        else
        {
            picture(frame, fade, "emblem", MenuLayout.EMBLEM_X, MenuLayout.EMBLEM_Y, LAYER_PICTURE);
        }
        if (hero >= 0)
        {
            picture(frame, fade, "hero-" + hero, MenuLayout.HERO_X, MenuLayout.HERO_Y, LAYER_PICTURE + 1);
        }
        renderTexts(frame, page, fade);
    }

    /**
     * Draw a picture of the low resolution: the frame, the crown or the hero.
     * 
     * @param frame The frame to draw in.
     * @param fade The fade of the screen.
     * @param name The name of the picture.
     * @param x The horizontal place, bitmap pixels.
     * @param y The vertical place, bitmap pixels.
     * @param layer The layer.
     */
    private void picture(CommandBuffer frame, MenuFade fade, String name, int x, int y, int layer)
    {
        image(name).render(frame, fade, place.getPictureX(x), place.getPictureY(y), place.getLowScale(), layer);
    }

    /**
     * Draw the texts of a page.
     * 
     * @param frame The frame to draw in.
     * @param page The page.
     * @param fade The fade of the screen.
     */
    private void renderTexts(CommandBuffer frame, MenuPage page, MenuFade fade)
    {
        final String heading = page.getHeading();
        if (heading != null)
        {
            centered(frame, heading, MenuLayout.HEADING_Y, WHITE, fade);
        }
        for (final MenuPage.Text text : page.getTexts())
        {
            centered(frame, text.text().get(), text.y(), getColor(text.color()), fade);
        }
        for (int i = 0; i < page.getRows().size(); i++)
        {
            final MenuRow row = page.getRows().get(i);
            final int color = i == page.getCursor() && row.isChoice() ? WHITE : GREY;
            final String value = row.getValue();
            if (row.getX() != MenuRow.CENTERED)
            {
                text(frame, row.getLabel(), row.getX(), row.getY(), color, fade);
            }
            else if (value == null)
            {
                centered(frame, row.getLabel(), row.getY(), color, fade);
            }
            else
            {
                text(frame, row.getLabel(), page.getLabelX(), row.getY(), color, fade);
            }
            if (value != null)
            {
                text(frame, value, page.getValueX(), row.getY(), BLUE, fade);
            }
        }
    }

    /**
     * Draw a text centred on the middle of the bitmap.
     * 
     * @param frame The frame to draw in.
     * @param text The text.
     * @param y The vertical place, bitmap pixels.
     * @param color The colour, {@code 0xRRGGBB}.
     * @param fade The fade of the screen.
     */
    private void centered(CommandBuffer frame, String text, int y, int color, MenuFade fade)
    {
        text(frame, text, getCenteredX(text), y, color, fade);
    }

    /**
     * Draw a text.
     * 
     * @param frame The frame to draw in.
     * @param text The text.
     * @param x The horizontal place, bitmap pixels.
     * @param y The vertical place, bitmap pixels.
     * @param color The colour, {@code 0xRRGGBB}.
     * @param fade The fade of the screen.
     */
    private void text(CommandBuffer frame, String text, int x, int y, int color, MenuFade fade)
    {
        glyphs.draw(frame,
                    text,
                    place.getTextX(x),
                    place.getTextY(y),
                    textStyle.tint(OPAQUE | fade.getColor(color)));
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
