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
package com.b3dgs.lionheart.convert.level;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.stage.LinkKind;
import com.b3dgs.lionheart.stage.Passage;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageRules;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryStage;
import com.b3dgs.lionheart.stage.WorldFile;

/**
 * Test {@link LevelConverter}: sizes and counts of {@code stages.tsv} and {@code entities.tsv}, every tile of every
 * cell, the collision of the tiles, the places, the order of the checkpoints, the differences of the hard levels, the
 * same bytes at each run.
 */
final class LevelConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The collisions that differ from the usual one of their tile, measured on the original. */
    private static final Path EXCEPTIONS = Path.of("..", "docs", "reference", "formats", "collision-exceptions.tsv");
    /** Reader of the files. */
    private static final JsonReader READER = new JsonReader(8 * 1024 * 1024, JsonReader.DEFAULT_MAX_DEPTH,
                                                            JsonReader.DEFAULT_MAX_STRING_LENGTH);

    /** The converted files. */
    private static Map<String, byte[]> files;

    /**
     * Convert the original once.
     * 
     * @param folder The folder of the output.
     * @throws IOException If a file cannot be read or written.
     */
    @BeforeAll
    static void convert(@TempDir Path folder) throws IOException
    {
        files = convertInto(folder);
    }

    /**
     * Convert the original.
     * 
     * @param folder The folder of the output.
     * @return The files by path.
     * @throws IOException If a file cannot be read or written.
     */
    private static Map<String, byte[]> convertInto(Path folder) throws IOException
    {
        final Output output = new Output(folder);
        new LevelConverter().convert(ORIGINAL, output);
        final Map<String, byte[]> result = new HashMap<>();
        try (Stream<Path> paths = Files.walk(folder))
        {
            for (final Path path : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator)
            {
                result.put(folder.relativize(path).toString().replace('\\', '/'), Files.readAllBytes(path));
            }
        }
        return result;
    }

    /**
     * Read a table of the original.
     * 
     * @param file The file.
     * @return The rows, without the header, split by tabs.
     * @throws IOException If the file cannot be read.
     */
    private static List<String[]> table(Path file) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        final List<String> lines = Files.readAllLines(file);
        for (final String line : lines.subList(1, lines.size()))
        {
            rows.add(line.split("\t", -1));
        }
        return rows;
    }

    /**
     * Get a document as a tree of maps and lists.
     * 
     * @param value The value.
     * @return The tree.
     */
    private static Object tree(JsonValue value)
    {
        final Object result;
        switch (value.getKind())
        {
            case OBJECT:
                final Map<String, Object> map = new LinkedHashMap<>();
                final JsonObject object = value.asObject();
                for (int i = 0; i < object.size(); i++)
                {
                    map.put(object.getKey(i), tree(object.getValue(i)));
                }
                result = map;
                break;
            case ARRAY:
                final List<Object> list = new ArrayList<>();
                final JsonArray array = value.asArray();
                for (int i = 0; i < array.size(); i++)
                {
                    list.add(tree(array.get(i)));
                }
                result = list;
                break;
            case STRING:
                result = value.asString();
                break;
            case LONG:
                result = Long.valueOf(value.asLong());
                break;
            case DOUBLE:
                result = Double.valueOf(value.asDouble());
                break;
            case BOOLEAN:
                result = Boolean.valueOf(value.asBoolean());
                break;
            default:
                result = null;
                break;
        }
        return result;
    }

    /**
     * Write a tree.
     * 
     * @param writer The writer.
     * @param node The tree.
     */
    private static void write(JsonWriter writer, Object node)
    {
        if (node instanceof Map<?, ?> map)
        {
            writer.beginObject();
            for (final Map.Entry<?, ?> entry : map.entrySet())
            {
                write(writer.name((String) entry.getKey()), entry.getValue());
            }
            writer.endObject();
        }
        else if (node instanceof List<?> list)
        {
            writer.beginArray();
            for (final Object element : list)
            {
                write(writer, element);
            }
            writer.endArray();
        }
        else if (node instanceof String text)
        {
            writer.value(text);
        }
        else if (node instanceof Long number)
        {
            writer.value(number.longValue());
        }
        else if (node instanceof Double number)
        {
            writer.value(number.doubleValue());
        }
        else if (node instanceof Boolean flag)
        {
            writer.value(flag.booleanValue());
        }
        else
        {
            writer.nullValue();
        }
    }

    /**
     * Apply the operations of a JSON Patch.
     * 
     * @param document The document.
     * @param operations The operations, as a tree.
     * @return The patched document, written.
     */
    @SuppressWarnings("unchecked")
    private static byte[] patch(byte[] document, Object operations)
    {
        final Object root = tree(READER.read(document, "document"));
        for (final Object operation : (List<Object>) operations)
        {
            final Map<String, Object> op = (Map<String, Object>) operation;
            final String[] path = ((String) op.get("path")).substring(1).split("/");
            Object parent = root;
            for (int i = 0; i < path.length - 1; i++)
            {
                parent = parent instanceof List<?> list ? list.get(Integer.parseInt(path[i]))
                                                        : ((Map<String, Object>) parent).get(path[i]);
            }
            final String last = path[path.length - 1];
            final String name = (String) op.get("op");
            if (parent instanceof List<?>)
            {
                assertEquals("replace", name);
                ((List<Object>) parent).set(Integer.parseInt(last), op.get("value"));
            }
            else if ("remove".equals(name))
            {
                ((Map<String, Object>) parent).remove(last);
            }
            else
            {
                assertTrue("add".equals(name) || ((Map<String, Object>) parent).containsKey(last));
                ((Map<String, Object>) parent).put(last, op.get("value"));
            }
        }
        final JsonWriter writer = new JsonWriter();
        write(writer, root);
        return writer.toBytes();
    }

    /**
     * Get the level or the placement of a stage in a version, the hard differences applied.
     * 
     * @param stage The stage.
     * @param hard {@code true} for the hard version.
     * @param member The file, {@code level} or {@code placement}.
     * @return The bytes.
     */
    @SuppressWarnings("unchecked")
    private static byte[] version(Stage stage, boolean hard, String member)
    {
        final String folder = stage.getFolder();
        if (hard && stage.hard() == Stage.Hard.OWN)
        {
            return files.get(folder + "/hard/" + member + ".json");
        }
        final byte[] normal = files.get(folder + "/" + member + ".json");
        final byte[] differences = files.get(folder + "/hard.json");
        if (hard && differences != null)
        {
            final Map<String, Object> patch = (Map<String, Object>) tree(READER.read(differences, "hard"));
            return patch(normal, patch.get(member));
        }
        return normal;
    }

    /**
     * Read a level.
     * 
     * @param bytes The file.
     * @return The level.
     */
    private static Level read(byte[] bytes)
    {
        return LevelReader.read(READER.read(bytes, "level"), null, null);
    }

    /**
     * Test the stages, the worlds and the files each one has.
     */
    @Test
    void testFiles()
    {
        assertEquals(17, Stage.ALL.size());
        for (final Stage stage : Stage.ALL)
        {
            final String folder = stage.getFolder();
            assertNotNull(files.get(folder + "/level.json"), stage.id());
            assertNotNull(files.get(folder + "/placement.json"), stage.id());
            assertNotNull(files.get(folder + "/stage.json"), stage.id());
            assertNotNull(files.get(folder + "/provenance.json"), stage.id());
            assertEquals(stage.hard() == Stage.Hard.OWN, files.containsKey(folder + "/hard/level.json"), stage.id());
            assertNotNull(files.get(stage.getTilesetKey()), stage.id());
            assertNotNull(files.get(stage.getTilesetKey().replace(".json", ".png")), stage.id());
            final StageFile file = StageFile.read(READER.read(files.get(folder + "/stage.json"), stage.id()));
            assertEquals(stage.ride(), file.rules().ride());
        }
        for (int world = 1; world <= 8; world++)
        {
            final WorldFile file = WorldFile.read(READER.read(files.get("worlds/world-" + world + "/world.json"),
                                                              "world"));
            assertEquals("world." + world, file.title());
            for (final var stage : file.stages())
            {
                assertTrue(files.containsKey(stage.path()), stage.path());
            }
        }
        assertFalse(files.containsKey("worlds/world-1/levels/1-1/hard.json"));
        assertFalse(files.containsKey("worlds/world-5/levels/5-1/hard.json"));
        assertTrue(files.containsKey("worlds/world-1/levels/1-2/hard.json"));
    }

    /**
     * Test the sizes of {@code stages.tsv}, every tile of every cell (or the variant that copies it), and the marks of
     * every cell, in both versions.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTiles() throws IOException
    {
        final Material material = Material.read(ORIGINAL);
        int cells = 0;
        for (final Stage stage : Stage.ALL)
        {
            for (final boolean hard : new boolean[]{false, true})
            {
                if (hard && stage.hard() == Stage.Hard.NONE)
                {
                    continue;
                }
                final String[] row = row(stage, hard);
                final OriginalMap map = OriginalMap.read(ORIGINAL.resolve("levels").resolve(stage.getMapFile(hard)),
                                                         Integer.parseInt(row[5]), Integer.parseInt(row[6]));
                final Level level = read(version(stage, hard, "level"));
                final TileLayer layer = (TileLayer) level.layers().get(0);
                assertEquals(map.width(), level.width(), stage.id());
                assertEquals(map.height(), level.height(), stage.id());
                final Tileset tileset = new Tileset(files.get(stage.getTilesetKey()));
                final Tilesets usual = material.tilesets().get(stage.tileset());
                for (int ty = 0; ty < map.height(); ty++)
                {
                    for (int tx = 0; tx < map.width(); tx++)
                    {
                        final int from = map.index(tx, map.height() - 1 - ty);
                        assertEquals(map.tiles()[from],
                                     base(usual, layer.getTile(tx, ty)),
                                     stage.id() + " " + tx + "," + ty);
                        final int marks = layer.hasMarks() ? layer.getMarks(tx, ty) : 0;
                        assertEquals(map.flags()[from], marks | tileset.marks(map.tiles()[from]), stage.id());
                        cells++;
                    }
                }
            }
        }
        assertTrue(cells > 500_000);
    }

    /**
     * Get the tile of the picture of a tile of a level: the tile copied by a variant.
     * 
     * @param tilesets The tileset and its variants.
     * @param tile The tile of the level.
     * @return The tile of the picture.
     */
    private static int base(Tilesets tilesets, int tile)
    {
        final int variant = tile - tilesets.getCells();
        return tilesets.getCells() > 0 && variant >= 0 ? tilesets.getVariantTiles().get(variant).intValue() : tile;
    }

    /**
     * Test the collision of every cell of every map, normal and hard: the usual collision of its tile, or the collision
     * of the original when the usual one makes its floor appear, disappear or change ({@link Replacements}), through a
     * variant of the tile with the marks of the tile; the variants come after the cells of the picture.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testVariants() throws IOException
    {
        final Material material = Material.read(ORIGINAL);
        int kept = 0;
        for (final Stage stage : Stage.ALL)
        {
            for (final boolean hard : new boolean[]{false, true})
            {
                if (hard && stage.hard() == Stage.Hard.NONE)
                {
                    continue;
                }
                final OriginalMap map = material.maps().get(stage.id() + "/" + (hard ? 1 : 0));
                final TileLayer layer = (TileLayer) read(version(stage, hard, "level")).layers().get(0);
                final Tileset tileset = new Tileset(files.get(stage.getTilesetKey()));
                final Tilesets usual = material.tilesets().get(stage.tileset());
                for (int ty = 0; ty < map.height(); ty++)
                {
                    for (int tx = 1; tx < map.width() - 1; tx++)
                    {
                        final int from = map.index(tx, map.height() - 1 - ty);
                        final int original = map.grounds()[from];
                        final int tile = layer.getTile(tx, ty);
                        final int usualGround = usual.getGround(map.tiles()[from]);
                        final boolean variant = Replacements.changesFloor(original, usualGround);
                        final String place = stage.id() + " " + tx + "," + ty;
                        assertEquals(variant, tile >= usual.getCells(), place);
                        assertEquals(Ground.decode(variant ? original : usualGround),
                                     tileset.ground(tile),
                                     place);
                        assertEquals(tileset.marks(map.tiles()[from]), tileset.marks(tile), place);
                        kept += variant ? 1 : 0;
                    }
                }
            }
        }
        assertTrue(kept > 600, "cells that keep the floor of the original: " + kept);
    }

    /**
     * Test the cells of the owner's playtest of 2026-12-20 that keep the collision of the original (map.md, "Ground:
     * one byte per cell"): the flat ground {@code 0x20} of 1_2 at 27, 50 before the slide (the usual slope {@code 0x25}
     * of tile 11 made a step of 8 pixels), the spike on the slope of 1_2 at 18, 45, a floor with walls {@code 0x2C} that
     * hurts (the usual {@code 0x0C} of tile 877 has no floor, crossed by a jump over it), and the floor {@code 0x20} that
     * hurts in the red pit of 3_3 at 19, 41 (tile 131 has no floor). Rows from the top, as the original.
     */
    @Test
    void testOwnerCells()
    {
        assertCell(stage("1_2"), 27, 50, new Ground(false, 0.0, 0.0, Ground.TOP), 0);
        assertCell(stage("1_2"),
                   18,
                   45,
                   new Ground(false, 0.0, 0.0, Ground.SIDE_LEFT | Ground.SIDE_RIGHT | Ground.TOP),
                   1 << Tilesets.DAMAGING);
        assertCell(stage("3_3"), 19, 41, new Ground(false, 0.0, 0.0, Ground.TOP), 1 << Tilesets.DAMAGING);
    }

    /**
     * Find a stage of the original.
     * 
     * @param id The name of the stage.
     * @return The stage.
     */
    private static Stage stage(String id)
    {
        return Stage.ALL.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }

    /**
     * Check the collision and the marks of a cell of the normal level of a stage.
     * 
     * @param stage The stage.
     * @param tx The column.
     * @param fromTop The row from the top.
     * @param ground The collision expected.
     * @param marks The marks expected, of the tile and of the cell.
     */
    private static void assertCell(Stage stage, int tx, int fromTop, Ground ground, int marks)
    {
        final Level level = read(version(stage, false, "level"));
        final TileLayer layer = (TileLayer) level.layers().get(0);
        final int ty = level.height() - 1 - fromTop;
        final Tileset tileset = new Tileset(files.get(stage.getTilesetKey()));
        final int tile = layer.getTile(tx, ty);
        assertEquals(ground, tileset.ground(tile), stage.id());
        assertEquals(marks, tileset.marks(tile) | (layer.hasMarks() ? layer.getMarks(tx, ty) : 0), stage.id());
    }

    /**
     * Test the picture of a tileset with its variants: the cells of the original kept, then a copy of the tile of each
     * variant, the indexes of the palette (the colour registers of the copper effects) and the palette kept.
     * 
     * @throws IOException If a picture cannot be read.
     */
    @Test
    void testVariantPicture() throws IOException
    {
        final Tilesets tilesets = Material.read(ORIGINAL).tilesets().get("1_1");
        final BufferedImage original = ImageIO.read(ORIGINAL.resolve("tiles").resolve("1_1.png").toFile());
        final byte[] bytes = files.get("worlds/world-1/tilesets/1-1.png");
        final BufferedImage picture = ImageIO.read(new ByteArrayInputStream(bytes));
        final List<Integer> variants = tilesets.getVariantTiles();
        assertFalse(variants.isEmpty());
        assertEquals(original.getWidth() / 16 * (original.getHeight() / 16), tilesets.getCells());
        assertEquals(original.getHeight() + (variants.size() + 19) / 20 * 16, picture.getHeight());
        final Raster from = original.getRaster();
        final Raster to = picture.getRaster();
        for (int i = 0; i < variants.size(); i++)
        {
            final int tile = variants.get(i).intValue();
            final int cell = tilesets.getCells() + i;
            for (int y = 0; y < 16; y++)
            {
                for (int x = 0; x < 16; x++)
                {
                    assertEquals(from.getSample(tile % 20 * 16 + x, tile / 20 * 16 + y, 0),
                                 to.getSample(cell % 20 * 16 + x, cell / 20 * 16 + y, 0),
                                 "variant " + i);
                }
            }
        }
        for (int y = 0; y < original.getHeight(); y++)
        {
            for (int x = 0; x < original.getWidth(); x++)
            {
                assertEquals(from.getSample(x, y, 0), to.getSample(x, y, 0));
            }
        }
        final IndexColorModel colors = (IndexColorModel) original.getColorModel();
        for (int i = 0; i < colors.getMapSize(); i++)
        {
            assertEquals(colors.getRGB(i), picture.getColorModel().getRGB(i), "register " + i);
        }
    }

    /**
     * Get the row of a stage in {@code stages.tsv}.
     * 
     * @param stage The stage.
     * @param hard {@code true} for the hard version.
     * @return The cells of the row.
     * @throws IOException If the file cannot be read.
     */
    private static String[] row(Stage stage, boolean hard) throws IOException
    {
        for (final String[] row : table(ORIGINAL.resolve("stages.tsv")))
        {
            if (row[0].equals(stage.id()) && row[1].equals(hard ? "1" : "0"))
            {
                return row;
            }
        }
        throw new IOException("No row for " + stage.id());
    }

    /**
     * Test the objects: one for each record of {@code entities.tsv}, in each version.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testObjects() throws IOException
    {
        final Map<String, Integer> counts = new HashMap<>();
        for (final String[] row : table(ORIGINAL.resolve("entities.tsv")))
        {
            counts.merge(row[0] + "/" + row[1], 1, Integer::sum);
        }
        int total = 0;
        for (final Stage stage : Stage.ALL)
        {
            for (final boolean hard : new boolean[]{false, true})
            {
                final String key = stage.id() + "/" + (hard && counts.containsKey(stage.id() + "/1") ? 1 : 0);
                final JsonObject placement = READER.read(version(stage, hard, "placement"), "placement").asObject();
                final JsonArray objects = placement.get("objects").asArray();
                assertEquals(counts.get(key).intValue(), objects.size(), key);
                total += objects.size();
            }
        }
        assertTrue(total > 4000);
    }

    /**
     * Test the starts, checkpoints and exits of the levels, read by the engine.
     */
    @Test
    void testPlaces()
    {
        for (final Stage stage : Stage.ALL)
        {
            for (final boolean hard : new boolean[]{false, true})
            {
                final ObjectLayer layer = (ObjectLayer) read(version(stage, hard, "level")).layers().get(1);
                assertEquals(Levels.START, layer.entries().get(0).name(), stage.id());
                for (final var exit : layer.exits())
                {
                    assertTrue(files.containsKey(exit.level().path()), exit.level().path());
                    assertEquals(Levels.START, exit.entry());
                }
            }
        }
        final ObjectLayer first = (ObjectLayer) read(files.get("worlds/world-1/levels/1-1/level.json")).layers().get(1);
        assertEquals(1, first.exits().size());
        assertEquals("worlds/world-2/levels/2-1/level.json", first.exits().get(0).level().path());
        assertEquals(7, first.checkpoints().size());
        final ObjectLayer cave = (ObjectLayer) read(files.get("worlds/world-4/levels/4-1/level.json")).layers().get(1);
        assertEquals("worlds/world-8/levels/8-1/level.json", cave.exits().get(0).level().path());
        assertEquals(Levels.RETURN, cave.entries().get(1).name());
    }

    /**
     * Test that the normal level of a stage with an order file has the listed checkpoints first, in their order, then
     * the others by x, and that the hard level of its own of 3_1, with other records, stays by x.
     */
    @Test
    void testCheckpointOrder()
    {
        int listed = 0;
        for (final Stage stage : Stage.ALL)
        {
            final List<Integer> records = CheckpointOrder.load(stage).records();
            if (records.isEmpty())
            {
                continue;
            }
            listed++;
            final ObjectLayer layer = (ObjectLayer) read(version(stage, false, "level")).layers().get(1);
            final List<LevelCheckpoint> checkpoints = layer.checkpoints();
            for (int i = 0; i < checkpoints.size(); i++)
            {
                assertEquals(i, checkpoints.get(i).order(), stage.id());
                if (i < records.size())
                {
                    assertEquals("checkpoint-" + records.get(i), checkpoints.get(i).name(), stage.id());
                }
                else if (i > records.size())
                {
                    assertTrue(checkpoints.get(i - 1).area().x() <= checkpoints.get(i).area().x(), stage.id());
                }
            }
        }
        assertEquals(12, listed);
        final ObjectLayer own = (ObjectLayer) read(files.get("worlds/world-3/levels/3-1/hard/level.json")).layers()
                                                                                                         .get(1);
        final List<LevelCheckpoint> hard = own.checkpoints();
        for (int i = 1; i < hard.size(); i++)
        {
            assertTrue(hard.get(i - 1).area().x() <= hard.get(i).area().x());
        }
    }

    /**
     * Read a converted stage file.
     * 
     * @param name The name of the stage, such as {@code 1-1}.
     * @return The stage file.
     */
    private static StageFile stageFile(String name)
    {
        for (final Stage stage : Stage.ALL)
        {
            if (stage.getName().equals(name))
            {
                return StageFile.read(READER.read(files.get(stage.getFolder() + "/stage.json"), name));
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Get the type file of a sheet of the world 1.
     * 
     * @param sheet The name of the sheet.
     * @return The key.
     */
    private static ResourceKey world1(String sheet)
    {
        return new ResourceKey("worlds/world-1/sprites/" + sheet + "-type.json");
    }

    /**
     * Test the actors of the stages: the type file of each enemy index of the set of the stage that has a sheet, in the
     * sprites of its world, as the comments of the sheets name them.
     */
    @Test
    void testActors()
    {
        final StageFile first = stageFile("1-1");
        assertEquals(36, first.actors().size());
        assertEquals(world1("eater"), first.actors().get(Integer.valueOf(0)));
        assertEquals(world1("checkpoint"), first.actors().get(Integer.valueOf(15)));
        assertEquals(world1("explosion-4"), first.actors().get(Integer.valueOf(35)));
        final StageFile boss = stageFile("1-e");
        assertEquals(10, boss.actors().size());
        assertEquals(world1("egg"), boss.actors().get(Integer.valueOf(0)));
        assertEquals(stageFile("5-1").actors(), stageFile("5-e").actors());
        for (final Stage stage : Stage.ALL)
        {
            final StageFile file = stageFile(stage.getName());
            assertFalse(file.actors().isEmpty(), stage.id());
            for (final ResourceKey type : file.actors().values())
            {
                assertTrue(type.path().startsWith(stage.getWorldFolder() + "/sprites/"), type.path());
                assertTrue(type.path().endsWith("-type.json"), type.path());
            }
        }
    }

    /**
     * Test the roles of the objects of 1_x (game-loop.md, "Stage script") and of 1_e (both explosions are its enemy 3,
     * objects-common.md, "Constants and tables").
     */
    @Test
    void testRoles()
    {
        final Map<String, ResourceKey> swamp = new LinkedHashMap<>();
        swamp.put("explosion-big", world1("explosion-2"));
        swamp.put("explosion-small", world1("explosion-3"));
        swamp.put("part", world1("breakable-part"));
        swamp.put("part-destroyed", world1("debris"));
        swamp.put("invisibility", world1("passive-part-5"));
        swamp.put("crystal-stars", world1("explosion-4"));
        assertEquals(swamp, stageFile("1-1").objects());
        assertEquals(swamp, stageFile("1-3").objects());
        assertEquals(Map.of("explosion-big", world1("explosion"), "explosion-small", world1("explosion")),
                     stageFile("1-e").objects());
        assertEquals(10, stageFile("3-1").objects().size());
        assertEquals(stageFile("6-1").objects().keySet(), stageFile("6-e").objects().keySet());
        assertTrue(stageFile("6-e").objects().containsKey("explosion-big"));
        assertFalse(stageFile("7-2").objects().containsKey("crystal-stars"));
        assertFalse(stageFile("7-2").objects().containsKey("swing-platform"));
    }

    /**
     * Test the rules of the stages: a world 2 (high hero line, no water), a world 3 (deep water), 7_2 (lava at the
     * bottom, its own song), the boss sets (boss music, water of the stage they come from).
     */
    @Test
    void testRules()
    {
        final StageRules trees = stageFile("2-1").rules();
        assertEquals(2, trees.world());
        assertEquals("2-x", trees.music());
        assertEquals(0, trees.song());
        assertEquals(17, trees.heroLine());
        assertEquals(StageRules.NO_WATER, trees.water());
        assertNull(trees.loading());
        final StageRules tower = stageFile("3-1").rules();
        assertEquals(3, tower.world());
        assertEquals("3-x", tower.music());
        assertEquals(128, tower.water());
        assertEquals(StageRules.DEFAULT.heroLine(), tower.heroLine());
        assertEquals(new ResourceKey("worlds/world-3/theme/loading.png"), tower.loading());
        final StageRules last = stageFile("7-2").rules();
        assertEquals(7, last.world());
        assertEquals("7-x", last.music());
        assertEquals(1, last.song());
        assertEquals(0, last.water());
        assertEquals(46, stageFile("4-1").rules().water());
        assertEquals(48, stageFile("1-1").rules().water());
        assertEquals("1-e", stageFile("1-e").rules().music());
        assertEquals(48, stageFile("1-e").rules().water());
        assertEquals("6-e", stageFile("6-e").rules().music());
        assertEquals(17, stageFile("6-e").rules().heroLine());
        assertEquals(StageRules.NO_WATER, stageFile("5-e").rules().water());
        assertTrue(stageFile("5-1").rules().ride());
    }

    /**
     * Test the exits from the story of the game: 1-1 to the link {@code next} (2-1), the secret exit of 4-1 to the
     * link {@code secret} (8-1), from their start.
     */
    @Test
    void testExits()
    {
        for (final String name : new String[]{"1-1", "1-1/hard"})
        {
            final Level level = read(files.get("worlds/world-1/levels/" + name + "/level.json"));
            final ObjectLayer layer = (ObjectLayer) level.layers().get(1);
            assertFalse(layer.exits().isEmpty(), name);
            for (final var exit : layer.exits())
            {
                assertEquals("worlds/world-2/levels/2-1/level.json", exit.level().path(), name);
                assertEquals(Levels.START, exit.entry(), name);
            }
        }
        final ObjectLayer cave = (ObjectLayer) read(files.get("worlds/world-4/levels/4-1/level.json")).layers().get(1);
        assertEquals(1, cave.exits().size());
        assertEquals("worlds/world-8/levels/8-1/level.json", cave.exits().get(0).level().path());
        assertEquals(Levels.START, cave.exits().get(0).entry());
    }

    /**
     * Test the links of a story an exit takes: the link {@code next}, else the only link that is not secret; the link
     * {@code secret}; the entry of the way back for a link {@code return}; a stage without a fitting link fails.
     */
    @Test
    void testExitLinks()
    {
        final Stage first = Stage.ALL.get(0);
        final Stage second = Stage.ALL.get(1);
        final Stage secret = Stage.ALL.get(Stage.ALL.size() - 1);
        final StoryFile story = new StoryFile("title",
                                              List.of(),
                                              "a",
                                              List.of(storyStage("a",
                                                                 first,
                                                                 new StoryLink(LinkKind.SECRET, "c", Passage.FADE,
                                                                               null),
                                                                 new StoryLink(LinkKind.BOSS_VICTORY, "b",
                                                                               Passage.FADE, null)),
                                                      storyStage("b",
                                                                 second,
                                                                 new StoryLink(LinkKind.RETURN, "a", Passage.FADE,
                                                                               null)),
                                                      storyStage("c", secret)));
        final Exits exits = new Exits(story);
        assertEquals(new Exits.Target(new ResourceKey(second.getFolder() + "/level.json"), Levels.START),
                     exits.of(first, false));
        assertEquals(new Exits.Target(new ResourceKey(secret.getFolder() + "/level.json"), Levels.START),
                     exits.of(first, true));
        assertEquals(new Exits.Target(new ResourceKey(first.getFolder() + "/level.json"), Levels.RETURN),
                     exits.of(second, false));
        assertThrows(IllegalStateException.class, () -> exits.of(second, true));
        assertThrows(IllegalStateException.class, () -> exits.of(secret, false));
        final Stage third = Stage.ALL.get(2);
        assertThrows(IllegalStateException.class, () -> exits.of(third, false));
    }

    /**
     * Create a stage of a story.
     * 
     * @param id The id.
     * @param stage The stage it plays.
     * @param links The links.
     * @return The stage of the story.
     */
    private static StoryStage storyStage(String id, Stage stage, StoryLink... links)
    {
        return new StoryStage(id, new ResourceKey(stage.getFolder() + "/stage.json"), List.of(links));
    }

    /**
     * Test that the tileset of each tile has the usual collision of the original: the ground of every cell of
     * {@code collision-exceptions.tsv}, and the counts of the measure.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testCollision() throws IOException
    {
        final Map<String, Tileset> tilesets = new HashMap<>();
        int border = 0;
        int different = 0;
        for (final String[] row : table(EXCEPTIONS))
        {
            final String name = row[0].endsWith("h") ? row[0].substring(0, row[0].length() - 1) : row[0];
            final Stage stage = Stage.ALL.stream().filter(s -> s.id().equals(name)).findFirst().orElseThrow();
            final Tileset tileset = tilesets.computeIfAbsent(stage.tileset(),
                                                             key -> new Tileset(files.get(stage.getTilesetKey())));
            final Ground usual = Ground.decode(Integer.parseInt(row[5], 16));
            assertEquals(usual, tileset.ground(Integer.parseInt(row[3])), row[0] + " " + row[3]);
            if (!row[4].equals(row[5]))
            {
                different++;
            }
            if ("border".equals(row[8]))
            {
                border++;
            }
        }
        assertEquals(4936, table(EXCEPTIONS).size());
        assertEquals(2008, border);
        assertEquals(4142, different);
    }

    /**
     * Test the conversion of the ground bytes with the numbers of the spec.
     */
    @Test
    void testGround()
    {
        assertEquals(new Ground(false, 0, 0, Ground.TOP), Ground.decode(0x20));
        assertEquals(new Ground(false, 0, 0, Ground.SIDE_RIGHT | Ground.BOTTOM), Ground.decode(0x14));
        assertEquals(new Ground(false, 0, 0, Ground.SIDE_LEFT), Ground.decode(0x08));
        assertTrue(Ground.decode(0).isEmpty());
        assertFalse(Ground.decode(0x04).hasFloor());
        assertEquals(new Ground(true, 1.0, 0.0, 0), Ground.decode(0x02));
        assertEquals(new Ground(true, 0.0, 1.0, 0), Ground.decode(0x0A));
        assertEquals(new Ground(true, 0.5, -0.5, 0), Ground.decode(0x22));
        assertEquals(new Ground(true, 1.0, 0.5, 0), Ground.decode(0x21));
        assertEquals(new Ground(true, 0.5, 0.0, 0), Ground.decode(0x01));
        assertEquals(new Ground(true, 1.0, -1.0, 0), Ground.decode(0x23));
        assertEquals(new Ground(true, -1.0, 1.0, 0), Ground.decode(0x2B));
        assertEquals(new Ground(true, 2.0, 0.0, Ground.BOTTOM), Ground.decode(0x13));
        assertEquals(List.of("top", "bottom"), Ground.decode(0x30).sideNames());
    }

    /**
     * Test that the converter writes the same bytes each time.
     * 
     * @param folder The folder of the second run.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path folder) throws IOException
    {
        final Map<String, byte[]> again = convertInto(folder);

        assertEquals(files.keySet(), again.keySet());
        for (final Map.Entry<String, byte[]> entry : files.entrySet())
        {
            assertArrayEquals(entry.getValue(), again.get(entry.getKey()), entry.getKey());
        }
    }

    /**
     * Test the differences between two documents.
     */
    @Test
    void testDifferences()
    {
        final byte[] normal = "{\"a\":[1,2,3],\"b\":{\"c\":\"x\",\"d\":1},\"e\":[1]}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        final byte[] hard = "{\"a\":[1,5,3],\"b\":{\"c\":\"x\",\"f\":2},\"e\":[1,2]}".getBytes(java.nio.charset.StandardCharsets.UTF_8);

        final List<byte[]> operations = Differences.compare(normal, hard);

        assertEquals(4, operations.size());
        final byte[] patched = patch(normal, tree(READER.read(Differences.write(operations, List.of()), "d")
                                                        .asObject().get("level")));
        assertEquals(new String(hard, java.nio.charset.StandardCharsets.UTF_8).replace(" ", ""),
                     new String(compact(patched), java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(Differences.compare(normal, normal).isEmpty());
    }

    /**
     * Compact a document.
     * 
     * @param document The document.
     * @return The same document with the sort of writing of the JSON Patch tests.
     */
    private static byte[] compact(byte[] document)
    {
        return new String(document, java.nio.charset.StandardCharsets.UTF_8).replaceAll("\\s+", "")
                                                                            .getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * Test that the table of docs/levels.md is the one of the converter. The document is compared with its lines ended
     * by {@code \n}: a checkout on Windows ends them by {@code \r\n}.
     *
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testReplacements() throws IOException
    {
        final String text = Files.readString(Path.of("..", "docs", "levels.md"), java.nio.charset.StandardCharsets.UTF_8)
                                 .replace("\r\n", "\n");

        assertEquals(text.substring(text.indexOf(Replacements.MARKER) + Replacements.MARKER.length()).strip(),
                     Replacements.report(ORIGINAL).strip());
    }

    /**
     * Test that a map of another size than its header is refused.
     * 
     * @param folder The folder.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testMapSize(@TempDir Path folder) throws IOException
    {
        final Path file = folder.resolve("a.MAP");
        Files.write(file, new byte[10]);

        assertThrows(IOException.class, () -> OriginalMap.read(file, 2, 2));
    }

    /**
     * A tileset file, read.
     */
    private static final class Tileset
    {
        /** The tiles by number. */
        private final Map<Integer, JsonObject> tiles = new HashMap<>();

        /**
         * Read a tileset.
         * 
         * @param bytes The file.
         */
        Tileset(byte[] bytes)
        {
            final JsonArray array = READER.read(bytes, "tileset").asObject().get("tiles").asArray();
            for (int i = 0; i < array.size(); i++)
            {
                tiles.put(Integer.valueOf(array.get(i).asObject().get("tile").asInt()), array.get(i).asObject());
            }
        }

        /**
         * Get the marks of a tile.
         * 
         * @param tile The tile.
         * @return The marks as a mask.
         */
        int marks(int tile)
        {
            int mask = 0;
            final JsonObject object = tiles.get(Integer.valueOf(tile));
            if (object != null && object.has("marks"))
            {
                final JsonArray marks = object.get("marks").asArray();
                for (int i = 0; i < marks.size(); i++)
                {
                    mask |= 1 << marks.get(i).asInt();
                }
            }
            return mask;
        }

        /**
         * Get the collision of a tile.
         * 
         * @param tile The tile.
         * @return The collision.
         */
        Ground ground(int tile)
        {
            final JsonObject object = tiles.get(Integer.valueOf(tile));
            if (object == null)
            {
                return Ground.decode(0);
            }
            int sides = 0;
            if (object.has("sides"))
            {
                final JsonArray array = object.get("sides").asArray();
                for (int i = 0; i < array.size(); i++)
                {
                    sides |= 1 << List.of("left", "right", "top", "bottom").indexOf(array.get(i).asString());
                }
            }
            if (object.has("collision"))
            {
                return new Ground(true, object.get("slopeLeft").asDouble(), object.get("slopeRight").asDouble(),
                                  sides);
            }
            return new Ground(false, 0.0, 0.0, sides);
        }
    }
}
