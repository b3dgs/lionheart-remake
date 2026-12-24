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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * What a {@link StagePicture} gives to the renderer: the textures, the index maps and the line palettes of the sky, the
 * tiles, the layers, the ground, the light and the waves. The constructor reads the pictures and computes their pixels
 * without the renderer, on any thread; {@link #make(TextureStore)} then gives one of them to the renderer, so that a
 * stage loaded during a play spreads them over its steps (docs/remake/passage.md, "Preload").
 */
public final class StageTextures
{
    /** Colours 1 to 3 of the pictures of the waves as converted: 164, 043, 021 (copper.md, "Surface"). */
    private static final int[] WAVE_SOURCES =
    {
        0x116644, 0x004433, 0x002211
    };
    /** No piece. */
    private static final int NONE = -1;

    /** The pieces not made yet, in their order, {@code null} once made. */
    private final List<ToIntFunction<TextureStore>> pieces = new ArrayList<>();
    /** The handles of the pieces made, by piece. */
    private final List<Integer> handles = new ArrayList<>();
    /** Colour of the sky by line of the frame. */
    private final int[] skyTable;
    /** Colours of the tiles by line of the frame. */
    private final int[] foregroundTable;
    /** Colours of the second playfield by line of the frame. */
    private final int[] backgroundTable;
    /** Colours of the light by line of the frame. */
    private final int[] lightTable;
    /** The sky. */
    private final Part sky;
    /** Palette of the sky. */
    private final int skyPalette;
    /** Palette of the tiles. */
    private final int foregroundPalette;
    /** Palette of the second playfield. */
    private final int backgroundPalette;
    /** The tileset. */
    private final Part tiles;
    /** The layers. */
    private final Part[] layers;
    /** The ground, {@code null} if none. */
    private final Part ground;
    /** The light, {@code null} if none. */
    private final Part light;
    /** Palette of the light. */
    private final int lightPalette;
    /** The waves, {@code null} without water. */
    private final Part waves;
    /** Palette of the waves. */
    private final int wavesPalette;
    /** The pictures of a bubble, {@code null} without bubbles. */
    private final Part bubbles;

    /**
     * Read the pictures of a stage and compute what the renderer is given.
     * 
     * @param parts The theme.
     * @param folder The folder of the pictures of the theme, with its final {@code /}.
     * @param tileset The picture of the tileset.
     * @param registers The registers the tileset was drawn with.
     * @param drawn The size of the view with its guard columns.
     * @param frameHeight The height of the logical frame: the palettes are by line of the frame.
     * @param images Reads a picture.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    public StageTextures(ThemeParts parts,
                         String folder,
                         PixelBuffer tileset,
                         int[] registers,
                         ViewSize drawn,
                         int frameHeight,
                         Function<ResourceKey, PixelBuffer> images)
    {
        super();

        skyTable = new int[frameHeight];
        foregroundTable = new int[frameHeight * Copper.FOREGROUND_COLORS];
        backgroundTable = new int[frameHeight * Copper.BACKGROUND_COLORS];
        sky = addSky(drawn.width(), drawn.height());
        skyPalette = addPalette(1, frameHeight, skyTable);
        foregroundPalette = addPalette(Copper.FOREGROUND_COLORS, frameHeight, foregroundTable);
        backgroundPalette = addPalette(Copper.BACKGROUND_COLORS, frameHeight, backgroundTable);
        final int[] pixels = tileset.copyPixels();
        tiles = add(tileset.getWidth(),
                    tileset.getHeight(),
                    pixels,
                    PictureSlots.slotsOfRegisters(pixels, registers),
                    Copper.FOREGROUND_COLORS);
        layers = new Part[parts.layers() == null ? 0 : parts.layers().list().size()];
        for (int i = 0; i < layers.length; i++)
        {
            layers[i] = addLayer(parts.layers().list().get(i), folder, images);
        }
        ground = parts.ground() == null ? null
                                        : add(images.apply(new ResourceKey(folder + parts.ground().image())),
                                              parts.ground().colors(),
                                              Copper.BACKGROUND_COLORS);
        final ThemeLight source = parts.light();
        if (source == null)
        {
            light = null;
            lightTable = new int[0];
            lightPalette = NONE;
        }
        else
        {
            final int colors = source.sources().length;
            light = add(images.apply(new ResourceKey(source.image())), source.sources(), colors);
            lightTable = new int[frameHeight * colors];
            lightPalette = addPalette(colors, frameHeight, lightTable);
        }
        if (parts.water() == null)
        {
            waves = null;
            wavesPalette = NONE;
            bubbles = null;
        }
        else
        {
            final ThemeWater water = parts.water();
            final ResourceKey wavesFile = water.waves() == null ? StagePicture.WAVES_FILE
                                                                : new ResourceKey(water.waves());
            waves = add(images.apply(wavesFile), WAVE_SOURCES, ThemeWater.SURFACE_COLORS);
            wavesPalette = addPalette(ThemeWater.SURFACE_COLORS, frameHeight, getSurface(water, frameHeight));
            bubbles = water.bubbles() == null ? null
                                              : add(images.apply(new ResourceKey(water.bubbles().image())),
                                                    WAVE_SOURCES,
                                                    ThemeWater.SURFACE_COLORS);
        }
    }

    /**
     * Get the colours of the surface of the water on every line.
     * 
     * @param water The water of the theme.
     * @param lines The number of lines.
     * @return The table of the palette of the waves.
     */
    private static int[] getSurface(ThemeWater water, int lines)
    {
        final int[] surface = new int[lines * ThemeWater.SURFACE_COLORS];
        for (int i = 0; i < surface.length; i++)
        {
            surface[i] = water.surface()[i % ThemeWater.SURFACE_COLORS];
        }
        return surface;
    }

    /**
     * Add the texture of the sky: the size of the view, every pixel of the slot 1.
     * 
     * @param width The width of the view.
     * @param height The height of the view.
     * @return The texture and its index map.
     */
    private Part addSky(int width, int height)
    {
        final int[] white = new int[width * height];
        final byte[] ones = new byte[white.length];
        Arrays.fill(white, ThemeColor.OPAQUE | StagePicture.RGB);
        Arrays.fill(ones, (byte) 1);
        return add(width, height, white, ones, 1);
    }

    /**
     * Add a layer: its picture, or the texture of its plain colour.
     * 
     * @param layer The layer.
     * @param folder The folder of the pictures of the theme.
     * @param images Reads a picture.
     * @return The layer.
     */
    private Part addLayer(ThemeLayer layer, String folder, Function<ResourceKey, PixelBuffer> images)
    {
        final Part part;
        if (layer.image() == null)
        {
            part = add(1, 1, new int[]
            {
                ThemeColor.OPAQUE | layer.color()
            }, null, 0);
        }
        else
        {
            part = add(images.apply(new ResourceKey(folder + layer.image())),
                       layer.playfield() == ThemeLayer.BACKGROUND ? layer.keys() : null,
                       Copper.BACKGROUND_COLORS);
        }
        return part;
    }

    /**
     * Add a picture.
     * 
     * @param image The picture.
     * @param colors The colours of its indexes 1 and up, {@code 0xRRGGBB}, {@code null} to draw it as it is.
     * @param count The number of colours of the line palette it is drawn with.
     * @return The picture and its index map.
     */
    private Part add(PixelBuffer image, int[] colors, int count)
    {
        final int[] pixels = image.copyPixels();
        final byte[] slots = colors == null ? null : PictureSlots.slotsOfColors(pixels, colors);
        return add(image.getWidth(), image.getHeight(), pixels, slots, count);
    }

    /**
     * Add a texture and its index map.
     * 
     * @param width The width.
     * @param height The height.
     * @param pixels The pixels.
     * @param slots The slot of each pixel, {@code null} for no index map.
     * @param count The number of colours of the line palette it is drawn with.
     * @return The texture and its index map.
     */
    private Part add(int width, int height, int[] pixels, byte[] slots, int count)
    {
        final int indexMap = slots == null ? NONE
                                           : add(store -> store.createIndexMap(0, 0, width, height, count, slots));
        return new Part(add(store -> store.create(width, height, pixels)), indexMap, width, height);
    }

    /**
     * Add a line palette.
     * 
     * @param colors The number of its colours.
     * @param lines The number of its lines.
     * @param table Its table, kept by the renderer.
     * @return The piece.
     */
    private int addPalette(int colors, int lines, int[] table)
    {
        return add(store -> store.createLinePalette(colors, lines, table));
    }

    /**
     * Add a piece.
     * 
     * @param piece Gives it to the renderer.
     * @return Its number.
     */
    private int add(ToIntFunction<TextureStore> piece)
    {
        pieces.add(piece);
        return pieces.size() - 1;
    }

    /**
     * Give the next piece to the renderer: a texture, an index map or a line palette. Runtime thread only.
     * 
     * @param textures The texture store of the renderer.
     * @return {@code true} if a piece was given, {@code false} once all of them were before.
     */
    public boolean make(TextureStore textures)
    {
        final int next = handles.size();
        if (next == pieces.size())
        {
            return false;
        }
        handles.add(Integer.valueOf(pieces.get(next).applyAsInt(textures)));
        pieces.set(next, null);
        return true;
    }

    /**
     * Give every piece left to the renderer. Runtime thread only.
     * 
     * @param textures The texture store of the renderer.
     * @return This.
     */
    public StageTextures makeAll(TextureStore textures)
    {
        boolean made = true;
        while (made)
        {
            made = make(textures);
        }
        return this;
    }

    /**
     * Get the number of pieces.
     * 
     * @return The number, made or not.
     */
    public int getCount()
    {
        return pieces.size();
    }

    /**
     * Take the releases of the pieces made, one handle each: they are forgotten here. Runtime thread only.
     * 
     * @param textures The texture store they were given to.
     * @return The releases, to run on the runtime thread.
     */
    public List<Runnable> takeReleases(TextureStore textures)
    {
        final List<Runnable> releases = new ArrayList<>();
        for (final Integer handle : handles)
        {
            releases.add(() -> textures.release(handle.intValue()));
        }
        handles.clear();
        return releases;
    }

    /**
     * Get the handle of a piece.
     * 
     * @param piece The piece.
     * @return The handle, 0 for none.
     */
    private int getHandle(int piece)
    {
        return piece == NONE ? 0 : handles.get(piece).intValue();
    }

    /**
     * Get a picture given to the renderer.
     * 
     * @param part The picture, {@code null} for none.
     * @return The picture, {@code null} for none.
     */
    private IndexedPicture get(Part part)
    {
        return part == null ? null
                            : new IndexedPicture(getHandle(part.texture()),
                                                 getHandle(part.indexMap()),
                                                 part.width(),
                                                 part.height());
    }

    /**
     * Get the table of the sky.
     * 
     * @return The colour by line of the frame.
     */
    int[] getSkyTable()
    {
        return skyTable;
    }

    /**
     * Get the table of the tiles.
     * 
     * @return The colours by line of the frame.
     */
    int[] getForegroundTable()
    {
        return foregroundTable;
    }

    /**
     * Get the table of the second playfield.
     * 
     * @return The colours by line of the frame.
     */
    int[] getBackgroundTable()
    {
        return backgroundTable;
    }

    /**
     * Get the table of the light.
     * 
     * @return The colours by line of the frame, empty without light.
     */
    int[] getLightTable()
    {
        return lightTable;
    }

    /**
     * Get the sky.
     * 
     * @return The texture and its index map.
     */
    IndexedPicture getSky()
    {
        return get(sky);
    }

    /**
     * Get the palette of the sky.
     * 
     * @return The handle.
     */
    int getSkyPalette()
    {
        return getHandle(skyPalette);
    }

    /**
     * Get the palette of the tiles.
     * 
     * @return The handle.
     */
    int getForegroundPalette()
    {
        return getHandle(foregroundPalette);
    }

    /**
     * Get the palette of the second playfield.
     * 
     * @return The handle.
     */
    int getBackgroundPalette()
    {
        return getHandle(backgroundPalette);
    }

    /**
     * Get the tileset.
     * 
     * @return The texture and its index map.
     */
    IndexedPicture getTiles()
    {
        return get(tiles);
    }

    /**
     * Get the pictures of the layers of a theme, by layer; a plain colour is a picture of one pixel.
     * 
     * @return The pictures.
     */
    IndexedPicture[] getLayers()
    {
        final IndexedPicture[] pictures = new IndexedPicture[layers.length];
        for (int i = 0; i < pictures.length; i++)
        {
            pictures[i] = get(layers[i]);
        }
        return pictures;
    }

    /**
     * Get the ground.
     * 
     * @return The picture, {@code null} if none.
     */
    IndexedPicture getGround()
    {
        return get(ground);
    }

    /**
     * Get the light.
     * 
     * @return The picture, {@code null} if none.
     */
    IndexedPicture getLight()
    {
        return get(light);
    }

    /**
     * Get the palette of the light.
     * 
     * @return The handle, 0 if none.
     */
    int getLightPalette()
    {
        return getHandle(lightPalette);
    }

    /**
     * Get the waves.
     * 
     * @return The pictures, {@code null} without water.
     */
    IndexedPicture getWaves()
    {
        return get(waves);
    }

    /**
     * Get the pictures of a bubble, drawn with the palette of the waves.
     * 
     * @return The pictures, {@code null} without bubbles.
     */
    IndexedPicture getBubbles()
    {
        return get(bubbles);
    }

    /**
     * Get the palette of the waves.
     * 
     * @return The handle, 0 without water.
     */
    int getWavesPalette()
    {
        return getHandle(wavesPalette);
    }

    /**
     * A picture by the numbers of its pieces.
     * 
     * @param texture The piece of the texture.
     * @param indexMap The piece of the index map, {@link StageTextures#NONE} for none.
     * @param width The width.
     * @param height The height.
     */
    private record Part(int texture, int indexMap, int width, int height)
    {
        // Values only
    }
}
