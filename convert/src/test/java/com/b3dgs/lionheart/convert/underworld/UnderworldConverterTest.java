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
package com.b3dgs.lionheart.convert.underworld;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.WorldFile;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeFile;
import com.b3dgs.lionheart.theme.ThemeList;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test {@link UnderworldConverter}: the maps against the pictures of the old remake, the collision, the places, the
 * records, the colours, the themes and the same bytes at each run.
 */
final class UnderworldConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The files of the old remake. */
    private static final Path OLD = ORIGINAL.resolve("underworld");
    /** Folder of the world. */
    private static final String WORLD = "worlds/underworld/";
    /** Colour of a cell without tile in the pictures of the maps. */
    private static final int HOLE = 0x008080;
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
        new UnderworldConverter().convert(ORIGINAL, output);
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
     * Test the reader of the maps against the pictures of the old remake, pixel by pixel. The picture has its own
     * colour where the map has no tile, and the transparent colour of the sheet in the holes of a tile.
     * 
     * @param name The map.
     * @param width Its width, tiles.
     * @param height Its height, tiles.
     * @throws IOException If a file cannot be read.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "veteran/stage1, 249, 40", "veteran/stage2, 128, 16", "veteran/stage3, 36, 13",
        "beginner/stage1, 166, 32", "beginner/stage2, 64, 16", "beginner/stage3, 36, 13"
    })
    void testMaps(String name, int width, int height) throws IOException
    {
        final OldMap map = OldMap.read(OLD.resolve("level/" + name + ".lvl"));
        assertEquals(width, map.width());
        assertEquals(height, map.height());
        final java.awt.image.BufferedImage picture = javax.imageio.ImageIO.read(OLD.resolve("level/" + name + ".png")
                                                                                   .toFile());
        assertEquals(width * OldMap.TILE, picture.getWidth());
        assertEquals(height * OldMap.TILE, picture.getHeight());
        final IndexedPicture sheet = IndexedPicture.read(OLD.resolve("level/0.png"));
        int different = 0;
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                final int tile = map.get(x / OldMap.TILE, height - 1 - y / OldMap.TILE);
                if (getPixel(sheet, tile, x % OldMap.TILE, y % OldMap.TILE) != (picture.getRGB(x, y) & 0xFFFFFF))
                {
                    different++;
                }
            }
        }
        assertEquals(0, different, "different pixels");
    }

    /**
     * Get a pixel of a tile.
     * 
     * @param sheet The sheet of the old remake.
     * @param tile The tile of a map.
     * @param x The column in the tile.
     * @param y The row in the tile.
     * @return The colour, {@link #HOLE} for none.
     */
    private static int getPixel(IndexedPicture sheet, int tile, int x, int y)
    {
        final int columns = sheet.getWidth() / OldMap.TILE;
        final int px = (tile - 1) % columns * OldMap.TILE + x;
        final int py = (tile - 1) / columns * OldMap.TILE + y;
        return tile == OldMap.EMPTY ? HOLE : sheet.getPalette()[sheet.get(px, py)];
    }

    /**
     * Test that a file that is not a map is refused.
     * 
     * @param folder The folder of the files.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testRefusedMaps(@TempDir Path folder) throws IOException
    {
        final byte[] map = Files.readAllBytes(OLD.resolve("level/veteran/stage3.lvl"));
        final Path file = folder.resolve("map.lvl");
        final int[] places = {1, 4, 13, 17, 20, map.length - 1};
        for (final int place : places)
        {
            final byte[] wrong = map.clone();
            wrong[place] = 125;
            Files.write(file, wrong);
            assertThrows(IOException.class, () -> OldMap.read(file), "byte " + place);
        }
        Files.write(file, java.util.Arrays.copyOf(map, map.length - 1));
        assertThrows(IOException.class, () -> OldMap.read(file));
        Files.write(file, map);
        assertEquals(OldMap.read(file), OldMap.read(file));
    }

    /**
     * Test the tiles of the levels: those of the maps, shifted by one, in the tileset of 20 columns with an empty first
     * cell, in colours of 12 bits.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTiles() throws IOException
    {
        final OldMap map = OldMap.read(OLD.resolve("level/veteran/stage1.lvl"));
        final TileLayer layer = (TileLayer) readLevel("u-1").layers().get(0);
        for (int ty = 0; ty < map.height(); ty++)
        {
            for (int tx = 0; tx < map.width(); tx++)
            {
                assertEquals(map.get(tx, ty), layer.getTile(tx, ty));
            }
        }
        final IndexedPicture source = IndexedPicture.read(OLD.resolve("level/0.png"));
        final IndexedPicture sheet = OldSheets.drawTiles(source);
        assertEquals(320, sheet.getWidth());
        assertEquals(768, sheet.getHeight());
        assertTrue(sheet.isTransparent(0, 0));
        assertEquals(source.get(16, 0), sheet.get(32, 0));
        assertEquals(source.get(5 * 16 + 3, 16 + 4), sheet.get(3, 16 + 4), "the tile 19 is the cell 20");
        for (final int color : sheet.getPalette())
        {
            assertEquals(OldColours.convert(color), color);
        }
        assertEquals(953 / 20 + 1, read("tilesets/u-1.json").get("rows").asInt());
    }

    /**
     * Test the collision of the tiles: a tile of each group, by its number in the old remake.
     * 
     * @param tile The number.
     * @param left The height of its floor at the left, sixteenths, {@code -99} for no floor inside the cell.
     * @param right The height at the right.
     * @param sides The solid sides.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "457, 8, 8, ''", "535, -99, -99, top", "470, -8, 8, ''", "481, 8, 24, ''", "445, 8, -8, ''",
        "301, 24, 8, ''", "197, -99, -99, bottom", "333, -99, -99, left", "232, -99, -99, right",
        "196, -99, -99, left bottom", "238, -99, -99, right bottom"
    })
    void testCollision(int tile, int left, int right, String sides)
    {
        final JsonArray tiles = read("tilesets/u-1.json").get("tiles").asArray();
        assertEquals(139, tiles.size());
        JsonObject found = null;
        for (int i = 0; i < tiles.size(); i++)
        {
            if (tiles.get(i).asObject().get("tile").asInt() == tile + 1)
            {
                found = tiles.get(i).asObject();
            }
        }
        if (left == -99)
        {
            assertFalse(found.has("collision"));
            final JsonArray solid = found.get("sides").asArray();
            final StringBuilder names = new StringBuilder();
            for (int i = 0; i < solid.size(); i++)
            {
                names.append(i == 0 ? "" : " ").append(solid.get(i).asString());
            }
            assertEquals(sides, names.toString());
        }
        else
        {
            assertEquals("slope", found.get("collision").asString());
            assertEquals(left / 16.0, found.get("slopeLeft").asDouble());
            assertEquals(right / 16.0, found.get("slopeRight").asDouble());
        }
    }

    /**
     * Test the places: the start and the checkpoints one tile left of the hero and 46 pixels over his feet, the areas
     * where his feet count, the exits.
     */
    @Test
    void testPlaces()
    {
        final ObjectLayer first = (ObjectLayer) readLevel("u-1").layers().get(1);
        assertEquals(5.0, first.entries().get(0).x());
        assertEquals(26.5 + 46.0 / 16.0, first.entries().get(0).y());
        assertEquals(List.of(72.0, 172.0), first.checkpoints().stream().map(LevelCheckpoint::restartX).toList());
        assertEquals(73.0, first.checkpoints().get(0).area().x());
        assertEquals(4.0, first.checkpoints().get(0).area().width());
        assertEquals(26.5 - 4.0 + 3.5, first.checkpoints().get(0).area().y());
        assertEquals(new ResourceKey(WORLD + "levels/u-2/level.json"), first.exits().get(0).level());
        final ObjectLayer second = (ObjectLayer) readLevel("u-2").layers().get(1);
        assertEquals(15.5, second.exits().get(0).area().y());
        assertEquals(0.5, second.exits().get(0).area().height());
        assertTrue(((ObjectLayer) readLevel("u-e").layers().get(1)).exits().isEmpty());
    }

    /**
     * Test a record of each kind: its actor, its type, its area and its parameters.
     * 
     * @param stage The stage.
     * @param number The number of the record.
     * @param enemy The number of its actor.
     * @param type Its type.
     * @param area Its area.
     * @param flags Its flags.
     * @param params Its parameters.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 1, 6, 5, 16.0 36.0 1.0 1.0, 0, 0", "u-1, 13, 9, 40, 115.0 30.0 1.0 1.0, 0, 0",
        "u-1, 14, 8, 39, 114.0 24.0 1.0 2.0, 0, 0", "u-1, 33, 0, 27, 38.75 29.0 1.0 1.0, 16384, 6 0 8 10",
        "u-1, 36, 2, 102, 30.0 17.0 6.0 4.0, 8192, 80 80 20", "u-1, 37, 1, 102, 39.0 19.0 2.0 2.0, 8192, 80 80 20",
        "u-1, 38, 0, 27, 52.0 30.0 1.0 1.0, 16385, 6 0 16 10", "u-1, 41, 0, 27, 67.0 27.0 1.0 1.0, 16384, 16 80 0 10",
        "u-1, 43, 0, 27, 87.0 26.0 1.0 1.0, 16385, 6 0 16 10", "u-1, 48, 0, 27, 115.0 20.0 1.0 1.0, 16384, 6 0 16 10",
        "u-2, 1, 4, 22, 8.0 5.0 3.0 1.0, 0, 0", "u-2, 2, 3, 22, 11.0 5.0 3.0 1.0, 0, 0",
        "u-2, 26, 1, 102, 25.0 5.0 2.0 2.0, 8192, 48 -80 20", "u-2, 31, 0, 27, 34.0 7.0 1.0 1.0, 16384, 0 0 1 10",
        "u-2, 34, 7, 38, 55.0 10.0 1.0 1.0, 0, 0", "u-e, 1, 13, 103, 13.0 -5.0 2.0 5.0, 8192, 0"
    })
    // CHECKSTYLE OFF: ParameterNumber
    void testRecords(String stage, int number, int enemy, int type, String area, int flags, String params)
    // CHECKSTYLE ON: ParameterNumber
    {
        final JsonObject placed = read("levels/" + stage + "/placement.json").get("objects")
                                                                             .asArray()
                                                                             .get(number - 1)
                                                                             .asObject();
        assertEquals(number, placed.get("record").asInt());
        assertEquals(enemy, placed.get("enemy").asInt());
        assertEquals(type, placed.get("type").asInt());
        assertEquals(flags, placed.get("flags").asInt());
        assertEquals(area, join(placed.get("area").asArray(), true));
        assertEquals(params, join(placed.get("params").asArray(), false));
    }

    /**
     * Join the numbers of an array.
     * 
     * @param array The array.
     * @param real {@code true} for reals.
     * @return The numbers with spaces.
     */
    private static String join(JsonArray array, boolean real)
    {
        final StringBuilder text = new StringBuilder();
        for (int i = 0; i < array.size(); i++)
        {
            text.append(i == 0 ? "" : " ");
            text.append(real ? Double.toString(array.get(i).asDouble()) : Integer.toString(array.get(i).asInt()));
        }
        return text.toString();
    }

    /**
     * Test the floors of the cells: only cells of a ceiling, over the walks of the climbers, and tops of pillars.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testCeilings() throws IOException
    {
        final OldGroups groups = new OldGroups(OLD.resolve("level/groups.xml"));
        assertEquals(143, groups.getCount());
        final TileLayer layer = (TileLayer) readLevel("u-1").layers().get(0);
        int floors = 0;
        for (int ty = 0; ty < 40; ty++)
        {
            for (int tx = 0; tx < 249; tx++)
            {
                if (layer.getMarks(tx, ty) != 0)
                {
                    floors++;
                    assertEquals(Marks.FLOOR | Marks.FLOOR_HALF, layer.getMarks(tx, ty));
                    assertTrue(groups.isCeiling(layer.getTile(tx, ty)) || groups.isGround(layer.getTile(tx, ty + 1)),
                               tx + ", " + ty);
                }
            }
        }
        assertEquals(30 + 8, floors, "three cells for each of the ten climbers, two for each of the four pillars");
        assertFalse(((TileLayer) readLevel("u-2").layers().get(0)).hasMarks());
    }

    /**
     * Test that an unknown object and an unknown group are refused.
     * 
     * @param folder The folder of the files.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testRefusals(@TempDir Path folder) throws IOException
    {
        final OldGroups groups = new OldGroups(OLD.resolve("level/groups.xml"));
        final OldMap map = OldMap.read(OLD.resolve("level/veteran/stage3.lvl"));
        final List<OldStage.Entity> unknown = List.of(new OldStage.Entity("Octopus", 1.0, 1.0, null, true));
        assertThrows(IllegalArgumentException.class, () -> new OldObjects(map, groups, unknown));

        final Path file = folder.resolve("file.xml");
        Files.writeString(file,
                          "<g xmlns:lionengine=\"x\"><lionengine:group name=\"other\"><lionengine:tile number=\"1\"/>"
                                + "</lionengine:group></g>",
                          StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new OldGroups(file));
        assertThrows(IOException.class, () -> OldStage.read(file), "no water");
        Files.writeString(file, "<g>", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> OldStage.read(file));
    }

    /**
     * Test the colours: 32 registers for the tiles, the actors and the boss, the fade and the waves of the water.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testColours() throws IOException
    {
        assertEquals(0xCCCCCC, OldColours.convert(0xC0C0C0));
        assertEquals(0x113322, OldColours.convert(0x113322));
        final IndexedPicture water = IndexedPicture.read(OLD.resolve("raster/water.png"));
        assertEquals(0x5612, OldColours.getFade(water));
        assertEquals(0x448866, OldColours.getWet(water, 0xA07090));
        assertThrows(IllegalArgumentException.class, () -> OldColours.getWet(water, 0x123456));
        final List<IndexedPicture> few = List.of(water);
        assertThrows(IllegalArgumentException.class, () -> OldColours.getPalette(few));
    }

    /**
     * Test the themes: their registers, their flash and their water with its tide.
     * 
     * @param stage The stage.
     * @param line The rest line, pixels from the bottom, downwards.
     * @param depth The depth of the tide.
     * @param speed Its speed.
     * @param raise Its raise.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, -224, 160, 0.004, 0", "u-2, -80, 48, 0.013, 0", "u-e, 72, 24, 0.006, 128",
        "u-1-small, -174, 110, 0.004, 0", "u-2-small, -80, 48, 0.013, 0", "u-e-small, 72, 24, 0.006, 128"
    })
    void testThemes(String stage, int line, int depth, double speed, int raise)
    {
        final ThemeParts parts = ThemeParts.of(ThemeFile.read(read("theme/" + stage + ".json")));
        assertEquals(new ThemeWater.Tide(depth, speed, raise, raise == 0 ? 0.0 : 0.48), parts.water().tide());
        assertEquals(line, parts.water().line());
        assertEquals(0x5612, parts.water().fade());
        assertArrayEquals(new int[]{0x448866, 0x006633, 0x005533}, parts.water().surface());
        assertEquals(ThemeWater.DEFAULT_MARGIN, parts.water().margin());
        assertEquals(0, parts.palette()[0]);
        assertEquals(0xCCCCCC, parts.palette()[parts.flash()]);
        for (int i = 1; i < ThemeColor.COLORS; i++)
        {
            assertNotEquals(0, parts.palette()[i], "register " + i);
        }
    }

    /**
     * Test the gradation of the tiles: the registers of the list and no other, the colour of the top of each on a line
     * of its own, then steps of one on one component, at most one change on a line, each colour of 12 bits at most one
     * step by component from the one of the palette, other colours at the bottom than at the top.
     * 
     * @param stage The stage.
     * @param height The height of its map.
     * @param registers The registers of its list.
     * @param last The colours they end with.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 640, 1 3 6 9 11 12 15 17 18 21, 013 015 123 233 343 363 446 595 658 98a",
        "u-1-small, 512, 1 3 6 9 11 12 15 17 18 21, 013 015 123 233 343 363 446 595 658 98a",
        "u-2, 256, 8 14 20, 412 533 a65", "u-2-small, 256, 8 14 20, 412 533 a65",
        "u-e, 208, 7 8 10 14 16 20, 323 411 433 642 654 a84", "u-e-small, 208, 7 8 10 14 16 20, 323 411 433 642 654 a84"
    })
    void testGradation(String stage, int height, String registers, String last)
    {
        final ThemeParts parts = ThemeParts.of(ThemeFile.read(read("theme/" + stage + ".json")));
        assertEquals(0, parts.background().size());
        final ThemeList list = parts.foreground();
        final Map<Integer, Integer> colors = new TreeMap<>();
        int before = -1;
        for (int i = 0; i < list.size(); i++)
        {
            final Integer register = Integer.valueOf(list.getRegister(i));
            final int color = list.getColor(i);
            assertTrue(list.getLine(i) > before && list.getLine(i) < height, "one change on the line " + before);
            before = list.getLine(i);
            assertEquals(OldColours.convert(color), color, "12 bits");
            final Integer previous = colors.put(register, Integer.valueOf(color));
            if (previous == null)
            {
                assertEquals(i, list.getLine(i), "a line for the first colour of each register");
            }
            else
            {
                assertEquals(1, getDistance(previous.intValue(), color), "a step on the line " + before);
            }
            for (int shift = 0; shift < 24; shift += 8)
            {
                final int drawn = parts.palette()[register.intValue()] >> shift & 0xFF;
                assertTrue(Math.abs(drawn - (color >> shift & 0xFF)) <= 0x11, "far from the palette: " + register);
            }
        }
        assertEquals(registers, String.join(" ", colors.keySet().stream().map(String::valueOf).toList()));
        assertEquals(last, String.join(" ", colors.values().stream().map(ThemeColor::name).toList()));
        final int[] top = parts.palette().clone();
        list.applyBefore(colors.size(), top);
        colors.forEach((register, color) -> assertNotEquals(top[register.intValue()], color.intValue()));
    }

    /**
     * Get the distance of two colours of 12 bits.
     * 
     * @param color A colour, {@code 0xRRGGBB}.
     * @param other Another one.
     * @return The sum of the differences of the components, in steps of 12 bits.
     */
    private static int getDistance(int color, int other)
    {
        int distance = 0;
        for (int shift = 0; shift < 24; shift += 8)
        {
            distance += Math.abs((color >> shift & 0xFF) - (other >> shift & 0xFF)) / 0x11;
        }
        return distance;
    }

    /**
     * Test the stage files and the world file: the levels, the actors, the rules.
     */
    @Test
    void testStages()
    {
        final StageFile first = StageFile.read(read("levels/u-1/stage.json"));
        assertEquals(13, first.actors().size());
        assertEquals(new ResourceKey(WORLD + "theme/loading.png"), first.rules().loading());
        assertEquals(9, first.rules().world());
        assertEquals("underworld", first.rules().music());
        final StageFile boss = StageFile.read(read("levels/u-e/stage.json"));
        assertEquals(15, boss.actors().size(), "the boss and its bubbles here only");
        assertEquals("1-e", boss.rules().music());
        assertEquals(2, boss.rules().victoryMusic().song());
        final WorldFile world = WorldFile.read(read("world.json"));
        assertEquals("world.9", world.title());
        assertEquals(6, world.stages().size());
    }

    /**
     * Test the stages of the small maps: the beginner levels, their size, their objects and the next one.
     * 
     * @param stage The stage.
     * @param width The width of its map in tiles.
     * @param height The height of its map in tiles.
     * @param records The number of its objects.
     * @param next The stage of its exit, empty for none.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1-small, 166, 32, 19, u-2-small", "u-2-small, 64, 16, 18, u-e-small", "u-e-small, 36, 13, 1, ''"
    })
    void testSmallStages(String stage, int width, int height, int records, String next)
    {
        final Level level = readLevel(stage);
        assertEquals(width, level.width());
        assertEquals(height, level.height());
        assertEquals(records, read("levels/" + stage + "/placement.json").get("objects").asArray().size());
        final StageFile file = StageFile.read(read("levels/" + stage + "/stage.json"));
        assertEquals(List.of("beginner"), file.difficulties().stream().map(StageDifficulty::levels).toList());
        final List<LevelExit> exits = ((ObjectLayer) level.layers().get(1)).exits();
        assertEquals(next.isEmpty() ? List.of() : List.of(new ResourceKey(WORLD + "levels/" + next + "/level.json")),
                     exits.stream().map(LevelExit::level).toList());
    }

    /**
     * Test the sheets: the cells turned to the other side after the others, and the frames inside the picture.
     * 
     * @param name The sheet.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "dropping-climber", "tide-swimmer", "tide-swimmer-2", "sinking-platform", "pickup-3", "explosion", "pit-boss",
        "aimed-bubble"
    })
    void testSheets(String name)
    {
        final JsonObject sheet = read("sprites/" + name + ".json");
        final int count = sheet.get("columns").asInt() * sheet.get("rows").asInt();
        final JsonObject animations = sheet.get("animations").asObject();
        for (int i = 0; i < animations.size(); i++)
        {
            final JsonArray frames = animations.getValue(i).asObject().get("frames").asArray();
            for (int j = 0; j < frames.size(); j++)
            {
                assertTrue(frames.get(j).asInt() < count, name);
            }
        }
        assertTrue(files.containsKey(WORLD + "sprites/" + name + ".png"));
    }

    /**
     * Test the cells turned to the other side.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testTurned() throws IOException
    {
        final OldActor actor = OldActor.ALL.get(1);
        final IndexedPicture source = IndexedPicture.read(OLD.resolve(actor.picture() + ".png"));
        final IndexedPicture sheet = OldSheets.draw(actor, source);
        assertEquals(2 * source.getHeight(), sheet.getHeight());
        for (int y = 0; y < source.getHeight(); y++)
        {
            for (int x = 0; x < 32; x++)
            {
                assertEquals(source.get(64 + x, y), sheet.get(64 + 31 - x, source.getHeight() + y));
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
}
