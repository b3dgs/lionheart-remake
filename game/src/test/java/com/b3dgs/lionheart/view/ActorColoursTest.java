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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ColorTransform;
import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemePlace;

/**
 * Test the colours of the objects of a set that two stages share (docs/reference/formats/obj.md, "Colours of the
 * pictures"): every picture of {@code 5_x} and {@code 2_x} that a sheet holds, drawn in each stage of the set as
 * {@link ActorSprites} draws it, is the same, pixel for pixel, as the picture of the original in the colours of that
 * stage: {@code original/objects/<set>/NN.png} for the stage that {@code original/object-colors.tsv} names, else
 * {@code original/objects/<set>-as-<stage>/NN.png}. Every object of the two sets is in a sheet, and each is checked in
 * both stages. The drawing: the sheet in its template of the tileset of the map of the stage, each pixel the register
 * of its colour among the colours of that tileset ({@link ActorSprites#getSlots(int[], int[])}), the register in the
 * colour of the palette of the theme of the stage (5-e after the switch, {@link PictureSetup#withColours}); the ride
 * and world 2 apply no list to the tiles (copper.md, "Colours"). The picture of each sheet file is also the same as
 * the picture of the original in the colours of the stage it names, as the converter writes it.
 */
final class ActorColoursTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The resources of the game. */
    private static final Path RESOURCES = Path.of("src", "main", "resources");
    /** The cells of a sheet in its comment, as {@code object:frames} separated by spaces. */
    private static final Pattern CELLS = Pattern.compile("in cell order: ([^.]*)\\.");
    /** The comment of a sheet. */
    private static final Pattern COMMENT = Pattern.compile("\"comment\": \"([^\"]*)\"");
    /** Bits of the alpha of a pixel. */
    private static final int ALPHA = 24;
    /** Column of the set in the tables of the objects. */
    private static final int SET = 0;
    /** Column of the object in the tables of the objects. */
    private static final int OBJECT = 1;
    /** Column of the stage of the colours in {@code object-colors.tsv}. */
    private static final int COLOURS = 2;
    /** Column of the width of a frame in {@code objects.tsv}. */
    private static final int WIDTH = 3;
    /** Line of the strip of 5_e from {@code h} (copper.md, "Parallax of the ride"). */
    private static final int STRIP_OFFSET = -80;
    /** Column of the height of a frame in {@code objects.tsv}. */
    private static final int HEIGHT = 4;
    /** Objects of {@code 5_x}, all in a sheet. */
    private static final long OBJECTS_5X = 50L;
    /** Objects of {@code 2_x}, all in a sheet (19 has no pixel shown). */
    private static final long OBJECTS_2X = 22L;
    /** Fewer pixels compared than the objects of the two sets show in their two stages. */
    private static final long PIXELS = 100_000L;
    /** The tileset of a level. */
    private static final Pattern TILESET = Pattern.compile("\"tileset\": \"([^\"]*)\"");

    /**
     * Read the rows of a table of the original, without its head.
     * 
     * @param name The name of the table.
     * @return The rows.
     * @throws IOException If it cannot be read.
     */
    private static List<String[]> rows(String name) throws IOException
    {
        final List<String> lines = Files.readAllLines(ORIGINAL.resolve(name), StandardCharsets.UTF_8);
        final List<String[]> rows = new ArrayList<>();
        for (final String line : lines.subList(1, lines.size()))
        {
            rows.add(line.split("\t", -1));
        }
        return rows;
    }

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
     * Get the pictures of a sheet: its cells as {@code {object, frame}}, in cell order.
     * 
     * @param comment The comment of the sheet.
     * @return The cells.
     */
    private static List<int[]> cells(String comment)
    {
        final Matcher matcher = CELLS.matcher(comment);
        assertTrue(matcher.find(), comment);
        final List<int[]> cells = new ArrayList<>();
        for (final String token : matcher.group(1).split(" "))
        {
            final String[] pair = token.split(":");
            final int object = Integer.parseInt(pair[0]);
            for (final String range : pair[1].split(","))
            {
                final String[] bounds = range.split("-");
                final int last = Integer.parseInt(bounds[bounds.length - 1]);
                for (int frame = Integer.parseInt(bounds[0]); frame <= last; frame++)
                {
                    cells.add(new int[]
                    {
                        object, frame
                    });
                }
            }
        }
        return cells;
    }

    /**
     * Test every picture of the sets {@code 5_x} (5_1, the ride, and 5_e, the airship) and {@code 2_x} (2_1 and 2_2)
     * in each stage.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testSharedSets() throws IOException
    {
        final Map<String, int[]> sizes = new HashMap<>();
        for (final String[] row : rows("objects.tsv"))
        {
            sizes.put(row[SET] + "/" + row[OBJECT], new int[]
            {
                Integer.parseInt(row[WIDTH]), Integer.parseInt(row[HEIGHT])
            });
        }
        final Map<String, String> colours = new HashMap<>();
        for (final String[] row : rows("object-colors.tsv"))
        {
            colours.put(row[SET] + "/" + row[OBJECT], row[COLOURS]);
        }
        final Resources resources = Game.createResources();
        final ImageCache cache = new ImageCache(resources, new RecordingBackend());
        final SheetGroup group = new SheetGroup(cache);
        final SheetLoader loader = new SheetLoader(resources);
        final Map<String, int[]> checked = new HashMap<>();
        final Context context = new Context(sizes, colours, cache, group, loader, checked, resources);
        final int airship = check(5, "5_x", List.of("5_1", "5_e"), context);
        final int world2 = check(2, "2_x", List.of("2_1", "2_2"), context);

        assertEquals(OBJECTS_5X * 2, checked.keySet().stream().filter(k -> k.startsWith("5_x/")).count());
        assertEquals(OBJECTS_2X * 2, checked.keySet().stream().filter(k -> k.startsWith("2_x/")).count());
        assertEquals(OBJECTS_5X, checked.keySet().stream().filter(k -> k.startsWith("file 5_x/")).count());
        assertEquals(OBJECTS_2X, checked.keySet().stream().filter(k -> k.startsWith("file 2_x/")).count());
        long pixels = 0L;
        for (final Map.Entry<String, int[]> entry : checked.entrySet())
        {
            pixels += entry.getValue()[0];
            assertEquals(0, entry.getValue()[1], entry.getKey() + " differs");
        }
        assertTrue(pixels > PIXELS, String.valueOf(pixels));
        assertTrue(airship > 0, "the ride draws the templates 5-1, the airship those of 5-e");
        assertTrue(world2 > 0, "the objects in the colours of 2_2 draw the template 2-1 over the tiles of 2-1");
    }

    /**
     * Test the theme drawn after the switch from the ride of 5-1 to the airship of 5-e: the colour registers of 5-e,
     * the rest of 5-1, and the strip of 5-e (the road, copper.md "Parallax of the ride": {@code h - 80}, 5_e only) added
     * just before the ground of the ride, as the map of the airship has no road.
     */
    @Test
    void testAirshipColours()
    {
        final Resources resources = Game.createResources();
        final ThemeParts ride = ThemeParts.load(resources, new ResourceKey("worlds/world-5/theme/5-1.json"));
        final ResourceKey airship = new ResourceKey("worlds/world-5/theme/5-e.json");
        final ThemeParts drawn = PictureSetup.withColours(resources, ride, airship);
        assertArrayEquals(ThemeParts.load(resources, airship).palette(), drawn.palette());
        final List<ThemeLayer> layers = drawn.layers().list();
        assertEquals(ride.layers().list().size() + 1, layers.size());
        final int strip = indexOf(layers, "strip");
        assertEquals(indexOf(layers, "ground") - 1, strip, "the strip just before the ground");
        assertEquals(ThemePlace.RIDE_H, layers.get(strip).place().anchor());
        assertEquals(STRIP_OFFSET, layers.get(strip).place().offset());
        assertEquals(ride.layers().list(), layers.stream().filter(layer -> layer != layers.get(strip)).toList());
        assertSame(ride.layers().horizon(), drawn.layers().horizon());
        assertSame(ride.background(), drawn.background());
        assertSame(ride.sky(), drawn.sky());
        assertSame(ride, PictureSetup.withColours(resources, ride, null));
    }

    /**
     * Get the index of a layer by its name.
     * 
     * @param layers The layers.
     * @param name The name.
     * @return The index, {@code -1} if none.
     */
    private static int indexOf(List<ThemeLayer> layers, String name)
    {
        for (int i = 0; i < layers.size(); i++)
        {
            if (layers.get(i).name().equals(name))
            {
                return i;
            }
        }
        return -1;
    }

    /**
     * Check the sheets of a set in each of its stages.
     * 
     * @param world The world.
     * @param set The set.
     * @param stages The stages that use it, the first one gives the colours of the sheets.
     * @param context The tables and the loaders.
     * @return The sheets drawn with a template, in all stages.
     * @throws IOException If a file cannot be read.
     */
    private static int check(int world, String set, List<String> stages, Context context) throws IOException
    {
        final String folder = "worlds/world-" + world + "/sprites/";
        final List<Path> files;
        try (Stream<Path> list = Files.list(RESOURCES.resolve(folder)))
        {
            files = list.filter(f -> f.toString().endsWith(".json") && !f.toString().endsWith("-type.json"))
                        .sorted()
                        .toList();
        }
        final Map<String, Drawing> drawings = new HashMap<>();
        for (final String stage : stages)
        {
            drawings.put(stage, drawing(context.resources(), world, stage.replace('_', '-')));
        }
        int templated = 0;
        for (final Path file : files)
        {
            final Matcher comment = COMMENT.matcher(Files.readString(file, StandardCharsets.UTF_8));
            if (comment.find() && comment.group(1).contains("Actors: " + set + "/"))
            {
                final ResourceKey key = new ResourceKey(folder + file.getFileName());
                final SpriteSheet sheet = context.loader().load(context.group(), key);
                final List<int[]> cells = cells(comment.group(1));
                final PixelBuffer picture = sheet.getImage().copyToBuffer();
                for (int cell = 0; cell < cells.size(); cell++)
                {
                    final String object = set + "/" + cells.get(cell)[0];
                    compare(context, set, context.colours().get(object), cells.get(cell), picture, new int[]
                    {
                        sheet.getCellX(cell), sheet.getCellY(cell)
                    }, "file ");
                }
                for (final String stage : stages)
                {
                    final Drawing drawing = drawings.get(stage);
                    final ColorMapping mapping = ActorSprites.getStageMapping(sheet, drawing.colours());
                    if (!mapping.isIdentity())
                    {
                        templated++;
                    }
                    final Image image = mapping.isIdentity()
                                        ? sheet.getImage()
                                        : context.cache().bake(sheet.getImage(),
                                                               ColorTransform.NONE.withMapping(mapping));
                    final int[] pixels = image.copyToBuffer().copyPixels();
                    final byte[] slots = ActorSprites.getSlots(pixels, drawing.registers());
                    final PixelBuffer drawn = new PixelBuffer(image.getWidth(), image.getHeight());
                    for (int i = 0; i < pixels.length; i++)
                    {
                        final int alpha = pixels[i] & ~StagePicture.RGB;
                        drawn.setPixel(i % image.getWidth(),
                                       i / image.getWidth(),
                                       slots[i] == 0 ? pixels[i] : alpha | drawing.palette()[slots[i]]);
                    }
                    for (int cell = 0; cell < cells.size(); cell++)
                    {
                        compare(context, set, stage, cells.get(cell), drawn, new int[]
                        {
                            sheet.getCellX(cell), sheet.getCellY(cell)
                        }, "");
                    }
                }
            }
        }
        return templated;
    }

    /**
     * Get how a stage draws its objects: the template and the registers of the tileset of its map, the palette of its
     * theme.
     * 
     * @param resources The resources of the game.
     * @param world The world.
     * @param stage The stage, {@code 5-e} for example.
     * @return The drawing.
     * @throws IOException If the level cannot be read.
     */
    private static Drawing drawing(Resources resources, int world, String stage) throws IOException
    {
        final String folder = "worlds/world-" + world + "/";
        final Matcher tileset = TILESET.matcher(Files.readString(RESOURCES.resolve(folder + "levels/" + stage
                                                                                   + "/level.json"),
                                                                 StandardCharsets.UTF_8));
        assertTrue(tileset.find(), stage);
        final ResourceKey key = new ResourceKey(tileset.group(1));
        final ResourceKey theme = new ResourceKey(folder + "theme/" + stage + ".json");
        return new Drawing(ActorSprites.getColours(key),
                           PictureSetup.getTileRegisters(resources, key),
                           ThemeParts.load(resources, theme).palette());
    }

    /**
     * Compare a cell of a sheet drawn in a stage with its picture of the original in the colours of the stage.
     * 
     * @param context The tables and the counts.
     * @param set The set.
     * @param stage The stage.
     * @param cell The object and the frame.
     * @param drawn The sheet in the colours of the stage.
     * @param at The column and the line of the cell in the sheet.
     * @param prefix The prefix of the count: {@code file } for the picture of the sheet file itself, in the colours
     *            of the stage that {@code object-colors.tsv} names (owner, 2026-12-21: the files look as the original).
     * @throws IOException If the picture cannot be read.
     */
    private static void compare(Context context,
                                String set,
                                String stage,
                                int[] cell,
                                PixelBuffer drawn,
                                int[] at,
                                String prefix)
            throws IOException
    {
        final String object = set + "/" + cell[0];
        final String folder = stage.equals(context.colours().get(object)) ? set : set + "-as-" + stage;
        final PixelBuffer original = read(ORIGINAL.resolve(String.format("objects/%s/%02d.png",
                                                                         folder,
                                                                         Integer.valueOf(cell[0]))));
        final int[] size = context.sizes().get(object);
        final int perRow = original.getWidth() / (size[0] + 1);
        final int left = cell[1] % perRow * (size[0] + 1);
        final int top = cell[1] / perRow * (size[1] + 1);
        final int[] count = context.checked().computeIfAbsent(prefix + object + " " + stage, k -> new int[2]);
        for (int y = 0; y < size[1]; y++)
        {
            for (int x = 0; x < size[0]; x++)
            {
                final int expected = original.getPixel(left + x, top + y);
                final int actual = drawn.getPixel(at[0] + x, at[1] + y);
                final boolean shown = expected >>> ALPHA != 0;
                if (shown || actual >>> ALPHA != 0)
                {
                    count[0]++;
                    if (!shown || expected != actual)
                    {
                        count[1]++;
                    }
                }
            }
        }
    }

    /**
     * The tables of the original, the loaders and the counts of the pixels compared.
     * 
     * @param sizes The width and the height of a frame of each object, by {@code set/object}.
     * @param colours The stage whose colours {@code objects/<set>} has, by {@code set/object}.
     * @param cache The images.
     * @param group The sheets.
     * @param loader The loader of the sheets.
     * @param checked The pixels compared and the pixels that differ, by {@code set/object stage}.
     * @param resources The resources of the game.
     */
    private record Context(Map<String, int[]> sizes,
                           Map<String, String> colours,
                           ImageCache cache,
                           SheetGroup group,
                           SheetLoader loader,
                           Map<String, int[]> checked,
                           Resources resources)
    {
        // Values only.
    }

    /**
     * How a stage draws its objects.
     * 
     * @param colours The name of the template of the tileset of its map.
     * @param registers The colours of the registers of that tileset.
     * @param palette The colours of the registers of the stage.
     */
    private record Drawing(String colours, int[] registers, int[] palette)
    {
        // Values only.
    }
}
