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
package com.b3dgs.lionheart.cinematic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.TextAlign;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.view.OriginalScreen;

/**
 * The drawing of the shots of a cinematic in the frame: the screen of the original, 320 pixels wide, its raster line
 * {@link OriginalScreen#FRAME_TOP} on the first line of a frame of 240 lines, centred in the frame, black around
 * (decision 0003). Each picture is drawn with the index of each pixel ({@link PictureTable#indexOf(int)}) and the
 * colours of the shot, line by line.
 */
public final class CinematicDrawing implements AutoCloseable
{
    /** Layer of the drawing. */
    public static final int LAYER = 70;
    /** Width of the screen of the original. */
    public static final int WIDTH = 320;
    /** Height of the frame of the original screen. */
    public static final int HEIGHT = 240;
    /** Font of the large texts. */
    private static final ResourceKey LARGE = new ResourceKey("panel/fonts/font-large.fnt");
    /** Font of the small texts. */
    private static final ResourceKey SMALL = new ResourceKey("panel/fonts/font-loading.fnt");
    /** Shift of the alpha of a colour. */
    private static final int ALPHA = 24;
    /** Most alpha. */
    private static final int OPAQUE = 0xFF;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;

    /** The images of the pictures. */
    private final ImageCache cache;
    /** The textures. */
    private final TextureStore textures;
    /** The pictures. */
    private final PictureTable table;
    /** The group of the fonts. */
    private final SheetGroup group;
    /** The large font. */
    private final BitmapFont large;
    /** The small font. */
    private final BitmapFont small;
    /** The lines of the frame. */
    private final int lines;
    /** The colours of each line. */
    private final int[] colors;
    /** The line palette of the colours. */
    private final int palette;
    /** The line palettes of the plain colours, by colour. */
    private final Map<Integer, Integer> flats = new HashMap<>();
    /** The textures of the pictures, by name. */
    private final Map<String, PictureTextures> pictures = new HashMap<>();

    /**
     * Create the drawing.
     * 
     * @param resources The resources.
     * @param textures The textures of the renderer.
     * @param table The pictures.
     * @param frameHeight The lines of the frame.
     */
    public CinematicDrawing(Resources resources, TextureStore textures, PictureTable table, int frameHeight)
    {
        super();

        this.textures = textures;
        this.table = table;
        lines = frameHeight;
        cache = new ImageCache(resources, textures);
        group = new SheetGroup(cache);
        final FontLoader fonts = new FontLoader(resources);
        large = fonts.load(group, LARGE);
        small = fonts.load(group, SMALL);
        large.setLayer(LAYER);
        small.setLayer(LAYER);
        colors = new int[Palettes.COLORS * lines];
        palette = textures.createLinePalette(Palettes.COLORS, lines, colors);
    }

    /**
     * Get the textures of a picture, created the first time.
     * 
     * @param name The name of the picture.
     * @return The textures.
     */
    private PictureTextures get(String name)
    {
        return pictures.computeIfAbsent(name, key -> new PictureTextures(table.get(key), cache, textures));
    }

    /**
     * Get the line palette of a plain colour, created the first time.
     * 
     * @param rgb The colour, 0xRRGGBB.
     * @return The line palette, of one colour.
     */
    private int getFlat(int rgb)
    {
        return flats.computeIfAbsent(Integer.valueOf(rgb), key ->
        {
            final int[] table = new int[lines];
            Arrays.fill(table, key.intValue());
            return Integer.valueOf(textures.createLinePalette(1, lines, table));
        }).intValue();
    }

    /**
     * Draw a shot.
     * 
     * @param frame The frame.
     * @param shot The shot.
     * @param strings The texts of the player.
     * @param frameWidth The width of the frame.
     */
    public void render(CommandBuffer frame, Shot shot, StringTable strings, int frameWidth)
    {
        final int origin = (lines - HEIGHT) / 2 + shot.getTop() - OriginalScreen.FRAME_TOP;
        final int top = Math.max(0, origin);
        final int bottom = Math.min(lines, origin + shot.getLines());
        if (shot.getLines() > 0 && bottom > top)
        {
            for (int line = 0; line < lines; line++)
            {
                for (int c = 0; c < Palettes.COLORS; c++)
                {
                    colors[line * Palettes.COLORS + c] = Palettes.toRgb(shot.getColor(line - origin, c));
                }
            }
            textures.update(palette);
            frame.setViewport(new Viewport((frameWidth - WIDTH) / 2, top, WIDTH, bottom - top));
            final int dy = origin - top;
            for (final Item item : shot.getItems())
            {
                if (item instanceof final Draw draw)
                {
                    draw(frame, draw, dy);
                }
                else if (item instanceof final Text text)
                {
                    write(frame, text, strings, dy);
                }
            }
            frame.resetViewport();
        }
    }

    /**
     * Draw a picture.
     * 
     * @param frame The frame.
     * @param draw The picture.
     * @param dy The line of the frame of the screen minus that of the viewport.
     */
    private void draw(CommandBuffer frame, Draw draw, int dy)
    {
        if (draw.sw() <= 0 || draw.sh() <= 0 || draw.width() <= 0 || draw.height() <= 0)
        {
            return;
        }
        final PictureTextures picture = get(draw.picture());
        final int sx = draw.frame() * picture.getWidth() + draw.sx();
        final float scaleX = draw.width() / (float) draw.sw();
        final float scaleY = draw.height() / (float) draw.sh();
        final float x = draw.mirror() ? draw.x() + draw.width() : draw.x();
        frame.add(draw.zero() ? picture.getZeroTexture() : picture.getTexture(), sx, draw.sy(), draw.sw(), draw.sh())
             .pivot(0, 0)
             .position(x, (float) draw.y() + dy)
             .scale(draw.mirror() ? -scaleX : scaleX, scaleY)
             .layer(LAYER);
        if (draw.flat() == Draw.PICTURE)
        {
            frame.raster(picture.getIndexMap(draw.plane()), palette);
        }
        else
        {
            frame.raster(picture.getShapeMap(), getFlat(draw.flat())).alpha(draw.alpha());
        }
    }

