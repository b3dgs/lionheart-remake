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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionengine.tilemap.TileBlock;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionheart.random.BlockSet;
import com.b3dgs.lionheart.random.JoinedLevel;
import com.b3dgs.lionheart.random.RandomStage;

/**
 * Test {@link RandomBlocks}: the files of the blocks are the ones it makes, and no pair of tiles that the maps of the
 * swamp never show, in a block, around it and at each seam a level can have.
 */
final class RandomBlocksTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The resources of the data folder. */
    private static final Resources RESOURCES = new Resources(new FileProvider(DATA));
    /** The stage of the mode. */
    private static final RandomStage STAGE = new RandomStage(RESOURCES, new ResourceKey("worlds/random/stage.json"));
    /** The blocks. */
    private static final BlockSet BLOCKS = STAGE.getBlocks();
    /** The pairs of tiles seen in the maps. */
    private static final TileAdjacency SEEN = RandomBlocksPattern.learn(RESOURCES);
    /** The value of the sky. */
    private static final int SKY = TileClasses.valueOf(RandomBlocksTable.SKY, 0);

    /**
     * Get the cell of a block, its rows counted from its ground on a side.
     * 
     * @param block The block.
     * @param bx The column.
     * @param by The row.
     * @return The value, the sky over and under the block.
     */
    private static int get(TileBlock block, int bx, int by)
    {
        return by < 0 || by >= block.getHeight() ? SKY : block.getValue(bx, by);
    }

    /**
     * Test that the committed files are the ones the tool makes.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testFiles() throws IOException
    {
        final RandomBlocks made = new RandomBlocks(RESOURCES);

        assertArrayEquals(Files.readAllBytes(new File(DATA, RandomBlocks.BLOCKS_KEY.path()).toPath()), made.writeBlocks());
        assertArrayEquals(Files.readAllBytes(new File(DATA, RandomBlocks.PLACES_KEY.path()).toPath()), made.writePlaces());
        assertEquals(RandomBlocksTable.CUTS.size() + 2, made.getBlocks().size());
    }

    /**
     * Test every pair of blocks a level can have, the pieces of the start and of the end included: each fits, and the
     * column of the exit and the one of the entry show no pair of tiles never seen.
     */
    @Test
    void testSeams()
    {
        final List<String> lefts = new ArrayList<>(BLOCKS.getNames());
        lefts.add(BlockSet.START);
        final List<String> rights = new ArrayList<>(BLOCKS.getNames());
        rights.add(BlockSet.END);
        final List<String> refused = new ArrayList<>();
        final List<String> unseen = new ArrayList<>();
        for (final String left : lefts)
        {
            for (final String right : rights)
            {
                if (!BLOCKS.fits(left, right))
                {
                    refused.add(left + " " + right);
                }
                final TileBlock before = BLOCKS.getBlock(left);
                final TileBlock after = BLOCKS.getBlock(right);
                for (int row = -40; row < 40; row++)
                {
                    final int first = get(before, before.getWidth() - 1, BLOCKS.getPlace(left).exit() + row);
                    final int second = get(after, 0, BLOCKS.getPlace(right).entry() + row);
                    if (SEEN.getCount(TileAdjacency.HORIZONTAL, first, second) == 0)
                    {
                        unseen.add(left + " " + right + " " + row);
                    }
                }
            }
        }

        assertEquals(List.of(), refused, "every block can follow every other");
        assertEquals(List.of(), unseen);
        assertEquals(784, lefts.size() * rights.size());
    }

    /**
     * Test the cells of a whole level, with every block once: no pair of tiles never seen.
     */
    @Test
    void testLevel()
    {
        final ResourceKey key = new ResourceKey("worlds/random/level.json");
        final Resources files = new Resources(STAGE.makeFiles(new JoinedLevel(BLOCKS, BLOCKS.getNames())),
                                              new FileProvider(DATA));
        final TileLayer ground = BrushMeasure.ground(LevelReader.load(files, key, null, null));
        final List<String> unseen = new ArrayList<>();
        for (int ty = 0; ty < ground.height() - 1; ty++)
        {
            for (int tx = 0; tx < ground.width() - 1; tx++)
            {
                final int value = BrushMeasure.valueAt(ground, tx, ty);
                final int right = BrushMeasure.valueAt(ground, tx + 1, ty);
                final int up = BrushMeasure.valueAt(ground, tx, ty + 1);
                if (SEEN.getCount(TileAdjacency.HORIZONTAL, value, right) == 0
                    || SEEN.getCount(TileAdjacency.VERTICAL, value, up) == 0)
                {
                    unseen.add(tx + " " + ty);
                }
            }
        }

        assertEquals(List.of(), unseen);
        assertTrue(ground.width() > 600);
    }

    /**
     * Test the ground of each seam: flat on the two last columns of a block and on the two first of the next, no cell
     * that hurts, so that the hero stands there and goes on.
     */
    @Test
    void testFlatSides()
    {
        final RandomBlocksPattern pattern = new RandomBlocksPattern(BrushMeasure.ground(LevelReader.load(RESOURCES,
                                                                                                         DuskStage.LEARNT.get(0),
                                                                                                         null,
                                                                                                         null)),
                                                                    SEEN);
        final RandomBlocksGrid cells = pattern.getGrid();
        final List<Integer> floors = new ArrayList<>();
        for (int x = 0; x < cells.getWidth(); x++)
        {
            floors.add(Integer.valueOf(cells.get(x, pattern.getFloor())));
        }
        for (final String name : BLOCKS.getNames())
        {
            final TileBlock block = BLOCKS.getBlock(name);
            for (int i = 0; i < 2; i++)
            {
                final int entry = BLOCKS.getPlace(name).entry();
                final int exit = BLOCKS.getPlace(name).exit();
                final int last = block.getWidth() - 1 - i;
                assertTrue(floors.contains(Integer.valueOf(block.getValue(i, entry))), name);
                assertTrue(floors.contains(Integer.valueOf(block.getValue(last, exit))), name);
                assertEquals(0, block.getMarks(i, entry), name);
                assertEquals(0, block.getMarks(last, exit), name);
            }
        }
    }
}
