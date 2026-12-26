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
package com.b3dgs.lionheart.convert.theme;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.level.Stage;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * Test {@link ThemeConverter}: one theme per stage, the sky of {@code sky.tsv}, the mean of both skies, the gradation.
 */
final class ThemeConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Index of the wood of the ride that has the colour of the index 3 (233, the registers 11 and 13). */
    private static final int WOOD_SHARED = 5;
    /** The water of 1_3, kept in 1_e by decision of the owner (docs/game.md, "Display of the boss parts"). */
    private static final String WATER_1_3 = "\"water\":{\"line\":-48,\"shift\":3,\"climb\":0,\"color\":\"014\","
                                            + "\"fade\":\"7501\",\"surface\":[\"164\",\"043\",\"021\"],"
                                            + "\"steps\":4,\"wobble\":true,\"cover\":false,\"margin\":64}";

    /**
     * Test the mean of two colours.
     */
    @Test
    void testMean()
    {
        assertEquals("003300", ThemeConverter.mean("030", "030"));
        assertEquals("003309", ThemeConverter.mean("030", "031"));
        assertEquals("ffffff", ThemeConverter.mean("fff", "fff"));
        assertEquals("000000", ThemeConverter.mean("000", "000"));
    }

    /**
     * Test one theme per stage, with the first and last stops of 1_1 and its gradation.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testThemes(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        for (final Stage stage : Stage.ALL)
        {
            assertTrue(Files.isRegularFile(folder.resolve(stage.getWorldFolder() + "/theme/" + stage.getName()
                                                          + ".json")),
                       stage.id());
        }
        final String theme = Files.readString(folder.resolve("worlds/world-1/theme/1-1.json"),
                                              StandardCharsets.UTF_8);
        assertTrue(theme.contains("\"format\": \"lionheart.theme\""));
        assertTrue(theme.contains("\"mean\": \"003309\""));
        assertTrue(theme.contains("\"gradation\""));
        assertTrue(theme.contains("\"repeat-last\""));
        final String plain = Files.readString(folder.resolve("worlds/world-2/theme/2-1.json"), StandardCharsets.UTF_8);
        assertFalse(plain.contains("\"gradation\""));
    }

    /**
     * Test the pictures of the loading, the layers of the themes (the ride from its pictures of indexes, the files
     * {@code -raw}; the wood with a key of its own for its index 5 and its colours written at its first line) and the
     * same bytes for two runs.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testLoadingAndLayers(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        for (final int world : new int[]{1, 3, 4, 5, 6, 7})
        {
            assertArrayEquals(Files.readAllBytes(ORIGINAL.resolve("pictures/" + world + "_x.png")),
                              Files.readAllBytes(folder.resolve("worlds/world-" + world + "/theme/loading.png")),
                              String.valueOf(world));
        }
        assertFalse(Files.exists(folder.resolve("worlds/world-2/theme/loading.png")));
        assertEquals("worlds/world-4/theme/loading.png", Loading.picture(stage("4_1")));
        assertNull(Loading.picture(stage("1_2")));
        final String first = Files.readString(folder.resolve("worlds/world-1/theme/1-1.json"), StandardCharsets.UTF_8);
        assertTrue(first.contains("\"name\": \"clouds\""));
        assertTrue(first.contains("\"name\": \"mountains\""));
        assertTrue(first.contains("\"ground\""));
        assertTrue(Files.isRegularFile(folder.resolve("worlds/world-1/theme/1-1-clouds.png")));
        assertTrue(Files.isRegularFile(folder.resolve("worlds/world-4/theme/4-1-mountains-far.png")));
        assertTrue(Files.isRegularFile(folder.resolve("worlds/world-5/theme/5-1-treetops5.png")));
        for (final String part : new String[]{"treetops1", "treetops2", "treetops3", "treetops4", "treetops5"})
        {
            assertArrayEquals(Files.readAllBytes(ORIGINAL.resolve("backgrounds/5_1-" + part + "-raw.png")),
                              Files.readAllBytes(folder.resolve("worlds/world-5/theme/5-1-" + part + ".png")),
                              part);
        }
        assertFalse(Files.exists(folder.resolve("worlds/world-5/theme/5-1-wood-raw.png")));
        final IndexedPicture raw = IndexedPicture.read(ORIGINAL.resolve("backgrounds/5_1-wood-raw.png"));
        final IndexedPicture wood = IndexedPicture.read(folder.resolve("worlds/world-5/theme/5-1-wood.png"));
        for (int y = 0; y < raw.getHeight(); y++)
        {
            for (int x = 0; x < raw.getWidth(); x++)
            {
                assertEquals(raw.get(x, y), wood.get(x, y));
            }
        }
        assertEquals(0x223333, raw.getPalette()[WOOD_SHARED]);
        assertEquals(0x223334, wood.getPalette()[WOOD_SHARED]);
        final String ride = Files.readString(folder.resolve("worlds/world-5/theme/5-1.json"), StandardCharsets.UTF_8);
        assertTrue(ride.replaceAll("\\s", "")
                       .contains("\"name\":\"wood\",\"image\":\"5-1-wood.png\",\"order\":6,\"playfield\":2,"
                                 + "\"planes\":3,\"place\":{\"anchor\":\"ride-u\",\"offset\":64},"),
                   "the wood");
        assertTrue(ride.replaceAll("\\s", "")
                       .contains("\"keys\":[\"678\",\"567\",\"233\",\"344\",\"223334\",\"458\",\"146\"],"
                                 + "\"written\":0"),
                   "the keys and the colours of the wood");
        final String none = Files.readString(folder.resolve("worlds/world-3/theme/3-1.json"), StandardCharsets.UTF_8);
        assertFalse(none.contains("\"layers\""));
        final Path again = folder.resolveSibling("again");
        new ThemeConverter().convert(ORIGINAL, new Output(again));
        assertArrayEquals(Files.readAllBytes(folder.resolve("worlds/world-1/theme/1-1.json")),
                          Files.readAllBytes(again.resolve("worlds/world-1/theme/1-1.json")));
    }

    /**
     * Test the colour register of the hit flash of each theme (objects.md, "Colour of the hit flash"): 1 in the worlds
     * of 3 planes (1, 4, 5), 2 in those of 4 planes (3, 6, 7, 8), 17 in world 2.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testFlash(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        final int[] expected =
        {
            1, 17, 2, 1, 1, 2, 2, 2
        };
        for (final Stage stage : Stage.ALL)
        {
            final String theme = compact(folder, "world-" + stage.world() + "/theme/" + stage.getName() + ".json");
            assertTrue(theme.contains("\"flash\":" + expected[stage.world() - 1] + ",")
                       || theme.contains("\"flash\":" + expected[stage.world() - 1] + "}"),
                       stage.id());
        }
    }

    /**
     * Test the red pulse of the colour 11 (camera-display.md, "Red pulse of 7_2"): in 7_2 as the table of the
     * reference has it, in no other theme; the palette keeps the colour of the tiles.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testPulse(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        for (final Stage stage : Stage.ALL)
        {
            final String theme = compact(folder, "world-" + stage.world() + "/theme/" + stage.getName() + ".json");
            assertEquals("7_2".equals(stage.id()), theme.contains("\"pulse\""), stage.id());
        }
        final String hall = compact(folder, "world-7/theme/7-2.json");
        assertTrue(hall.contains("\"pulse\":{\"register\":11,\"pace\":1.25,\"length\":128,\"stops\":["
                                 + "{\"from\":0,\"color\":\"100\"},{\"from\":72,\"color\":\"200\"},"
                                 + "{\"from\":80,\"color\":\"300\"},{\"from\":88,\"color\":\"400\"},"
                                 + "{\"from\":104,\"color\":\"300\"},{\"from\":112,\"color\":\"200\"},"
                                 + "{\"from\":120,\"color\":\"100\"}]}"),
                   hall);
        assertTrue(hall.contains("\"323\",\"300\",\"572\""), hall);
    }

    /**
     * Test the text of a colour: three digits for a colour of the Amiga, six otherwise.
     */
    @Test
    void testColor()
    {
        assertEquals("fea", Layers.color(0xFFEEAA));
        assertEquals("000", Layers.color(0x000000));
        assertEquals("ffeea9", Layers.color(0xFFEEA9));
    }

    /**
     * Test the colours of the layers and of the ground, and where they are written (copper.md, "Second playfield:
     * colours and planes"), the members of the sky (flag {@code INTERLACE}, divisor of world 6) and the water
     * (copper.md, "Water"), kept in 1_e by decision of the owner (docs/game.md, "Display of the boss parts").
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testColorsSkyAndWater(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        final String first = compact(folder, "world-1/theme/1-1.json");
        assertTrue(first.contains("\"colors\":[\"fea\",\"ec7\",\"d97\",\"a76\",\"655\",\"435\",\"325\"],\"written\":0"),
                   first);
        assertTrue(first.contains("\"colors\":[\"98c\",\"76d\",\"55d\"],\"written\":0"), first);
        assertTrue(first.contains("\"colors\":[\"fc8\",\"f96\",\"b65\"],\"bands\""), first);
        assertTrue(first.contains("\"divisor\":4,\"interlace\":true"), first);
        assertTrue(first.contains("\"water\":{\"line\":-48,\"shift\":3,\"climb\":0,\"color\":\"014\",\"fade\":\"7501\""),
                   first);
        assertTrue(compact(folder, "world-1/theme/1-2.json").contains("\"colors\":[\"def\",\"bde\",\"9cd\"]"));
        final String volcano = compact(folder, "world-4/theme/4-1.json");
        assertTrue(volcano.contains("\"colors\":[\"987\",\"756\",\"326\"],\"written\":2"), volcano);
        assertTrue(volcano.contains("\"colors\":[\"924\",\"814\",\"714\"],\"written\":0"), volcano);
        assertTrue(volcano.contains("\"color\":\"d20\",\"fade\":\"3a66\",\"surface\":[\"fb0\",\"f80\",\"e40\"],"
                                    + "\"steps\":8,\"wobble\":false,\"cover\":true,\"margin\":64"),
                   volcano);
        final String deep = compact(folder, "world-3/theme/3-2.json");
        assertTrue(deep.contains("\"interlace\":false"), deep);
        assertTrue(deep.contains("\"line\":-128,\"shift\":1"), deep);
        assertTrue(compact(folder, "world-7/theme/7-1.json").contains("\"climb\":50"));
        assertTrue(compact(folder, "world-7/theme/7-2.json").contains("\"line\":0,\"shift\":5"));
        assertTrue(compact(folder, "world-7/theme/7-2.json").contains("\"margin\":20"));
        final String sixth = compact(folder, "world-6/theme/6-1.json");
        assertTrue(sixth.contains("\"divisor\":2"), sixth);
        assertFalse(sixth.contains("\"water\""));
        assertFalse(compact(folder, "world-2/theme/2-1.json").contains("\"water\""));
        final String swamp = compact(folder, "world-1/theme/1-e.json");
        assertTrue(swamp.contains("\"interlace\":false"), swamp);
        assertTrue(swamp.contains(WATER_1_3), swamp);
        assertTrue(compact(folder, "world-1/theme/1-3.json").contains(WATER_1_3));
        final String airship = compact(folder, "world-5/theme/5-e.json");
        assertTrue(airship.contains("\"divisor\":4,\"interlace\":true"), airship);
        assertFalse(airship.contains("\"water\""));
        final String dragon = compact(folder, "world-6/theme/6-e.json");
        assertTrue(dragon.contains("\"divisor\":2,\"interlace\":false"), dragon);
        assertFalse(dragon.contains("\"water\""));
    }

    /**
     * Test the moon of the stages with the flag {@code MOON} and of 1_e, which keeps the one of 1_3 (copper.md, "Moon"
     * and "Position"; bosses.md, "Switch to a boss stage", step 3): picture, column 169 (a hardware sprite is shown 1
     * pixel right of its coordinate), line 18, colours 29, 30 and 31 at the sky entries 39, 32 and 22 from
     * {@code 160 - bergePos}. The other stages have none.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testLight(@TempDir Path folder) throws IOException
    {
        new ThemeConverter().convert(ORIGINAL, new Output(folder));

        final String moon = "\"light\":{\"image\":\"panel/moon.png\",\"x\":169,\"line\":18,\"colors\":["
                            + "{\"source\":\"888\",\"offset\":39},{\"source\":\"bbb\",\"offset\":32},"
                            + "{\"source\":\"eee\",\"offset\":22}]}";
        for (final String stage : new String[]
        {
            "world-1/theme/1-1.json",
            "world-1/theme/1-2.json",
            "world-1/theme/1-3.json",
            "world-1/theme/1-e.json",
            "world-4/theme/4-1.json"
        })
        {
            final String theme = compact(folder, stage);
            assertTrue(theme.contains(moon), stage + " " + theme);
        }
        for (final String stage : new String[]
        {
            "world-2/theme/2-1.json",
            "world-3/theme/3-1.json",
            "world-5/theme/5-e.json",
            "world-6/theme/6-e.json",
            "world-8/theme/8-1.json"
        })
        {
            assertFalse(compact(folder, stage).contains("\"light\""), stage);
        }
        assertTrue(Light.has(stage("1_e")));
        assertFalse(Light.has(stage("3_1")));
    }

    /**
     * Read a converted file without its spaces and line breaks.
     * 
     * @param folder The output folder.
     * @param file The file under {@code worlds}.
     * @return The text.
     * @throws IOException If the file cannot be read.
     */
    private static String compact(Path folder, String file) throws IOException
    {
        return Files.readString(folder.resolve("worlds/" + file), StandardCharsets.UTF_8).replaceAll("\\s", "");
    }

    /**
     * Get a stage.
     * 
     * @param id The identifier.
     * @return The stage.
     */
    private static Stage stage(String id)
    {
        return Stage.ALL.stream().filter(stage -> stage.id().equals(id)).findFirst().orElseThrow();
    }
}
