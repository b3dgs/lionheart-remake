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
import com.b3dgs.lionheart.theme.ThemeBubbles;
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
        assertEquals(25, read("brush/blocks.json").get("blocks").asArray().size());
    }

    /**
     * Test the loading picture: copied as it is, with its golden frame, at the size of the loading pictures.
     *
     * @param folder The folder of the picture written.
     * @throws IOException If the picture cannot be written or read.
     */
    @Test
    void testLoading(@TempDir Path folder) throws IOException
    {
        final IndexedPicture source = IndexedPicture.read(SOURCE.resolve("loading.png"));
        final Path file = folder.resolve("loading.png");
        Files.write(file, files.get(WORLD + "theme/loading.png"));
        final IndexedPicture converted = IndexedPicture.read(file);
        assertEquals(320, converted.getWidth());
        assertEquals(169, converted.getHeight());
        for (int y = 0; y < source.getHeight(); y++)
        {
            for (int x = 0; x < source.getWidth(); x++)
            {
                assertEquals(source.get(x, y), converted.get(x, y), x + ", " + y);
            }
        }
        for (int i = 0; i < source.getPalette().length; i++)
        {
            assertEquals(source.getPalette()[i], converted.getPalette()[i], "colour " + i);
        }
    }

    /**
     * Test the waves and the bubbles of the quicksand: the pictures of {@code layers/} pixel by pixel, the index of each
     * pixel kept, in the colours of the converted {@code panel/waves.png}; the water of each theme names them and keeps
     * the colours of the surface of its theme.
     * 
     * @param folder A folder for the pictures to read.
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testWavesAndBubbles(@TempDir Path folder) throws IOException
    {
        final int[] waveColours =
        {
            0x116644, 0x004433, 0x002211
        };
        for (final String[] picture : new String[][]
        {
            {
                "waves", "theme/waves.png", "32", "112"
            },
            {
                "bubble", "theme/bubbles.png", "128", "16"
            }
        })
        {
            final IndexedPicture source = IndexedPicture.read(SOURCE.resolve("layers").resolve(picture[0] + ".png"));
            final Path file = folder.resolve(picture[0] + ".png");
            Files.write(file, files.get(WORLD + picture[1]));
            final IndexedPicture converted = IndexedPicture.read(file);
            assertEquals(Integer.parseInt(picture[2]), converted.getWidth(), picture[1]);
            assertEquals(Integer.parseInt(picture[3]), converted.getHeight(), picture[1]);
            for (int i = 0; i < waveColours.length; i++)
            {
                assertEquals(waveColours[i], converted.getPalette()[i + 1] & 0xFFFFFF, picture[1] + " " + i);
            }
            for (int y = 0; y < source.getHeight(); y++)
            {
                for (int x = 0; x < source.getWidth(); x++)
                {
                    assertEquals(source.get(x, y), converted.get(x, y), picture[1] + " " + x + ", " + y);
                }
            }
        }
        for (final String theme : DesertStage.THEMES)
        {
            final ThemeParts parts = ThemeParts.of(ThemeFile.read(read("theme/d-1-" + theme + ".json")));
            assertEquals(WORLD + "theme/waves.png", parts.water().waves(), theme);
            assertEquals(new ThemeBubbles(WORLD + "theme/bubbles.png", 37, 200, 7, -3), parts.water().bubbles(), theme);
            final String[] waves = ThemeColours.read(SOURCE, theme).colours("waves");
            for (int i = 0; i < waves.length; i++)
            {
                assertEquals(ThemeColor.parse(waves[i]), parts.water().surface()[i], theme + " " + i);
            }
        }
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

    /**
     * Test the records of the monsters of each stage against its file of objects: the object of the set, the type, the
     * top left corner of the picture from the middle and the ground of the file, the ends of the walks; the set of the
     * stage files.
     * 
     * @param stage The stage.
     * @param file The name of its files in {@code original/desert}.
     * @param height The height of its map, cells.
     * @throws IOException If a file cannot be read.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "d-1, stage-1, 20", "d-2, stage-2, 28", "d-e, stage-boss, 16"
    })
    void testRecords(String stage, String file, int height) throws IOException
    {
        final JsonArray records = read("levels/" + stage + "/placement.json").get("objects").asArray();
        final List<String[]> monsters = new ArrayList<>();
        for (final String[] row : Tables.rows(SOURCE.resolve(file + "-objects.tsv")))
        {
            if (List.of("scarab", "scorpion", "worm", "vulture", "boss").contains(row[0]))
            {
                monsters.add(row);
            }
        }
        assertEquals(monsters.size(), records.size());
        final Map<String, int[]> kinds = Map.of("scarab",
                                                new int[]
                                                {
                                                    0, 3, 24, 27
                                                },
                                                "scorpion",
                                                new int[]
                                                {
                                                    1, 105, 48, 62
                                                },
                                                "worm",
                                                new int[]
                                                {
                                                    3, 106, 40, 76
                                                },
                                                "vulture",
                                                new int[]
                                                {
                                                    4, 107, 48, 40
                                                },
                                                "boss",
                                                new int[]
                                                {
                                                    7, 108, 0, 0
                                                });
        for (int i = 0; i < records.size(); i++)
        {
            final JsonObject placed = records.get(i).asObject();
            final String[] row = monsters.get(i);
            final int[] kind = kinds.get(row[0]);
            assertEquals(i + 1, placed.get("record").asInt());
            assertEquals(kind[0], placed.get("enemy").asInt());
            assertEquals(kind[1], placed.get("type").asInt());
            final JsonArray area = placed.get("area").asArray();
            final JsonArray params = placed.get("params").asArray();
            final boolean scarab = "scarab".equals(row[0]);
            final int middle = Integer.parseInt(row[scarab ? 3 : 1]);
            assertEquals(middle - kind[2], area.get(0).asDouble() * CELL, 1.0E-9, row[0]);
            assertEquals(Integer.parseInt(row[2]) - kind[3], (height - area.get(1).asDouble() - 1.0) * CELL, 1.0E-9);
            if (scarab)
            {
                assertEquals((Integer.parseInt(row[4]) - kind[2]) / CELL, params.get(1).asInt());
                assertEquals(0, (Integer.parseInt(row[4]) - kind[2]) % CELL);
                assertEquals(0, (middle - kind[2]) % CELL);
            }
            else if ("scorpion".equals(row[0]))
            {
                assertEquals(Integer.parseInt(row[3]), params.get(1).asInt());
                assertEquals(Integer.parseInt(row[4]), params.get(2).asInt());
            }
        }
        final JsonObject actors = read("levels/" + stage + "/stage.json").get("actors").asObject();
        assertEquals(WORLD + "sprites/striker-type.json", actors.get("1").asString());
        assertEquals(WORLD + "sprites/explosion-2-type.json",
                     read("levels/" + stage + "/stage.json").get("objects").asObject().get("explosion-small").asString());
    }

    /**
     * Get a pixel of a cell of a sheet.
     * 
     * @param sheet The picture of the sheet.
     * @param width The width of a cell.
     * @param height The height of a cell.
     * @param cell The number of the cell.
     * @param x The column in the cell.
     * @param y The row in the cell.
     * @return The index of the pixel.
     */
    private static int getPixel(IndexedPicture sheet, int width, int height, int cell, int x, int y)
    {
        final int columns = sheet.getWidth() / width;
        return sheet.get(cell % columns * width + x, cell / columns * height + y);
    }

    /**
     * Test the sheets of the monsters: each strip looking left, then the same pictures turned to the right, in the
     * colours of the tiles; the explosions of world 1 with their colour numbers, from the original game.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testSheets() throws IOException
    {
        final Path folder = Files.createTempDirectory("desert-sheets");
        final Path png = folder.resolve("striker.png");
        Files.write(png, files.get(WORLD + "sprites/striker.png"));
        final IndexedPicture sheet = IndexedPicture.read(png);
        final IndexedPicture strike = IndexedPicture.read(SOURCE.resolve("monsters/scorpion-strike.png"));
        assertEquals(4 * 96, sheet.getWidth());
        assertEquals(7 * 64, sheet.getHeight(), "28 pictures, no empty cell");
        for (int y = 0; y < 64; y++)
        {
            for (int x = 0; x < strike.getWidth(); x++)
            {
                assertEquals(strike.get(x, y), getPixel(sheet, 96, 64, 2 * 8 + x / 96, x % 96, y));
                assertEquals(strike.get(x, y), getPixel(sheet, 96, 64, 2 * 8 + 6 + x / 96, 95 - x % 96, y));
            }
        }
        final JsonObject animations = read("sprites/striker.json").get("animations").asObject();
        assertEquals(2 * 8 + 6, animations.get("atck").asObject().get("frames").asArray().get(0).asInt());
        assertEquals(2 * 8, animations.get("atck-2").asObject().get("frames").asArray().get(0).asInt());
        final JsonArray sink = read("sprites/lurker.json").get("animations").asObject().get("sink").asObject()
                                                                       .get("frames").asArray();
        assertEquals(6 + 5, sink.get(0).asInt());
        assertEquals(6, sink.get(5).asInt());
        final Path explosion = folder.resolve("explosion.png");
        Files.write(explosion, files.get(WORLD + "sprites/explosion.png"));
        final IndexedPicture big = IndexedPicture.read(explosion);
        final IndexedPicture source = IndexedPicture.read(ORIGINAL.resolve("objects/1_x/29.png"));
        assertEquals(4 * 32, big.getWidth());
        for (int y = 0; y < 32; y++)
        {
            for (int x = 0; x < 32; x++)
            {
                final int expected = source.isTransparent(33 + x, y) ? 0 : source.get(33 + x, y);
                assertEquals(expected, big.get(32 + x, y));
            }
        }
        final JsonObject provenance = read("sprites/provenance.json").get("files").asObject();
        assertEquals("LicenseRef-Thalion-Lionheart",
                     provenance.get("explosion.png").asObject().get("license").asString());
        assertEquals("GPL-3.0-or-later", provenance.get("striker.png").asObject().get("license").asString());
    }

    /**
     * Test the sheets of the boss (docs/remake/desert.md, "Boss"): each part its pictures looking left, then turned to
     * the right; each move of {@code animations.tsv} an animation of the pictures and an offset of the corner of each
     * frame, part 1 as the table, part 0 mirrored ({@code -x - width}); the death a picture each 2 steps, the stand
     * and the walk again and again; the box of the skull following it, shifted 2 pixels looking right so that it is
     * mirrored.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testBossSheets() throws IOException
    {
        final Map<String, String[]> parts = new HashMap<>();
        for (final String[] row : Tables.rows(SOURCE.resolve("boss/parts.tsv")))
        {
            parts.put(row[0], row);
        }
        assertEquals(14, parts.size());
        int rows = 0;
        for (final String[] row : Tables.rows(SOURCE.resolve("boss/animations.tsv")))
        {
            final String[] part = parts.get(row[0]);
            final int width = Integer.parseInt(part[1]);
            final int count = Integer.parseInt(part[3]);
            final JsonObject animations = read("sprites/boss-" + row[0] + ".json").get("animations").asObject();
            final JsonObject offsets = read("sprites/boss-" + row[0] + "-offsets.json").get("animations").asObject();
            final String[] pictures = row[2].split(" ");
            final String[] places = row[3].split(" ");
            final JsonArray left = animations.get(row[1] + "-2").asObject().get("frames").asArray();
            final JsonArray right = animations.get(row[1]).asObject().get("frames").asArray();
            final JsonArray leftPlaces = offsets.get(row[1] + "-2").asObject().get("offsets").asArray();
            final JsonArray rightPlaces = offsets.get(row[1]).asObject().get("offsets").asArray();
            assertEquals(pictures.length, left.size());
            for (int i = 0; i < pictures.length; i++)
            {
                final String[] place = places[i].split(",");
                assertEquals(Integer.parseInt(pictures[i]), left.get(i).asInt());
                assertEquals(count + Integer.parseInt(pictures[i]), right.get(i).asInt());
                assertEquals(Integer.parseInt(place[0]), leftPlaces.get(i).asArray().get(0).asInt());
                assertEquals(Integer.parseInt(place[1]), leftPlaces.get(i).asArray().get(1).asInt());
                assertEquals(-Integer.parseInt(place[0]) - width, rightPlaces.get(i).asArray().get(0).asInt());
                assertEquals(Integer.parseInt(place[1]), rightPlaces.get(i).asArray().get(1).asInt());
            }
            final double duration = "die".equals(row[1]) ? 0.04 : 0.02;
            assertEquals(duration, animations.get(row[1]).asObject().get("frameDuration").asDouble(), 1.0E-9);
            final boolean loop = "stand".equals(row[1]) || "walk".equals(row[1]);
            assertEquals(loop ? "loop" : "once", animations.get(row[1]).asObject().get("loop").asString());
            if ("skull".equals(row[0]))
            {
                final JsonObject head = read("sprites/boss-head-offsets.json").get("animations").asObject();
                final JsonArray shifted = head.get(row[1]).asObject().get("offsets").asArray();
                assertEquals(rightPlaces.get(0).asArray().get(0).asInt() + 2, shifted.get(0).asArray().get(0).asInt());
            }
            rows++;
        }
        assertEquals(14 * 8, rows);
    }

    /**
     * Test the claws of the boss (docs/remake/desert.md, "Boss"): the sheet of the hand, its pictures looking left then
     * mirrored; the box of each claw, 24 wide, 20 pixels from the point of its hand on the claws.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testBossClaws() throws IOException
    {
        final Path folder = Files.createTempDirectory("desert-boss");
        final Path png = folder.resolve("hand.png");
        Files.write(png, files.get(WORLD + "sprites/boss-hand.png"));
        final IndexedPicture sheet = IndexedPicture.read(png);
        final IndexedPicture hand = IndexedPicture.read(SOURCE.resolve("boss/hand.png"));
        assertEquals(8 * 48, sheet.getWidth());
        assertEquals(4 * 48, sheet.getHeight());
        for (int y = 0; y < 48; y++)
        {
            for (int x = 0; x < hand.getWidth(); x++)
            {
                assertEquals(hand.get(x, y), getPixel(sheet, 48, 48, x / 48, x % 48, y));
                assertEquals(hand.get(x, y), getPixel(sheet, 48, 48, 16 + x / 48, 47 - x % 48, y));
            }
        }
        final BossFiles.Part part = new BossFiles.Part("hand", 48, 48, 16, 24, 24, hand);
        final int[][] tips = BossFiles.getTips(part);
        for (int p = 0; p < tips.length; p++)
        {
            assertEquals(20.0, Math.hypot(tips[p][0] - 24.0, tips[p][1] - 24.0), 1.0);
            int claws = 0;
            for (int y = tips[p][1] - 12; y < tips[p][1] + 12; y++)
            {
                for (int x = tips[p][0] - 12; x < tips[p][0] + 12; x++)
                {
                    if (x >= 0 && x < 48 && y >= 0 && y < 48 && !hand.isTransparent(p * 48 + x, y))
                    {
                        claws++;
                    }
                }
            }
            assertTrue(claws > 60, "the box is on the claws of picture " + p);
        }
        final JsonObject claw = read("sprites/boss-claw-offsets.json").get("animations").asObject();
        final JsonArray standLeft = claw.get("stand-2").asObject().get("offsets").asArray();
        assertEquals(20, standLeft.size());
    }

    /**
     * Test the stage of the boss (docs/remake/desert.md, "Boss"): the set of the stage of the boss, the values of the
     * type file of its head and the provenance of its pictures.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testBossStage() throws IOException
    {
        final JsonObject actors = read("levels/d-e/stage.json").get("actors").asObject();
        assertEquals(25, actors.size());
        assertEquals(WORLD + "sprites/crumbling-boss-type.json", actors.get("7").asString());
        assertEquals(WORLD + "sprites/boss-foot-far-type.json", actors.get("8").asString());
        assertEquals(WORLD + "sprites/boss-skull-type.json", actors.get("19").asString());
        assertEquals(WORLD + "sprites/boss-claw-type.json", actors.get("23").asString());
        assertEquals(WORLD + "sprites/lobbed-shot-type.json", actors.get("24").asString());
        assertEquals(7, read("levels/d-1/stage.json").get("actors").asObject().size());
        final JsonObject values = READER.read(Files.readAllBytes(Path.of("..",
                                                                         "game/src/main/resources",
                                                                         WORLD,
                                                                         "sprites/crumbling-boss-type.json")),
                                              "head")
                                        .asObject()
                                        .get("values")
                                        .asObject();
        assertEquals(8, values.get("parts").asArray().get(0).asInt());
        assertEquals(23, values.get("parts").asArray().get(1).asInt());
        assertEquals(24, values.get("shotEnemy").asInt());
        final JsonObject provenance = read("sprites/provenance.json").get("files").asObject();
        assertEquals("GPL-3.0-or-later", provenance.get("boss-skull.png").asObject().get("license").asString());
    }
}
