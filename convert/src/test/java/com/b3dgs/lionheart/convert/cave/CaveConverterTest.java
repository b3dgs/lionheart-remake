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
package com.b3dgs.lionheart.convert.cave;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test {@link CaveConverter}: every cell of the table, the places and the objects of the old remake, the stage file and
 * the theme with its shift, the same bytes at each run.
 */
final class CaveConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Folder of the level. */
    private static final String FOLDER = "worlds/world-2/levels/2-3/";
    /** The theme. */
    private static final String THEME = "worlds/world-2/theme/2-3.json";
    /** Reader of the files. */
    private static final JsonReader READER = new JsonReader(8 * 1024 * 1024,
                                                            JsonReader.DEFAULT_MAX_DEPTH,
                                                            JsonReader.DEFAULT_MAX_STRING_LENGTH);

    /** The converted files. */
    private static Map<String, byte[]> files;
    /** The table of the map. */
    private static OriginalMap table;

    /**
     * Convert once.
     * 
     * @param folder The folder of the output.
     * @throws IOException If a file cannot be read or written.
     */
    @BeforeAll
    static void convert(@TempDir Path folder) throws IOException
    {
        files = convertInto(folder);
        table = CaveMap.read(CaveConverter.getFormats(ORIGINAL));
    }

    /**
     * Convert the cave.
     * 
     * @param folder The folder of the output.
     * @return The files by path.
     * @throws IOException If a file cannot be read or written.
     */
    private static Map<String, byte[]> convertInto(Path folder) throws IOException
    {
        final Output output = new Output(folder);
        new CaveConverter().convert(ORIGINAL, output);
        final Map<String, byte[]> converted = new TreeMap<>();
        for (final ResourceKey file : output.getFiles())
        {
            converted.put(file.path(), Files.readAllBytes(folder.resolve(file.path())));
        }
        return converted;
    }

    /**
     * Read the level.
     * 
     * @return The level.
     */
    private static Level level()
    {
        return LevelReader.read(READER.read(files.get(FOLDER + "level.json"), "level.json"), null, null);
    }

    /**
     * Read the records of the placement.
     * 
     * @return The records.
     */
    private static JsonArray records()
    {
        return READER.read(files.get(FOLDER + "placement.json"), "placement.json").asObject().get("objects").asArray();
    }

    /**
     * Get the content of a record: type, area, flags and parameters.
     * 
     * @param number The number of the record.
     * @return The content.
     */
    private static String describe(int number)
    {
        final JsonObject object = records().get(number - 1).asObject();
        assertEquals(number, object.get("record").asInt());
        final StringBuilder text = new StringBuilder().append(object.get("type").asInt()).append(':');
        for (final String name : List.of("area", "params"))
        {
            final JsonArray values = object.get(name).asArray();
            for (int i = 0; i < values.size(); i++)
            {
                text.append(' ').append(values.get(i).asDouble());
            }
            text.append(" /");
        }
        return text.append(' ').append(Integer.toHexString(object.get("flags").asInt())).toString();
    }

    /**
     * Test the files: no picture, and the same bytes at each run.
     * 
     * @param folder The folder of a second output.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testFiles(@TempDir Path folder) throws IOException
    {
        assertEquals("cave", new CaveConverter().getName());
        assertEquals(List.of(FOLDER + "level.json",
                             FOLDER + "placement.json",
                             FOLDER + "provenance.json",
                             FOLDER + "stage.json",
                             THEME),
                     List.copyOf(files.keySet()));
        convertInto(folder).forEach((path, bytes) -> assertArrayEquals(files.get(path), bytes, path));
    }

    /**
     * Test the level: 264 x 64 cells of the tileset of 2-2, the tile of each one, as many of each tile as the table.
     */
    @Test
    void testTiles()
    {
        final Level level = level();
        assertEquals(CaveMap.WIDTH, level.width());
        assertEquals(CaveMap.HEIGHT, level.height());
        final TileLayer layer = (TileLayer) level.layers().get(0);
        assertEquals("worlds/world-2/tilesets/2-1.json", layer.tileset().path());
        final Map<Integer, Integer> expected = new TreeMap<>();
        final Map<Integer, Integer> counts = new TreeMap<>();
        for (int ty = 0; ty < level.height(); ty++)
        {
            for (int tx = 0; tx < level.width(); tx++)
            {
                final int tile = table.tiles()[table.index(tx, level.height() - 1 - ty)];
                assertEquals(tile, layer.getTile(tx, ty), tx + "," + ty);
                expected.merge(Integer.valueOf(tile), Integer.valueOf(1), Integer::sum);
                counts.merge(Integer.valueOf(layer.getTile(tx, ty)), Integer.valueOf(1), Integer::sum);
            }
        }
        assertEquals(expected, counts);
    }

    /**
     * Test the marks: none but the floors of the cells of the ceiling that the spiders walk under, as in 2-2.
     */
    @Test
    void testMarks()
    {
        final TileLayer layer = (TileLayer) level().layers().get(0);
        int floors = 0;
        for (int ty = 0; ty < CaveMap.HEIGHT; ty++)
        {
            for (int tx = 0; tx < CaveMap.WIDTH; tx++)
            {
                final int marks = layer.getMarks(tx, ty);
                if (marks != 0)
                {
                    assertEquals(Marks.FLOOR | Marks.FLOOR_HALF, marks, tx + "," + ty);
                    assertEquals(0x10, table.grounds()[table.index(tx, CaveMap.HEIGHT - 1 - ty)], tx + "," + ty);
                    floors++;
                }
            }
        }
        assertEquals(42, floors);
        assertEquals(Marks.FLOOR | Marks.FLOOR_HALF, layer.getMarks(72, 37));
        assertEquals(0, layer.getMarks(75, 37));
    }

    /**
     * Test the places: the start at the first checkpoint of the old remake, three checkpoints in the order of the way,
     * the exit at the last one, that names its own level.
     */
    @Test
    void testPlaces()
    {
        final ObjectLayer layer = (ObjectLayer) level().layers().get(1);
        assertEquals(1, layer.entries().size());
        assertEquals("start", layer.entries().get(0).name());
        assertEquals(55.0, layer.entries().get(0).x());
        assertEquals(33.875, layer.entries().get(0).y());
        final List<LevelCheckpoint> checkpoints = layer.checkpoints();
        assertEquals(List.of("105.375 43.0", "163.375 43.0", "212.375 21.0"),
                     checkpoints.stream().map(point -> point.area().x() + " " + point.area().y()).toList());
        for (int i = 0; i < checkpoints.size(); i++)
        {
            assertEquals(i, checkpoints.get(i).order());
        }
        assertEquals(1, layer.exits().size());
        assertEquals(259.375, layer.exits().get(0).area().x());
        assertEquals(9.0, layer.exits().get(0).area().y());
        assertEquals(FOLDER + "level.json", layer.exits().get(0).level().path());
    }

    /**
     * Test a record of each kind: the parameters of world 2 that mean what the old remake gives.
     */
    @Test
    void testRecords()
    {
        assertEquals(123, records().size());
        assertEquals("12: 55.375 32.0 2.0 2.0 / 9999.0 / 4000", describe(1));
        assertEquals("12: 259.375 9.0 2.0 2.0 / -5.0 / 0", describe(5));
        assertEquals("28: 67.5 31.0 5.0 3.0 / 150.0 70.0 220.0 / 4000", describe(6));
        assertEquals("28: 253.5 8.0 5.0 3.0 / 150.0 70.0 250.0 / 2000", describe(7), "the guard of the exit");
        assertEquals("40: 16.0 35.0 1.0 1.0 / 0.0 / 0", describe(9));
        assertEquals("5: 7.0 35.0 1.0 1.0 / 0.0 / 0", describe(10));
        assertEquals("27: 70.5 36.0 1.0 1.0 / 11.0 0.0 24.0 10.0 / 4001", describe(25), "walk on the ceiling");
        assertEquals("27: 80.5 27.0 1.0 1.0 / 11.0 0.0 24.0 10.0 / 4000", describe(28), "walk on a slope");
        assertEquals("27: 80.75 27.0 1.0 1.0 / 11.0 0.0 24.0 10.0 / 4000", describe(29), "4 pixels further");
        assertEquals("27: 86.0 30.0 1.0 1.0 / 16.0 1.0 0.0 10.0 / 4000", describe(32), "still");
        assertEquals("27: 100.0 42.0 1.0 1.0 / 16.0 80.0 0.0 10.0 / 4000", describe(38), "waits and hunts");
        for (int i = 0; i < records().size(); i++)
        {
            final JsonObject object = records().get(i).asObject();
            if (object.get("type").asInt() == 39)
            {
                assertEquals("39: 199.0 36.0 1.0 2.0 / 0.0 / 0", describe(i + 1));
            }
        }
    }

    /**
     * Test the stage file: the actors of 2-2, its rules, its own level and theme, the same level in hard.
     */
    @Test
    void testStage()
    {
        final StageFile stage = StageFile.read(READER.read(files.get(FOLDER + "stage.json"), "stage.json"));
        assertEquals(THEME, stage.theme().path());
        assertEquals(FOLDER + "level.json", stage.level().path());
        assertEquals(13, stage.actors().size());
        assertEquals(3, stage.objects().size());
        assertEquals(17, stage.rules().heroLine());
        final String text = new String(files.get(FOLDER + "stage.json"), StandardCharsets.UTF_8);
        assertTrue(text.contains("\"music\": \"2-x\""), text);
        assertTrue(text.contains("\"levels\": \"hard\""), text);
        assertFalse(text.contains("loading"), text);
    }

    /**
     * Test the theme: the palette of 2_2, each row of the table of the tiles in the shift.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testTheme() throws IOException
    {
        final JsonObject root = READER.read(files.get(THEME), THEME).asObject();
        final JsonObject shift = root.get("tints").asObject().get("shift").asObject();
        final List<String[]> rows = Tables.rows(CaveConverter.getFormats(ORIGINAL).resolve(CaveTheme.COLORS));
        assertEquals(43, rows.size());
        assertEquals(rows.size(), shift.size());
        for (final String[] row : rows)
        {
            assertTrue(row[1].equalsIgnoreCase(shift.get(row[0].toLowerCase(java.util.Locale.ROOT)).asString()), row[0]);
        }
        assertEquals(5, root.get("tints").asObject().get("objects").asObject().size());

        final ThemeParts parts = ThemeParts.of(ThemeFile.read(root));
        assertEquals(0xDD99EE, parts.palette()[1]);
        assertEquals(0x665577, parts.palette()[ThemeColor.COLORS + 1], "765 at half brightness, by its own row");
        assertEquals(0x88BB88, parts.palette()[17], "kept, and the colour of the hit flash");
        assertEquals(17, parts.flash());
    }

    /**
     * Test the colours of the tables of the old remake: their register, and their rounding.
     */
    @Test
    void testColours()
    {
        assertEquals("131", CaveTheme.getSource("103010"));
        assertEquals("eca", CaveTheme.getSource("E0C0A1"));
        assertEquals("357", CaveTheme.round("305470"));
        assertTrue(CaveTheme.isNear("112", "203") && !CaveTheme.isNear("112", "312"));
    }

    /**
     * Test the refusals: a table of the map with a cell missing or out of its place, a stage file that is not one, an
     * object of the old remake that is not of the cave.
     * 
     * @param folder A folder.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testRefused(@TempDir Path folder) throws IOException
    {
        final Path file = folder.resolve(CaveMap.FILE);
        final List<String> lines = Files.readAllLines(CaveConverter.getFormats(ORIGINAL).resolve(CaveMap.FILE));
        Files.write(file, lines.subList(0, 10));
        assertThrows(IOException.class, () -> CaveMap.read(folder));
        java.util.Collections.swap(lines, 1, 2);
        Files.write(file, lines);
        assertThrows(IOException.class, () -> CaveMap.read(folder));

        final byte[] broken = "<stage>".getBytes(StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> CavePlaces.read(new ByteArrayInputStream(broken)));
        final byte[] other = "<stage><entity file=\"a/Frog.xml\" tx=\"1\" ty=\"1\"/></stage>".getBytes(StandardCharsets.UTF_8);
        final CavePlaces places = CavePlaces.read(new ByteArrayInputStream(other));
        assertThrows(IllegalArgumentException.class, () -> new CaveObjects(table, places));
    }

    /**
     * Test the objects against the old stage file: one record for each, and the table of the map not changed.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testObjects() throws IOException
    {
        final CavePlaces places = CavePlaces.load();
        final CaveObjects objects = new CaveObjects(table, places);
        assertEquals(places.checkpoints().size() + places.entities().size(), objects.getRecords().size());
        final Map<Integer, Integer> counts = new TreeMap<>();
        for (final Placement placed : objects.getRecords())
        {
            counts.merge(Integer.valueOf(placed.enemy()), Integer.valueOf(1), Integer::sum);
        }
        assertEquals(Map.of(CaveObjects.SPIDER, 60, CaveObjects.BIG_SPIDER, 3, CaveObjects.CRYSTAL, 46,
                            CaveObjects.SMALL_POTION, 5, CaveObjects.BIG_POTION, 1, CaveObjects.LIFE, 3,
                            CaveObjects.REVIVE, 5),
                     counts);
        assertFalse(table.sameCells(objects.getMap()), "the floors of the ceiling");
        assertArrayEquals(table.tiles(), objects.getMap().tiles());
    }
}
