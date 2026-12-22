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
package com.b3dgs.lionheart.random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Marks;

/**
 * Test {@link JoinedLevel}: where the blocks, the start, the checkpoints, the pickups and the exit are, the cells around
 * the blocks, the same files for the same seed.
 */
final class JoinedLevelTest
{
    /** The level file of the stage. */
    private static final ResourceKey LEVEL = new ResourceKey("worlds/random/level.json");
    /** The placement file of the stage. */
    private static final ResourceKey PLACEMENT = new ResourceKey("worlds/random/placement.json");
    /** The stage. */
    private static final RandomStage STAGE = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE);
    /** The blocks: a slope up of 8 rows, then flat ones. */
    private static final List<String> NAMES = List.of("slope-up",
                                                      "flat-crag",
                                                      "nook",
                                                      "flat-dip",
                                                      "hut",
                                                      "slope-down",
                                                      "flat-spires",
                                                      "flat-stones",
                                                      "hump");

    /** The level under test. */
    private final JoinedLevel joined = new JoinedLevel(STAGE.getBlocks(), NAMES);
    /** The files of the level, before those of the game. */
    private final Resources files = new Resources(STAGE.makeFiles(joined), BlockRoutes.files());
    /** The level read. */
    private final Level level = LevelReader.load(files, LEVEL, null, null);

    /**
     * Test the seams: the start on the last column of the first piece, then the ground of each block over the one of the
     * block before.
     */
    @Test
    void testSeams()
    {
        final List<Seam> seams = joined.getSeams();

        assertEquals(NAMES.size() + 1, seams.size());
        assertEquals(10, seams.get(0).column());
        for (int i = 0; i < NAMES.size(); i++)
        {
            final Seam before = seams.get(i);
            final Seam after = seams.get(i + 1);
            assertEquals(STAGE.getBlocks().getBlock(NAMES.get(i)).getWidth(), after.column() - before.column());
            assertEquals(STAGE.getBlocks().getPlace(NAMES.get(i)).getRise(), after.row() - before.row());
        }
        assertEquals(8, seams.get(1).row() - seams.get(0).row());
        assertEquals(level.width(), joined.getWidth());
        assertEquals(level.height(), joined.getHeight());
        assertEquals(seams.get(seams.size() - 1).column() + 12, level.width());
    }

    /**
     * Test the start, a checkpoint each four blocks and the exit.
     */
    @Test
    void testPoints()
    {
        final List<Seam> seams = joined.getSeams();
        final ObjectLayer objects = (ObjectLayer) level.layers().get(1);

        assertEquals("start", objects.entries().get(0).name());
        assertEquals(seams.get(0).x() - 1.0, objects.entries().get(0).x(), "the hero starts 1 m on the right");
        assertEquals(seams.get(0).feet(), objects.entries().get(0).y());
        assertEquals(2, objects.checkpoints().size());
        for (int i = 0; i < 2; i++)
        {
            final Seam seam = seams.get((i + 1) * 4);
            final LevelCheckpoint checkpoint = objects.checkpoints().get(i);
            assertEquals(new LevelArea(seam.column(), seam.feet(), 1.0, 1.0), checkpoint.area());
            assertEquals(seam.x() - 1.0, checkpoint.restartX());
            assertEquals(i, checkpoint.order());
        }
        final Seam end = seams.get(seams.size() - 1);
        assertEquals(new LevelArea(end.column() + 6.0, end.feet(), 1.0, 1.0), objects.exits().get(0).area());
        assertEquals(1, objects.exits().size());
    }

    /**
     * Test the cells: those of a block at its place, the sky over and under it, a wall on each side of the level.
     */
    @Test
    void testCells()
    {
        final TileLayer ground = (TileLayer) level.layers().get(0);
        final Seam seam = joined.getSeams().get(1);
        final TileBlock crag = STAGE.getBlocks().getBlock("flat-crag");
        final int bottom = seam.row() - STAGE.getBlocks().getPlace("flat-crag").entry();
        for (int bx = 0; bx < crag.getWidth(); bx++)
        {
            for (int y = 0; y < level.height(); y++)
            {
                final int by = y - bottom;
                final boolean inside = by >= 0 && by < crag.getHeight();
                final int expected = inside ? TileClasses.tileOf(crag.getValue(bx, by)) : STAGE.getBlocks().getSky();
                assertEquals(expected, ground.getTile(seam.column() + 1 + bx, y));
            }
        }
        final int first = joined.getSeams().get(0).row();
        assertEquals(Marks.WALL_RIGHT, ground.getMarks(0, first + 1));
        assertEquals(0, ground.getMarks(0, first));
        assertEquals(Marks.WALL_LEFT, ground.getMarks(level.width() - 1, level.height() - 1));
        assertEquals(0, ground.getMarks(1, level.height() - 1));
    }

    /**
     * Test the pickups: those of each block, moved with it, over its ground, the camera on the whole level.
     */
    @Test
    void testPickups()
    {
        final PlacementFile placement = PlacementFile.load(files, PLACEMENT);
        final int expected = NAMES.stream().mapToInt(name -> STAGE.getBlocks().getPlace(name).pickups().size()).sum();

        assertEquals(expected, placement.records().size());
        assertTrue(expected > 15);
        assertEquals(joined.getWidth(), placement.cameraWidth());
        assertEquals(joined.getHeight(), placement.cameraHeight());
        final Placed potion = placement.records().stream().filter(placed -> placed.getType() == 39).findFirst().orElseThrow();
        final Seam seam = joined.getSeams().get(2);
        final BlockPlace nook = STAGE.getBlocks().getPlace("nook");
        assertEquals(seam.column() + 1 + nook.pickups().get(0).area().x(), potion.getX());
        assertEquals(seam.row() - nook.entry() + nook.pickups().get(0).area().y(), potion.getY());
        for (int i = 0; i < placement.records().size(); i++)
        {
            assertEquals(i + 1, placement.records().get(i).getRecord());
        }
    }

    /**
     * Test that two builds of a seed are equal byte for byte, and that another seed gives another level.
     */
    @Test
    void testSameBytes()
    {
        final RandomStage other = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE);
        for (int seed = 0; seed < 20; seed++)
        {
            final Resources one = new Resources(STAGE.makeFiles(seed));
            final Resources two = new Resources(other.makeFiles(seed));
            for (final ResourceKey key : List.of(LEVEL, PLACEMENT))
            {
                assertArrayEquals(one.readBytes(key, 1 << 24), two.readBytes(key, 1 << 24));
            }
        }
        final int length = new Resources(STAGE.makeFiles(1)).readBytes(LEVEL, 1 << 24).length;
        assertNotEquals(length, new Resources(STAGE.makeFiles(2)).readBytes(LEVEL, 1 << 24).length);
        new JsonReader().read(joined.writeLevel(LEVEL), LEVEL.path());
    }
}
