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
import com.b3dgs.lionheart.theme.ThemeGroups;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeTint;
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
    /** First value of the print of a picture (FNV-1a, 64 bits). */
    private static final long PRINT_FIRST = 0xCBF2_9CE4_8422_2325L;
    /** Factor of the print of a picture (FNV-1a, 64 bits). */
    private static final long PRINT_FACTOR = 0x100_0000_01B3L;

    /** The pieces not made yet, in their order, {@code null} once made. */
    private final List<ToIntFunction<TextureStore>> pieces = new ArrayList<>();
    /** The handles of the pieces made, by piece. */
    private final List<Integer> handles = new ArrayList<>();
    /** Colour of the sky by line of the frame. */
    private final int[] skyTable;
    /** Colours of the tiles by line of the frame. */
    private final int[] foregroundTable;
    /** Colours of the objects by line of the frame, those of the tiles unless the theme tints them apart. */
    private final int[] objectsTable;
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
    /** Palette of the objects, the one of the tiles unless the theme tints them apart. */
    private final int objectsPalette;
    /** Palette of the second playfield. */
    private final int backgroundPalette;
    /** The tileset, {@code null} if none. */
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
    /** Colours of the waves by line of the frame, empty without water. */
    private final int[] wavesTable;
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
        this(parts, folder, tileset, registers, drawn, frameHeight, images, ThemeGroups.NONE);
    }

    /**
     * Read the pictures of a stage whose colours slide to or from another theme and compute what the renderer is given.
     * 
     * @param parts The theme.
     * @param folder The folder of the pictures of the theme, with its final {@code /}.
     * @param tileset The picture of the tileset, {@code null} for a theme that draws no tile itself.
     * @param registers The registers the tileset was drawn with.
     * @param drawn The size of the view with its guard columns.
     * @param frameHeight The height of the logical frame: the palettes are by line of the frame.
     * @param images Reads a picture.
     * @param others The tints of the other theme: the objects have their palette if it tints them apart.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a picture cannot be read.
     */
    public StageTextures(ThemeParts parts,
                         String folder,
                         PixelBuffer tileset,
                         int[] registers,
                         ViewSize drawn,
                         int frameHeight,
                         Function<ResourceKey, PixelBuffer> images,
                         ThemeGroups others)
    {
        super();

        final ThemeTint tint = parts.groups().background();
        skyTable = new int[frameHeight];
        foregroundTable = new int[frameHeight * Copper.FOREGROUND_COLORS];
        backgroundTable = new int[frameHeight * Copper.BACKGROUND_COLORS];
        sky = addSky(drawn.width(), drawn.height());
        skyPalette = addPalette(1, frameHeight, skyTable);
        foregroundPalette = addPalette(Copper.FOREGROUND_COLORS, frameHeight, foregroundTable);
        backgroundPalette = addPalette(Copper.BACKGROUND_COLORS, frameHeight, backgroundTable);
        objectsTable = createObjectsTable(parts.groups(), others);
        objectsPalette = addObjectsPalette(frameHeight);
        tiles = tileset == null ? null : addTiles(tileset, registers, parts.groups().foreground());
        layers = addLayers(parts, folder, images);
        ground = parts.ground() == null ? null
                                        : add(images.apply(new ResourceKey(folder + parts.ground().image())),
                                              parts.ground().keys(),
                                              Copper.BACKGROUND_COLORS,
                                              tint);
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
            light = add(images.apply(new ResourceKey(source.image())), source.sources(), colors, tint);
            lightTable = new int[frameHeight * colors];
            lightPalette = addPalette(colors, frameHeight, lightTable);
        }
        wavesTable = getSurface(parts.water(), frameHeight, tint);
        if (parts.water() == null)
        {
            waves = null;
            wavesPalette = NONE;
        }
        else
        {
            final ThemeWater water = parts.water();
            waves = add(images.apply(getWavesFile(water)), WAVE_SOURCES, ThemeWater.SURFACE_COLORS, tint);
            wavesPalette = addPalette(ThemeWater.SURFACE_COLORS, frameHeight, wavesTable);
        }
        bubbles = addBubbles(parts.water(), images, tint);
    }

    /**
     * Add the pictures of a bubble of the water.
     * 
     * @param water The water of the theme, {@code null} for none.
     * @param images Reads a picture.
     * @param tint The tint of the background.
     * @return The pictures, {@code null} without bubbles.
     */
    private Part addBubbles(ThemeWater water, Function<ResourceKey, PixelBuffer> images, ThemeTint tint)
    {
        if (water == null || water.bubbles() == null)
        {
            return null;
        }
        final PixelBuffer image = images.apply(new ResourceKey(water.bubbles().image()));
        return add(image, WAVE_SOURCES, ThemeWater.SURFACE_COLORS, tint);
    }

    /**
     * Get the pictures of the waves of a water.
     * 
     * @param water The water of the theme.
     * @return The key of the pictures.
     */
    private static ResourceKey getWavesFile(ThemeWater water)
    {
        return water.waves() == null ? StagePicture.WAVES_FILE : new ResourceKey(water.waves());
    }

    /**
     * Get the colours of the surface of the water on every line.
     * 
     * @param water The water of the theme, {@code null} for none.
     * @param lines The number of lines.
     * @param tint The tint of the background.
     * @return The table of the palette of the waves, empty without water.
     */
    private static int[] getSurface(ThemeWater water, int lines, ThemeTint tint)
    {
        final int[] surface = new int[water == null ? 0 : lines * ThemeWater.SURFACE_COLORS];
        for (int i = 0; i < surface.length; i++)
        {
            surface[i] = tint.apply(water.surface()[i % ThemeWater.SURFACE_COLORS]);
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
     * Create the table of the colours of the objects.
     * 
     * @param groups The tints of the theme.
     * @param others The tints of the other theme.
     * @return A table of its own if a theme tints the objects apart from the tiles, else the one of the tiles.
     */
    private int[] createObjectsTable(ThemeGroups groups, ThemeGroups others)
    {
        final boolean same = groups.enemies().equals(groups.foreground())
                             && others.enemies().equals(others.foreground());
        return same ? foregroundTable : new int[foregroundTable.length];
    }

    /**
     * Add the palette of the objects.
     * 
     * @param lines The height of the logical frame.
     * @return The palette of their own table, else the one of the tiles.
     */
    private int addObjectsPalette(int lines)
    {
        return objectsTable == foregroundTable ? foregroundPalette
                                               : addPalette(Copper.FOREGROUND_COLORS, lines, objectsTable);
    }

    /**
     * Add the tileset, its pixels of no register in the tint of the tiles.
     * 
     * @param tileset The picture of the tileset.
     * @param registers The registers the tileset was drawn with.
     * @param tint The tint of the tiles.
     * @return The texture and its index map.
     */
    private Part addTiles(PixelBuffer tileset, int[] registers, ThemeTint tint)
    {
        final int[] pixels = tileset.copyPixels();
        final byte[] slots = PictureSlots.slotsOfRegisters(pixels, registers);
        SheetTint.apply(pixels, slots, tint);
        return add(tileset.getWidth(), tileset.getHeight(), pixels, slots, Copper.FOREGROUND_COLORS);
    }

    /**
     * Add the layers of a theme.
     * 
     * @param parts The theme.
     * @param folder The folder of the pictures of the theme.
     * @param images Reads a picture.
     * @return The layers, empty if none.
     */
    private Part[] addLayers(ThemeParts parts, String folder, Function<ResourceKey, PixelBuffer> images)
    {
        final Part[] added = new Part[parts.layers() == null ? 0 : parts.layers().list().size()];
        for (int i = 0; i < added.length; i++)
        {
            added[i] = addLayer(parts.layers().list().get(i), folder, images, parts.groups().background());
        }
        return added;
    }

    /**
     * Add a layer: its picture, or the texture of its plain colour. The mount of the hero, on the playfield 0, takes no
     * tint.
     * 
     * @param layer The layer.
     * @param folder The folder of the pictures of the theme.
     * @param images Reads a picture.
     * @param tint The tint of the background.
     * @return The layer.
     */
    private Part addLayer(ThemeLayer layer,
                          String folder,
                          Function<ResourceKey, PixelBuffer> images,
                          ThemeTint tint)
    {
        final Part part;
        if (layer.image() == null)
        {
            part = add(1, 1, new int[]
            {
                ThemeColor.OPAQUE | tint.apply(layer.color())
            }, null, 0);
        }
        else
        {
            part = add(images.apply(new ResourceKey(folder + layer.image())),
                       layer.playfield() == ThemeLayer.BACKGROUND ? layer.keys() : null,
                       Copper.BACKGROUND_COLORS,
                       layer.playfield() == 0 ? ThemeTint.NONE : tint);
        }
        return part;
    }

    /**
     * Add a picture.
     * 
     * @param image The picture.
     * @param colors The colours of its indexes 1 and up, {@code 0xRRGGBB}, {@code null} to draw it as it is.
     * @param count The number of colours of the line palette it is drawn with.
     * @param tint The tint of its pixels drawn as they are.
     * @return The picture and its index map.
     */
    private Part add(PixelBuffer image, int[] colors, int count, ThemeTint tint)
    {
        final int[] pixels = image.copyPixels();
        final byte[] slots = colors == null ? null : PictureSlots.slotsOfColors(pixels, colors);
        SheetTint.apply(pixels, slots, tint);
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
        final long print = getPrint(width, height, pixels, slots);
        return new Part(add(store -> store.create(width, height, pixels)), indexMap, width, height, print);
    }

    /**
     * Get the print of what the renderer is given for a picture: two pictures of the same print have the same slots and
     * the same pixels without slot, so only the colours of their palettes can differ.
     * 
     * @param width The width.
     * @param height The height.
     * @param pixels The pixels.
     * @param slots The slot of each pixel, {@code null} for no index map.
     * @return The print.
     */
    private static long getPrint(int width, int height, int[] pixels, byte[] slots)
    {
        long print = (PRINT_FIRST ^ width) * PRINT_FACTOR;
        print = (print ^ height) * PRINT_FACTOR;
        for (int i = 0; i < pixels.length; i++)
        {
            print = (print ^ (slots == null || slots[i] == 0 ? pixels[i] : slots[i])) * PRINT_FACTOR;
        }
        return print;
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
     * Get the table of the objects.
     * 
     * @return The colours by line of the frame, the table of the tiles itself unless the theme tints them apart.
     */
    int[] getObjectsTable()
    {
        return objectsTable;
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
     * Get the palette of the objects.
     * 
     * @return The handle, the one of the tiles unless the theme tints them apart.
     */
    int getObjectsPalette()
    {
        return getHandle(objectsPalette);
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
     * @return The texture and its index map, {@code null} if none.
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
     * Get the table of the waves.
     * 
     * @return The {@value com.b3dgs.lionheart.theme.ThemeWater#SURFACE_COLORS} colours by line of the frame, the same
     *         on every line, empty without water.
     */
    int[] getWavesTable()
    {
        return wavesTable;
    }

    /**
     * Tell if the layers and the ground of another theme have the same pictures, but the colours of their palette.
     * 
     * @param other What the other theme gives to the renderer.
     * @return {@code true} if they have.
     */
    boolean hasSameScenery(StageTextures other)
    {
        boolean same = layers.length == other.layers.length && isSame(ground, other.ground);
        for (int i = 0; same && i < layers.length; i++)
        {
            same = isSame(layers[i], other.layers[i]);
        }
        return same;
    }

    /**
     * Tell if the light of another theme has the same picture, but the colours of its palette.
     * 
     * @param other What the other theme gives to the renderer.
     * @return {@code true} if it has, or if none has a light.
     */
    boolean hasSameLight(StageTextures other)
    {
        return isSame(light, other.light);
    }

    /**
     * Tell if two pictures are the same.
     * 
     * @param first The first one, {@code null} for none.
     * @param second The second one, {@code null} for none.
     * @return {@code true} if they are.
     */
    private static boolean isSame(Part first, Part second)
    {
        return first == null || second == null ? first == second : first.print() == second.print();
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
     * @param print The print of its content.
     */
    private record Part(int texture, int indexMap, int width, int height, long print)
    {
        // Values only
    }
}
