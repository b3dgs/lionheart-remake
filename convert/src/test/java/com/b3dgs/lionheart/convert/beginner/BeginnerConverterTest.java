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
package com.b3dgs.lionheart.convert.beginner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test {@link BeginnerConverter}: every cell of the tables in the levels, their objects and their exits, no picture.
 */
final class BeginnerConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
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
        final Output output = new Output(folder);
        new BeginnerConverter().convert(ORIGINAL, output);
        files = new TreeMap<>();
        for (final ResourceKey file : output.getFiles())
        {
            files.put(file.path(), Files.readAllBytes(folder.resolve(file.path())));
        }
    }

    /**
     * Read a file of a stage.
     * 
     * @param stage The world and the name of the stage.
     * @param file The name of the file.
     * @return The file.
     */
    private static JsonObject read(String stage, String file)
    {
        final String path = "worlds/world-" + stage.replace("/", "/levels/") + "/" + file;
        return READER.read(files.get(path), path).asObject();
    }

    /**
     * Read the level of a stage.
     * 
     * @param stage The world and the name of the stage.
     * @return The level.
     */
    private static Level readLevel(String stage)
    {
        return LevelReader.read(read(stage, "level.json"), null, null);
    }

    /**
     * Test the files: the level, the objects and the stage file of each stage, and no picture.
     */
    @Test
    void testFiles()
    {
        assertEquals("beginner", new BeginnerConverter().getName());
        assertEquals(BeginnerStage.ALL.size(), files.keySet().stream().filter(name -> name.endsWith("/stage.json")).count());
        assertTrue(files.keySet().stream().allMatch(name -> name.endsWith(".json")), "no picture");
    }

    /**
     * Test that each cell of a table is in its level.
     * 
     * @throws IOException If a table cannot be read.
     */
    @Test
    void testTiles() throws IOException
    {
        int count = 0;
        for (final BeginnerStage stage : BeginnerStage.ALL)
        {
            if (stage.hasMap())
            {
                final OriginalMap map = BeginnerTables.readMap(stage, 0);
                final Level level = readLevel(stage.stage().world() + "/" + stage.stage().getName());
                final TileLayer layer = (TileLayer) level.layers().get(0);
                assertEquals(stage.width(), level.width());
                assertEquals(stage.height(), level.height());
                for (int ty = 0; ty < level.height(); ty++)
                {
                    for (int tx = 0; tx < level.width(); tx++)
                    {
                        final int tile = map.tiles()[map.index(tx, level.height() - 1 - ty)];
                        if (tile != 0)
                        {
                            assertEquals(tile, layer.getTile(tx, ty), stage.stage().getName() + " " + tx + "," + ty);
                            count++;
                        }
                    }
                }
            }
        }
        assertTrue(count > 10_000, "cells checked");
    }

    /**
     * Test the objects and the exits of a stage.
     * 
     * @param stage The world and the name of the stage.
     * @param records The number of its records.
     * @param exits The stages its exits lead to, with their entry.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1/swamp-boss, 1, ''",
        "1/swamp, 183, 'spider-cave:start'",
        "2/spider-cave, 35, 'swamp:amulet'",
        "3/ancient-town, 124, 'lava:start'",
        "4/lava, 141, 'secret:start'",
        "5/airship-boss, 77, ''",
        "5/airship, 9, ''",
        "6/dragonfly, 118, ''",
        "7/tower, 26, '7-2:start'",
        "8/secret, 110, 'lava:amulet'"
    })
    void testObjects(String stage, int records, String exits)
    {
        assertEquals(records, read(stage, "placement.json").get("objects").asArray().size());
        final StageFile file = StageFile.read(read(stage, "stage.json"));
        assertEquals("beginner", file.difficulties().get(0).levels());
        final List<String> found = new ArrayList<>();
        for (final LevelExit exit : ((ObjectLayer) readLevel(stage).layers().get(1)).exits())
        {
            final String level = exit.level().path();
            assertFalse(level.isEmpty());
            found.add(Path.of(level).getParent().getFileName() + ":" + exit.entry());
        }
        assertEquals(exits, String.join(" ", found));
    }
}
