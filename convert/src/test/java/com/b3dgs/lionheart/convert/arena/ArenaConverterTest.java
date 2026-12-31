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
package com.b3dgs.lionheart.convert.arena;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.pickup.Pickup;
import com.b3dgs.lionheart.arena.Wave;
import com.b3dgs.lionheart.arena.WaveFile;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.level.MapTable;
import com.b3dgs.lionheart.convert.level.OriginalMap;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.convert.level.Placement;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test {@link ArenaConverter}: every cell of the table in the level, every wave of the old remake with an actor.
 */
final class ArenaConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Folder of the level. */
    private static final String FOLDER = "worlds/arena/levels/battle/";
    /** Row of the flat ground. */
    private static final int FLAT_ROW = 4;
    /** Columns of the left trunk over the flat ground. */
    private static final int TRUNK = 14;
    /** Columns of the right one. */
    private static final int TRUNK_RIGHT = 15;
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
        new ArenaConverter().convert(ORIGINAL, output);
        files = new TreeMap<>();
        for (final ResourceKey file : output.getFiles())
        {
            files.put(file.path(), Files.readAllBytes(folder.resolve(file.path())));
        }
    }

    /**
     * Read a file.
     * 
     * @param path Its path.
     * @return The file.
     */
    private static JsonObject read(String path)
    {
        return new JsonReader().read(files.get(path), path).asObject();
    }

    /**
     * Create the records of an arena of 62 by 32 tiles.
     * 
     * @return The records.
     */
    private static WaveRecords records()
    {
        return new WaveRecords(992, 512, new int[]
        {
            240, 752
        }, 1);
    }

    /**
     * Test the files: no picture, the arena in the stage file.
     */
    @Test
    void testFiles()
    {
        assertEquals("arena", new ArenaConverter().getName());
        assertEquals(8, files.size());
        assertTrue(files.keySet().stream().allMatch(name -> name.endsWith(".json")), "no picture");
        final StageFile stage = StageFile.read(read(FOLDER + "stage.json"));
        assertEquals(ArenaConverter.HEARTS, stage.arena().hearts());
        assertEquals(FOLDER + "waves.json", stage.arena().waves().path());
        assertEquals("worlds/arena/sprites/egg-type.json",
                     stage.actors().get(Integer.valueOf(WaveRecords.EGG)).path());
    }

    /**
     * Test that each cell of the table is in the level, and the hero starts on the flat ground.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testLevel() throws IOException
    {
        final Level level = LevelReader.read(read(FOLDER + "level.json"), null, null);
        final OriginalMap map = MapTable.read(ArenaConverter.class,
                                              ArenaConverter.MAP,
                                              ArenaConverter.WIDTH,
                                              ArenaConverter.HEIGHT,
                                              -1);
        final TileLayer layer = (TileLayer) level.layers().get(0);
        int count = 0;
        for (int ty = 0; ty < level.height(); ty++)
        {
            for (int tx = 0; tx < level.width(); tx++)
            {
                final int tile = map.tiles()[map.index(tx, level.height() - 1 - ty)];
                if (tile >= 0)
                {
                    assertEquals(tile, layer.getTile(tx, ty));
                    count++;
                }
            }
        }
        assertEquals(729, count, "the 709 cells of the picture and 20 blank ones with a collision");
        for (int tx = 1; tx < level.width() - 1; tx++)
        {
            final boolean trunk = tx < TRUNK || tx >= level.width() - TRUNK_RIGHT;
            assertEquals(trunk, (layer.getMarks(tx, FLAT_ROW) & Marks.FLOOR) != 0, "no hole under the trunks, " + tx);
        }
        final ObjectLayer objects = (ObjectLayer) level.layers().get(1);
        assertEquals(1, objects.entries().size());
        assertEquals(29.0, objects.entries().get(0).x(), 1.0E-6);
        assertEquals(5.0, objects.entries().get(0).y(), 1.0E-6);
        assertTrue(objects.exits().isEmpty());
    }

    /**
     * Test the waves: those of the old remake, their times and the count of their objects, each record numbered once.
     * 
     * @throws IOException If the file of the old remake cannot be read.
     */
    @Test
    void testWaves() throws IOException
    {
        final OldWaves old = OldWaves.load();
        final WaveFile file = WaveFile.read(read(FOLDER + "waves.json"));
        assertEquals(84, old.waves().size());
        assertEquals(old.waves().stream().map(wave -> Integer.valueOf((int) Math.round(wave.delay() / 20.0))).toList(),
                     file.waves().stream().map(wave -> Integer.valueOf(wave.step())).toList());
        assertEquals(old.waves().stream().map(wave -> Integer.valueOf(wave.entities().size())).toList(),
                     file.waves().stream().map(wave -> Integer.valueOf(wave.objects().size())).toList());
        final List<Integer> numbers = new ArrayList<>();
        for (final Wave wave : file.waves())
        {
            numbers.addAll(wave.objects().stream().map(Placed::getRecord).map(Integer::valueOf).toList());
        }
        assertEquals(numbers.size(), numbers.stream().distinct().count());
        assertFalse(numbers.contains(Integer.valueOf(1)), "the record of the level");
        assertEquals(8835, file.end());
        assertEquals(ArenaConverter.MOST, file.most());
    }

    /**
     * Test the record of each kind: its actor, its place, its speed.
     * 
     * @throws IOException If a kind has no actor.
     */
    @Test
    void testRecords() throws IOException
    {
        final WaveRecords records = records();
        final Placement walker = records.get(new OldWaves.Entity("Dino", -1.0, 27.0, 0.5, 0.0));
        assertEquals(WaveRecords.WALKER, walker.enemy());
        assertEquals(2, walker.number(), "after the record of the level");
        assertArrayEquals(new int[]
        {
            100, 1, 15
        }, walker.params());
        final Placement left = records.get(new OldWaves.Entity("Dino", 62.0, 27.0, -0.4, 0.0));
        assertEquals(3, left.number());
        assertEquals(968, (left.x() + left.x2()) / 2, "its middle over the last ground");
        assertEquals(0, left.params()[1]);

        final Placement flyer = records.get(new OldWaves.Entity("Bee", 62.0, 6.0, -0.5, 0.0));
        assertEquals(WaveRecords.FLYER, flyer.enemy());
        assertTrue(flyer.x() >= 992, "out of the map");
        assertEquals(16, flyer.params()[2], "1 pixel per step");
        assertEquals(flyer.x() / 16 - 200, flyer.params()[0], "to the left");
        assertEquals(flyer.y() / 16, flyer.params()[1]);

        assertEquals(WaveRecords.WASP, records.get(new OldWaves.Entity("FlyTrack", 1.0, 32.0, 0.0, 0.0)).enemy());
        assertEquals(WaveRecords.EGG, records.get(new OldWaves.Entity("Egg", 20.0, 32.0, 0.0, 0.0)).enemy());
        final Placement potion = records.get(new OldWaves.Entity("PotionLittle", 20.0, 32.0, 0.0, 0.0));
        assertEquals(WaveRecords.POTION, potion.enemy());
        assertEquals(Pickup.FALLS, potion.flags());
        assertEquals(0, potion.y2(), "just over the map");
        final Placement shooter = records.get(new OldWaves.Entity("Grasshopper", -1.0, 27.0, 0.0, 0.0));
        assertEquals(WaveRecords.SHOOTER, shooter.enemy());
        assertTrue(shooter.x() >= 240 && shooter.y2() <= 0, "over the flat ground");

        final OldWaves.Entity other = new OldWaves.Entity("Boss", 0.0, 0.0, 0.0, 0.0);
        assertThrows(IOException.class, () -> records.get(other));
    }
}
