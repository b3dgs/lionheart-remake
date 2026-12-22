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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeList;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the colours of the treetops and of the wood of the ride (docs/reference/formats/plf.md, "Colours of the
 * pictures of the ride"): {@code original/backgrounds/5_1-treetops1.png} to {@code 5} and {@code 5_1-wood.png} show
 * each line in the colours that the list of the background of 5_1 gives it. The layers of the theme 5-1 are drawn as
 * {@link StagePicture} draws them, for every camera of the ride: the place of each layer from {@link Copper}, the
 * index of each pixel from the keys of the layer ({@link PictureSlots}, every pixel shown has one), the index {@code k} in the register
 * {@code 8 + k}, the registers from the palette, the colours the wood writes at its first line and the list of the
 * background from the entry of the line ({@code 160 - bergePos + 32 + L}).
 * 
 * <p>
 * The pictures of the original apply every entry of the list on its line. The game loses the entries of the lines
 * where a layer raises its request and gives them a cycle later (copper.md, "Lines that lose their colours"), so
 * {@link Copper} itself is compared on the lines whose {@value #CYCLE} lines before have no request only.
 * </p>
 */
final class RideLayersTest
{
    /** The pictures of the original. */
    private static final Path ORIGINAL = Path.of("..", "original", "backgrounds");
    /** The theme folder of world 5. */
    private static final Path THEME = Path.of("src", "main", "resources", "worlds", "world-5", "theme");
    /** Width of the map, in pixels. */
    private static final int MAP_WIDTH = 4000;
    /** Height of the map, in pixels. */
    private static final int MAP_HEIGHT = 2000;
    /** Width of the view. */
    private static final int WIDTH = 280;
    /** Highest {@code h}, the map line 0 from the top of the view: {@code bergePos} 128, the most it can be. */
    private static final int HIGHEST = 512;
    /** Lowest {@code h}: the bottom of the map at the bottom of the view, {@code bergePos} -112. */
    private static final int LOWEST = Copper.ORIGINAL_LINES + StageCamera.TOP;
    /** Lines after a request whose entries can come back a cycle later: at most the 7 registers of the list. */
    private static final int CYCLE = 8;
    /** Lines of the wood that some camera shows above the foreground. */
    private static final int WOOD_SHOWN = 100;

    /**
     * Read a picture.
     * 
     * @param file The file.
     * @return The pixels.
     * @throws IOException If it cannot be read.
     */
    private static PixelBuffer read(Path file) throws IOException
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return new PngDecoder().decode(input);
        }
    }

    /**
     * Find a layer.
     * 
     * @param layers The layers.
     * @param name Its name.
     * @return Its index.
     */
    private static int find(List<ThemeLayer> layers, String name)
    {
        for (int i = 0; i < layers.size(); i++)
        {
            if (name.equals(layers.get(i).name()))
            {
                return i;
            }
        }
        throw new AssertionError(name);
    }

    /**
     * Test every line of the treetops and of the wood, for every camera of the ride, from the bottom of the map at the
     * bottom of the view ({@code h} = {@value #LOWEST}) to the highest horizon ({@code h} = {@value #HIGHEST}).
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testTreetopsAndWood() throws IOException
    {
        final ThemeParts parts = ThemeParts.load(Game.createResources(),
                                                 new ResourceKey("worlds/world-5/theme/5-1.json"));
        final List<ThemeLayer> layers = parts.layers().list();
        final List<Compared> compared = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++)
        {
            final ThemeLayer layer = layers.get(i);
            if (layer.name().startsWith("treetops-") || "wood".equals(layer.name()))
            {
                final PixelBuffer theme = read(THEME.resolve(layer.image()));
                final int[] pixels = theme.copyPixels();
                final byte[] slots = PictureSlots.slotsOfColors(pixels.clone(), layer.keys());
                for (int p = 0; p < pixels.length; p++)
                {
                    assertTrue(pixels[p] >>> StagePicture.ALPHA == 0 || slots[p] > 0, layer.name() + " pixel " + p);
                }
                compared.add(new Compared(i,
                                          theme.getWidth(),
                                          theme.getHeight(),
                                          slots,
                                          read(ORIGINAL.resolve("5_1-" + layer.name().replace("-", "") + ".png")),
                                          new boolean[theme.getHeight()],
                                          new int[3]));
            }
        }
        assertEquals(6, compared.size());
        final int band = find(layers, "band");
        final int foreground = find(layers, "foreground");
        for (int h = HIGHEST; h >= LOWEST; h--)
        {
            final Copper copper = new Copper(parts, MAP_WIDTH, MAP_HEIGHT, WIDTH, Copper.ORIGINAL_LINES, 0);
            copper.compute(0,
                           MAP_HEIGHT - h + StageCamera.TOP,
                           0,
                           0,
                           SkyColor.FIRST,
                           new LayerCounters(parts.layers()),
                           null);
            final int[][] lines = list(parts, layers, copper, copper.getFirst(band) - Copper.RIDE_U);
            final int last = Math.min(Copper.ORIGINAL_LINES, copper.getFirst(foreground) - 1);
            for (final Compared layer : compared)
            {
                layer.compare(copper, lines, last);
            }
        }
        for (final Compared layer : compared)
        {
            final String name = layers.get(layer.index()).name();
            assertEquals(0, layer.counts()[1], name + " differs from the list");
            assertEquals(0, layer.counts()[2], name + " differs in the game");
            int shown = 0;
            for (final boolean row : layer.rows())
            {
                shown += row ? 1 : 0;
            }
            assertTrue(shown >= Math.min(layer.height(), WOOD_SHOWN), name + " " + shown);
        }
    }

    /**
     * Test the foreground of the ride for every camera: the wood ends at its first line (copper.md, "Parallax of the
     * ride": a layer of a playfield ends where the next one starts), and from there every pixel of the picture shows
     * the colour of {@code original/backgrounds/5_1-foreground.png}, the colours of the foreground written at its first
     * line (owner, 2026-12-21: the foreground in the colours of the original file).
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testForeground() throws IOException
    {
        final ThemeParts parts = ThemeParts.load(Game.createResources(),
                                                 new ResourceKey("worlds/world-5/theme/5-1.json"));
        final List<ThemeLayer> layers = parts.layers().list();
        final int wood = find(layers, "wood");
        final int foreground = find(layers, "foreground");
        final ThemeLayer layer = layers.get(foreground);
        final PixelBuffer theme = read(THEME.resolve(layer.image()));
        final byte[] slots = PictureSlots.slotsOfColors(theme.copyPixels(), layer.colors());
        final PixelBuffer picture = read(ORIGINAL.resolve("5_1-foreground.png"));
        int compared = 0;
        for (int h = HIGHEST; h >= LOWEST; h--)
        {
            final Copper copper = new Copper(parts, MAP_WIDTH, MAP_HEIGHT, WIDTH, Copper.ORIGINAL_LINES, 0);
            copper.compute(0,
                           MAP_HEIGHT - h + StageCamera.TOP,
                           0,
                           0,
                           SkyColor.FIRST,
                           new LayerCounters(parts.layers()),
                           null);
            final int first = copper.getFirst(foreground);
            if (first > copper.getFirst(wood))
            {
                assertEquals(Math.min(first, Copper.ORIGINAL_LINES), copper.getEnd(wood), "wood at h " + h);
            }
            for (int line = Math.max(0, first + CYCLE); line < Math.min(Copper.ORIGINAL_LINES, first + theme.getHeight()); line++)
            {
                final int row = line - first;
                for (int x = 0; x < theme.getWidth(); x++)
                {
                    final int slot = slots[row * theme.getWidth() + x];
                    if (slot > 0)
                    {
                        compared++;
                        assertEquals(picture.getPixel(x, row) & StagePicture.RGB,
                                     copper.getBackground(line, Copper.BACKGROUND_FIRST - 1 + slot),
                                     "h " + h + " line " + line);
                    }
                }
            }
        }
        assertTrue(compared > 0, "pixels compared");
    }

    /**
     * Compute the registers of the second playfield of each line with every entry of the list applied on its line,
     * and the colours of the layers that write theirs written at their first line, as {@link Copper} starts them.
     * 
     * @param parts The theme.
     * @param layers The layers.
     * @param copper The lines of the view.
     * @param horizon The horizon, {@code bergePos}.
     * @return The {@value Copper#BACKGROUND_COLORS} registers from {@value Copper#BACKGROUND_FIRST}, by line.
     */
    private static int[][] list(ThemeParts parts, List<ThemeLayer> layers, Copper copper, int horizon)
    {
        final ThemeList list = parts.background();
        final int start = Copper.BACKGROUND_LINE - horizon;
        final CopperRegisters registers = new CopperRegisters();
        registers.start(parts.palette(), list, start);
        int change = list.first(start);
        final int[][] lines = new int[Copper.ORIGINAL_LINES][Copper.BACKGROUND_COLORS];
        for (int line = 0; line < lines.length; line++)
        {
            for (int i = 0; i < layers.size(); i++)
            {
                final ThemeLayer layer = layers.get(i);
                final int at = copper.getFirst(i) - layer.written();
                if (layer.written() >= 0
                    && (at == line || line == 0 && at < 0 && copper.getEnd(i) > 0))
                {
                    registers.write(layer.colors(), Copper.BACKGROUND_FIRST, layer.colors().length);
                }
            }
            change = registers.applyLine(list, change, start + line, false);
            registers.copyTo(Copper.BACKGROUND_FIRST, lines[line], 0, Copper.BACKGROUND_COLORS);
        }
        return lines;
    }

    /**
     * A layer compared with its picture of the original.
     * 
     * @param index The index of the layer.
     * @param width The width of the picture.
     * @param height The height of the picture.
     * @param slots The index of each pixel of the picture of the theme, 0 for none.
     * @param picture The picture of the original, as on the screen.
     * @param rows The rows compared.
     * @param counts The pixels compared, those that differ from the list and those that differ in the game.
     */
    private record Compared(int index,
                            int width,
                            int height,
                            byte[] slots,
                            PixelBuffer picture,
                            boolean[] rows,
                            int[] counts)
    {
        /**
         * Compare the lines of the layer in a view.
         * 
         * @param copper The lines of the view.
         * @param lines The registers of each line with every entry applied.
         * @param last The line after the last line of the second playfield seen, the line before the foreground.
         */
        void compare(Copper copper, int[][] lines, int last)
        {
            final int first = copper.getFirst(index);
            final int end = Math.min(Math.min(copper.getEnd(index), first + height), last);
            for (int line = Math.max(0, first); line < end; line++)
            {
                final int row = line - first;
                rows[row] = true;
                final boolean far = isFar(copper, line);
                for (int x = 0; x < width; x++)
                {
                    final int slot = slots[row * width + x];
                    if (slot > 0)
                    {
                        final int expected = picture.getPixel(x, row) & StagePicture.RGB;
                        counts[0]++;
                        if (lines[line][slot - 1] != expected)
                        {
                            counts[1]++;
                        }
                        if (far && copper.getBackground(line, Copper.BACKGROUND_FIRST - 1 + slot) != expected)
                        {
                            counts[2]++;
                        }
                    }
                }
            }
        }

        /**
         * Tell if no line of the cycle before a line raises a request.
         * 
         * @param copper The lines of the view.
         * @param line The line.
         * @return {@code true} if its entries and those before it all reached their registers on their line.
         */
        private static boolean isFar(Copper copper, int line)
        {
            for (int before = Math.max(0, line - CYCLE); before <= line; before++)
            {
                if (copper.isLost(before))
                {
                    return false;
                }
            }
            return true;
        }
    }
}