    /**
     * Draw a text, line by line.
     * 
     * @param frame The frame.
     * @param text The text.
     * @param strings The texts of the player.
     * @param dy The line of the frame of the screen minus that of the viewport.
     */
    private void write(CommandBuffer frame, Text text, StringTable strings, int dy)
    {
        if (text.key().isEmpty() || !text.literal() && !strings.has(text.key()))
        {
            return;
        }
        final BitmapFont font = text.large() ? large : small;
        final int alpha = Math.round(text.alpha() * OPAQUE);
        final int tint = alpha << ALPHA | text.color() & RGB;
        final String[] rows = (text.literal() ? text.key() : strings.get(text.key())).split("\n");
        for (int i = 0; i < rows.length; i++)
        {
            font.draw(frame, rows[i], text.x(), (double) text.y() + i * text.line() + dy, TextAlign.LEFT, 1, tint);
        }
    }

    @Override
    public void close()
    {
        for (final PictureTextures picture : pictures.values())
        {
            picture.close();
        }
        pictures.clear();
        for (final Integer flat : flats.values())
        {
            textures.release(flat.intValue());
        }
        flats.clear();
        textures.release(palette);
        group.release();
    }

    /**
     * The textures of a picture: its colours, the same without colour 0, and the maps of its indexes.
     */
    private static final class PictureTextures implements AutoCloseable
    {
        /** The textures. */
        private final TextureStore textures;
        /** The width of a frame. */
        private final int width;
        /** The width of the image. */
        private final int imageWidth;
        /** The height of the image. */
        private final int height;
        /** The pixels of the image. */
        private final int[] pixels;
        /** The texture. */
        private final int texture;
        /** The index maps, by colour added: 0, 16. */
        private final Map<Integer, Integer> maps = new HashMap<>();
        /** The texture without colour 0, -1 before it is needed. */
        private int zeroTexture = -1;
        /** The index map of the shape, -1 before it is needed. */
        private int shapeMap = -1;

        /**
         * Create the textures.
         * 
         * @param picture The picture.
         * @param cache The images.
         * @param textures The textures.
         */
        PictureTextures(PictureTable.Picture picture, ImageCache cache, TextureStore textures)
        {
            super();

            this.textures = textures;
            final Image image = cache.load(picture.file());
            width = picture.width();
            imageWidth = image.getWidth();
            height = image.getHeight();
            pixels = image.copyToBuffer().copyPixels();
            texture = textures.create(imageWidth, height, pixels);
        }

        /**
         * Get the width of a frame.
         * 
         * @return The width.
         */
        int getWidth()
        {
            return width;
        }

        /**
         * Get the texture.
         * 
         * @return The texture.
         */
        int getTexture()
        {
            return texture;
        }

        /**
         * Get the texture without the pixels of colour 0.
         * 
         * @return The texture.
         */
        int getZeroTexture()
        {
            if (zeroTexture < 0)
            {
                final int[] copy = pixels.clone();
                for (int i = 0; i < copy.length; i++)
                {
                    if (copy[i] >>> ALPHA != 0 && PictureTable.indexOf(copy[i]) == 0)
                    {
                        copy[i] = 0;
                    }
                }
                zeroTexture = textures.create(imageWidth, height, copy);
            }
            return zeroTexture;
        }

        /**
         * Get the map of the indexes.
         * 
         * @param plane The colour added to each index.
         * @return The index map, of {@link Palettes#COLORS} colours.
         */
        int getIndexMap(int plane)
        {
            return maps.computeIfAbsent(Integer.valueOf(plane), key ->
            {
                final byte[] slots = new byte[pixels.length];
                for (int i = 0; i < pixels.length; i++)
                {
                    if (pixels[i] >>> ALPHA != 0)
                    {
                        slots[i] = (byte) Math.min(Palettes.COLORS, PictureTable.indexOf(pixels[i]) + key + 1);
                    }
                }
                return Integer.valueOf(textures.createIndexMap(0, 0, imageWidth, height, Palettes.COLORS, slots));
            }).intValue();
        }

        /**
         * Get the map of the shape: every pixel shown takes the single colour.
         * 
         * @return The index map, of one colour.
         */
        int getShapeMap()
        {
            if (shapeMap < 0)
            {
                final byte[] slots = new byte[pixels.length];
                for (int i = 0; i < pixels.length; i++)
                {
                    if (pixels[i] >>> ALPHA != 0)
                    {
                        slots[i] = 1;
                    }
                }
                shapeMap = textures.createIndexMap(0, 0, imageWidth, height, 1, slots);
            }
            return shapeMap;
        }

        @Override
        public void close()
        {
            for (final Integer map : maps.values())
            {
                textures.release(map.intValue());
            }
            maps.clear();
            if (shapeMap >= 0)
            {
                textures.release(shapeMap);
            }
            if (zeroTexture >= 0)
            {
                textures.release(zeroTexture);
            }
            textures.release(texture);
        }
    }
}
