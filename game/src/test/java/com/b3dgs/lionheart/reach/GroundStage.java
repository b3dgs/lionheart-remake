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
package com.b3dgs.lionheart.reach;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.StreamProvider;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.scene.StageLevel;
import com.b3dgs.lionheart.scene.StageStart;

/**
 * A stage built in memory for the tests of the tool: the ground of each column, a wall where it rises.
 */
final class GroundStage
{
    /** The stage file. */
    private static final ResourceKey STAGE = new ResourceKey("memory/stage.json");
    /** The level file. */
    private static final ResourceKey LEVEL = new ResourceKey("memory/level.json");
    /** A level of the same tiles, its references kept. */
    private static final ResourceKey MODEL = new ResourceKey("worlds/test/levels/moves/level.json");
    /** The tileset of the swamp. */
    private static final ResourceKey TILESET = new ResourceKey("worlds/world-1/tilesets/1-1.json");
    /** A tile with a floor on its top only. */
    private static final int FLOOR = 0;
    /** Rows of the level. */
    private static final int ROWS = 24;

    /**
     * Create the tool on a ground.
     * 
     * @param grounds The rows of ground under each column, 0 for a hole. The hero starts on the column 2.
     * @return The tool.
     */
    static Reach create(int... grounds)
    {
        final int width = grounds.length;
        final int[] tiles = new int[width * ROWS];
        final int[] marks = new int[width * ROWS];
        Arrays.fill(tiles, -1);
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < grounds[x]; y++)
            {
                tiles[y * width + x] = FLOOR;
                if (x > 0 && y >= grounds[x - 1])
                {
                    marks[y * width + x] = Marks.WALL_LEFT;
                }
            }
        }
        final Level model = LevelReader.load(DataExamples.resources(), MODEL, null, null);
        final TileLayer ground = new TileLayer(StageLevel.GROUND,
                                               TILESET,
                                               width,
                                               ROWS,
                                               tiles,
                                               new int[tiles.length],
                                               marks);
        final ObjectLayer objects = new ObjectLayer("objects",
                                                    List.of(),
                                                    List.of(),
                                                    List.of(new LevelEntry(StageLevel.START, 1.5, grounds[2])),
                                                    List.of(),
                                                    List.of());
        final Level level = new Level(width,
                                      ROWS,
                                      model.tileSize(),
                                      List.of(ground, objects),
                                      model.properties(),
                                      model.references());
        final StreamProvider memory = new StreamProvider();
        register(memory, LEVEL, LevelWriter.write(level));
        register(memory, STAGE, ("""
            {
              "format": "lionheart.stage",
              "version": 1,
              "theme": "worlds/world-1/theme/1-1.json",
              "level": "memory/level.json",
              "difficulties": [
                {
                  "levels": "normal"
                }
              ]
            }
            """).getBytes(StandardCharsets.UTF_8));
        return new Reach(new Resources(memory, new ClassPathProvider(GroundStage.class.getClassLoader(), "")), StageStart.of(STAGE), Reach.VIEW);
    }

    /**
     * Get the grounds of a level: parts one after the other.
     * 
     * @param parts The columns of each part then its rows of ground, two by two.
     * @return The rows of ground under each column.
     */
    static int[] grounds(int... parts)
    {
        int[] grounds = new int[0];
        for (int i = 0; i < parts.length; i += 2)
        {
            final int from = grounds.length;
            grounds = Arrays.copyOf(grounds, from + parts[i]);
            Arrays.fill(grounds, from, grounds.length, parts[i + 1]);
        }
        return grounds;
    }

    /**
     * Register a file.
     * 
     * @param memory The files.
     * @param key The key of the file.
     * @param data Its bytes.
     */
    private static void register(StreamProvider memory, ResourceKey key, byte[] data)
    {
        memory.register(key, () -> new ByteArrayInputStream(data));
    }

    /**
     * No instance.
     */
    private GroundStage()
    {
        throw new UnsupportedOperationException();
    }
}
