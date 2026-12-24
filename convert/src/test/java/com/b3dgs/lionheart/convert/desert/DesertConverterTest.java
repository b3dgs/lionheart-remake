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
package com.b3dgs.lionheart.convert.desert;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Tables;
import com.b3dgs.lionheart.convert.level.Ground;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test {@link DesertConverter}: each stage against its grounds, each tile against {@code tiles.tsv}, for each of the
 * nine themes the sky and the tiles of each column of the map against the lists, line by line, and the same bytes at
 * each run.
 */
final class DesertConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The files of the Desert. */
    private static final Path SOURCE = ORIGINAL.resolve("desert");
    /** Folder of the world. */
    private static final String WORLD = "worlds/desert/";
    /** Size of a cell, pixels. */
    private static final int CELL = 16;
    /** Entries of a list before the line 0 of the map. */
    private static final int LIST_OFFSET = 16;
    /** Reader of the files. */
    private static final JsonReader READER = new JsonReader(8 * 1024 * 1024,
                                                            JsonReader.DEFAULT_MAX_DEPTH,
                                                            JsonReader.DEFAULT_MAX_STRING_LENGTH);

    /** The converted files. */
    private static Map<String, byte[]> files;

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
    }

    /**
     * Convert the world.
     * 
     * @param folder The folder of the output.
     * @return The files by path.
     * @throws IOException If a file cannot be read or written.
     */
    private static Map<String, byte[]> convertInto(Path folder) throws IOException
    {
        final Output output = new Output(folder);
        new DesertConverter().convert(ORIGINAL, output);
        final Map<String, byte[]> converted = new TreeMap<>();
        for (final ResourceKey file : output.getFiles())
        {
            converted.put(file.path(), Files.readAllBytes(folder.resolve(file.path())));
        }
        return converted;
    }

    /**
     * Read a converted file.
     * 
     * @param path The path in the world.
     * @return Its root.
     */
    private static JsonObject read(String path)
    {
        return READER.read(files.get(WORLD + path), path).asObject();
    }

    /**
     * Read the collision of each tile of the converted tileset.
     * 
     * @return The collision by tile, {@code [slope left x 16, slope right x 16, sides, marks]}, a tile without entry
     *         absent.
     */
    private static Map<Integer, int[]> readTileset()
    {
        final Map<Integer, int[]> tiles = new HashMap<>();
        final JsonArray array = read("tilesets/desert.json").get("tiles").asArray();
        for (int i = 0; i < array.size(); i++)
        {
            final JsonObject tile = array.get(i).asObject();
            int sides = 0;
            if (tile.has("sides"))
            {
                final JsonArray names = tile.get("sides").asArray();
                for (int j = 0; j < names.size(); j++)
                {
                    sides |= getSide(names.get(j).asString());
                }
            }
            int marks = 0;
            if (tile.has("marks"))
            {
                final JsonArray numbers = tile.get("marks").asArray();
                for (int j = 0; j < numbers.size(); j++)
                {
                    marks |= 1 << numbers.get(j).asInt();
                }
            }
            final boolean slope = tile.has("collision");
            tiles.put(Integer.valueOf(tile.get("tile").asInt()), new int[]
            {
                slope ? (int) Math.round(tile.get("slopeLeft").asDouble() * CELL) : -1,
                slope ? (int) Math.round(tile.get("slopeRight").asDouble() * CELL) : -1,
                sides,
                marks
            });
        }
        return tiles;
    }

    /**
     * Get the bit of a side.
     * 
     * @param name The name of the side.
     * @return The bit of {@link Ground}.
     */
    private static int getSide(String name)
    {
        return switch (name)
        {
            case "left" -> Ground.SIDE_LEFT;
            case "right" -> Ground.SIDE_RIGHT;
            case "top" -> Ground.TOP;
            case "bottom" -> Ground.BOTTOM;
            default -> throw new AssertionError(name);
        };
    }

    /**
     * Get a ground in the form of the tileset.
     * 
     * @param ground The ground.
     * @param marks The marks.
     * @return The collision, {@code [slope left x 16, slope right x 16, sides, marks]}.
     */
    private static int[] getCollision(Ground ground, int marks)
    {
        return new int[]
        {
            ground.slope() ? (int) Math.round(ground.left() * CELL) : -1,
            ground.slope() ? (int) Math.round(ground.right() * CELL) : -1,
            ground.sides(),
            marks
        };
    }

    /**
     * Test each tile of the tileset against {@code tiles.tsv}: the collision of its ground byte, its flags as marks;
     * the picture, 20 tiles per row, the tile 0 empty.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTiles() throws IOException
    {
        final Map<Integer, int[]> tiles = readTileset();
        final List<String[]> rows = Tables.rows(SOURCE.resolve("tiles.tsv"));
        assertEquals(1186, rows.size());
        int damaging = 0;
        for (final String[] row : rows)
        {
            final int tile = Integer.parseInt(row[0]);
            final int value = Integer.parseInt(row[5], 16);
            final int[] expected = getCollision(Ground.decode(value & 0xFF), value >> 8);
            final int[] actual = tiles.getOrDefault(Integer.valueOf(tile), getCollision(Ground.decode(0), 0));
            assertArrayEquals(expected, actual, "tile " + tile + " " + row[1]);
            damaging += (value >> 8) == Marks.DAMAGING ? 1 : 0;
        }
        assertEquals(12, damaging, "the thorns");
        final IndexedPicture picture = IndexedPicture.read(SOURCE.resolve("tiles.png"));
        assertEquals(20 * CELL, picture.getWidth());
        for (int y = 0; y < CELL; y++)
        {
            for (int x = 0; x < CELL; x++)
            {
                assertTrue(picture.isTransparent(x, y));
            }
        }
        assertEquals(WORLD + "tilesets/desert.png", read("tilesets/desert.json").get("image").asString());
    }

    /**
     * Test the cells of each stage against its file of grounds: the collision of the tile, and the walls of the first
     * and of the last column, the only cells whose ground differs from their tile, as marks.
     * 
     * @param stage The stage.
     * @param file The name of its files in {@code original/desert}.
     * @param width Its width, tiles.
     * @param height Its height, tiles.
     * @throws IOException If a file cannot be read.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, stage-1, 112, 20", "d-2, stage-2, 128, 28", "d-e, stage-boss, 36, 16"
    })
    void testStages(String stage, String file, int width, int height) throws IOException
    {
        final Map<Integer, int[]> tiles = readTileset();
        final TileLayer layer = readLevel(stage).getTileLayer("ground");
        final CellGrid cells = CellGrid.read(SOURCE.resolve(file + ".tsv"), CellGrid.DECIMAL);
        final CellGrid grounds = CellGrid.read(SOURCE.resolve(file + "-ground.tsv"), CellGrid.HEXADECIMAL);
        assertEquals(width, layer.width());
        assertEquals(height, layer.height());
        int walls = 0;
        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                final int tile = layer.getTile(x, height - 1 - y);
                final int expectedTile = cells.get(x, y);
                assertEquals(expectedTile == 0 ? StageFiles.EMPTY : expectedTile, tile);
                final int[] collision = tiles.getOrDefault(Integer.valueOf(Math.max(0, tile)),
                                                           getCollision(Ground.decode(0), 0))
                                             .clone();
                final int marks = layer.getMarks(x, height - 1 - y);
                if ((marks & Marks.WALL_LEFT) != 0)
                {
                    collision[2] |= Ground.SIDE_LEFT;
                    walls++;
                }
                if ((marks & Marks.WALL_RIGHT) != 0)
                {
                    collision[2] |= Ground.SIDE_RIGHT;
                    walls++;
                }
                assertArrayEquals(getCollision(Ground.decode(grounds.get(x, y)), collision[3]),
                                  collision,
                                  stage + " cell " + x + ", " + y);
            }
        }
        assertEquals(2 * height, walls, "a wall in each cell of both ends");
    }

    /**
     * Read a converted level.
     * 
     * @param stage The stage.
     * @return The level.
     */
    private static Level readLevel(String stage)
    {
        return LevelReader.read(read("levels/" + stage + "/level.json"), null, null);
    }

    /**
     * Test each of the nine themes against the lists of its folder, line by line: the two colours of the sky at each
     * entry, and the colour of each pixel of the tiles in each column of the map, the register of the pixel in the
     * picture of the tiles taking the value of its list at the line of the map.
     * 
     * @param stage The stage.
     * @param file The name of its files in {@code original/desert}.
     * @param list The suffix of its list.
     * @throws IOException If a file cannot be read.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, stage-1, 1", "d-2, stage-2, 2", "d-e, stage-boss, boss"
    })
    void testThemes(String stage, String file, String list) throws IOException
    {
        final IndexedPicture picture = IndexedPicture.read(SOURCE.resolve("tiles.png"));
        final CellGrid cells = CellGrid.read(SOURCE.resolve(file + ".tsv"), CellGrid.DECIMAL);
        for (final String theme : DesertStage.THEMES)
        {
            final ThemeParts parts = ThemeParts.of(ThemeFile.read(read("theme/" + stage + "-" + theme + ".json")));
            for (final String[] row : Tables.rows(SOURCE.resolve(theme).resolve("sky.tsv")))
            {
                final int entry = Integer.parseInt(row[0]);
                assertEquals(ThemeColor.parse(row[1]), parts.sky().color(entry, SkyColor.FIRST), theme + " " + entry);
                assertEquals(ThemeColor.parse(row[2]), parts.sky().color(entry, SkyColor.SECOND), theme + " " + entry);
            }
            final ThemeColours colours = ThemeColours.read(SOURCE, theme);
            final Map<Integer, String[]> entries = colours.list("FOR-" + list);
            assertEquals(cells.height() * CELL, entries.size(), theme);
            int compared = 0;
            for (int line = 0; line < cells.height() * CELL; line++)
            {
                final int[] registers = parts.palette().clone();
                parts.foreground().applyBefore(line + 1, registers);
                final int[] expected = new int[registers.length];
                for (int index = 1; index <= 6; index++)
                {
                    final String listed = getListed(entries, index, line + LIST_OFFSET);
                    expected[index] = ThemeColor.parse(listed == null ? colours.colours("tiles_0")[index - 1] : listed);
                }
                for (int x = 0; x < cells.width() * CELL; x++)
                {
                    final int tile = cells.get(x / CELL, line / CELL);
                    final int index = picture.get(tile % TileTable.COLUMNS * CELL + x % CELL,
                                                  tile / TileTable.COLUMNS * CELL + line % CELL);
                    if (tile > 0 && index >= 1 && index <= 6)
                    {
                        assertEquals(expected[index], registers[index], theme + " line " + line + ", column " + x);
                        compared++;
                    }
                }
            }
            assertTrue(compared > cells.width() * CELL, compared + " pixels");
        }
    }

    /**
     * Get the value of a colour of a list at an entry: the one of its last entry at or before it.
     * 
     * @param entries The entries of the list.
     * @param color The colour number.
     * @param entry The entry.
     * @return The value.
     */
    private static String getListed(Map<Integer, String[]> entries, int color, int entry)
    {
        String value = null;
        for (final Map.Entry<Integer, String[]> listed : entries.entrySet())
        {
            if (listed.getKey().intValue() <= entry && Integer.parseInt(listed.getValue()[0]) == color)
            {
                value = listed.getValue()[1];
            }
        }
        return value;
    }

    /**
     * Test the stage files: the theme of each stage, the music of the two stages and the loading picture of the first.
     */
    @Test
    void testStageFiles()
    {
        final List<String> themes = new ArrayList<>();
        for (final DesertStage stage : DesertStage.ALL)
        {
            final StageFile file = StageFile.read(read("levels/" + stage.name() + "/stage.json"));
            themes.add(file.theme().path());
            assertEquals(10, file.rules().world());
        }
        assertEquals(List.of(WORLD + "theme/d-1-dawn.json", WORLD + "theme/d-2-day.json", WORLD + "theme/d-e-dusk.json"),
                     themes);
        final StageFile first = StageFile.read(read("levels/d-1/stage.json"));
        assertEquals("desert", first.rules().music());
        assertEquals(0, first.rules().song());
        assertEquals("desert", StageFile.read(read("levels/d-2/stage.json")).rules().music());
        assertTrue(files.containsKey(WORLD + "theme/loading.png"));
        assertFalse(read("brush/blocks.json").get("blocks").asArray().size() == 0);
        assertEquals(25, read("brush/blocks.json").get("blocks").asArray().size());
    }

    /**
     * Test that a second run writes the same bytes.
     * 
     * @param folder The folder of the output.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path folder) throws IOException
    {
        final Map<String, byte[]> again = convertInto(folder);
        assertEquals(files.keySet(), again.keySet());
        for (final Map.Entry<String, byte[]> file : files.entrySet())
        {
            assertArrayEquals(file.getValue(), again.get(file.getKey()), file.getKey());
        }
    }
}
