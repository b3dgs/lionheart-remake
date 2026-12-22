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

import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionengine.tilemap.TileClasses;

/**
 * The flat ground of the swamp: the same columns again and again. {@link RandomBlocks} continues the ground of a cut
 * with it, where the pairs of tiles were seen in the maps, so that each block starts with its first column and ends
 * with its last.
 */
final class RandomBlocksPattern
{
    /** No column of the pattern was seen beside a cut. */
    static final int NONE = -1;
    /** Fewest columns of the pattern added on a side, when some are. */
    private static final int LEAST = 1;

    /**
     * Learn the pairs of tiles of the maps of the swamp.
     * 
     * @param resources The resources of the game.
     * @return The pairs.
     */
    static TileAdjacency learn(Resources resources)
    {
        try (LevelBrush brush = new LevelBrush(resources))
        {
            for (final ResourceKey map : DuskStage.LEARNT)
            {
                brush.learn(LevelReader.load(resources, map, null, null));
            }
            return brush.getAdjacency(DuskStage.TILESET);
        }
    }

    /** The pairs of tiles seen. */
    private final TileAdjacency seen;
    /** The value of the sky. */
    private final int sky;
    /** The cells: the sky under the ground, the ground, its floor, the grass. */
    private final RandomBlocksGrid cells;
    /** The row of the floor. */
    private final int floor;

    /**
     * Cut the pattern.
     * 
     * @param map The map of {@link RandomBlocksTable#PATTERN}.
     * @param seen The pairs of tiles seen.
     */
    RandomBlocksPattern(TileLayer map, TileAdjacency seen)
    {
        super();

        this.seen = seen;
        sky = TileClasses.valueOf(RandomBlocksTable.SKY, 0);
        final RandomBlocksGrid ground = RandomBlocksGrid.cut(map, RandomBlocksTable.PATTERN, sky);
        floor = ground.getHeight() - 1;
        cells = new RandomBlocksGrid(ground.getWidth(), ground.getHeight() + 1, sky);
        cells.put(ground, 0, 0);
        for (int x = 0; x < cells.getWidth(); x++)
        {
            cells.set(x, floor + 1, TileClasses.valueOf(RandomBlocksTable.GRASS.get(x).intValue(), 0), 0);
        }
    }

    /**
     * Get the cells.
     * 
     * @return The cells.
     */
    RandomBlocksGrid getGrid()
    {
        return cells;
    }

    /**
     * Get the row of the floor.
     * 
     * @return The row, from the bottom of the cells.
     */
    int getFloor()
    {
        return floor;
    }

    /**
     * Get the value of the sky.
     * 
     * @return The value.
     */
    int getSky()
    {
        return sky;
    }

    /**
     * Put the ground of the pattern under the floors of a cut that have a trunk.
     * 
     * @param grid The cut.
     * @param lowest The lowest row of the cut that is in the map.
     */
    void clearTrunks(RandomBlocksGrid grid, int lowest)
    {
        for (int x = 0; x < grid.getWidth(); x++)
        {
            clearTrunk(grid, x, lowest);
        }
    }

    /**
     * Take away the creepers that a cut cuts, plain grass at their feet.
     * 
     * @param grid The cut.
     */
    void clearCreepers(RandomBlocksGrid grid)
    {
        final boolean[] cut = grid.findCut(RandomBlocksPattern::isCreeper);
        for (int i = 0; i < cut.length; i++)
        {
            if (cut[i])
            {
                final int x = i % grid.getWidth();
                final int y = i / grid.getWidth();
                final boolean foot = TileClasses.tileOf(grid.get(x, y)) >= RandomBlocksTable.FIRST_FOOT;
                grid.set(x, y, foot ? getGrass(grid, x, y) : sky, 0);
            }
        }
    }

    /**
     * Tell if a tile is a part of a creeper.
     * 
     * @param value The value of the tile.
     * @return {@code true} for a creeper or its foot.
     */
    private static boolean isCreeper(int value)
    {
        final int tile = TileClasses.tileOf(value);
        return tile >= RandomBlocksTable.FIRST_CREEPER && tile <= RandomBlocksTable.LAST_FOOT;
    }

    /**
     * Get the grass that fits between two cells.
     * 
     * @param grid The cut.
     * @param x The column.
     * @param y The row.
     * @return The first plain grass seen after the cell on the left and before the one on the right, when they are in
     *         the cut.
     */
    private int getGrass(RandomBlocksGrid grid, int x, int y)
    {
        final int left = grid.get(x - 1, y);
        final int right = grid.get(x + 1, y);
        for (int i = 0; i < cells.getWidth(); i++)
        {
            final int grass = cells.get(i, floor + 1);
            final boolean after = x == 0 || seen.getCount(TileAdjacency.HORIZONTAL, left, grass) > 0;
            final boolean last = x == grid.getWidth() - 1 || isCreeper(right);
            if (after && (last || seen.getCount(TileAdjacency.HORIZONTAL, grass, right) > 0))
            {
                return grass;
            }
        }
        return cells.get(0, floor + 1);
    }

    /**
     * Put the pattern on the two sides of a block.
     * 
     * @param block The block.
     * @param before The columns on the left.
     * @param entry The row of the floor on the left.
     * @param after The columns on the right.
     * @param exit The row of the floor on the right.
     */
    void put(RandomBlocksGrid block, int before, int entry, int after, int exit)
    {
        for (int x = 0; x < before; x++)
        {
            putColumn(block, x, entry, x);
        }
        for (int x = 1; x <= after; x++)
        {
            putColumn(block, block.getWidth() - x, exit, cells.getWidth() - x);
        }
    }

    /**
     * Put the ground of the pattern under each floor of the pattern in a column that reaches the bottom of the cut: the
     * trunks that hold the ground of the maps go down to their bottom, and a block has none.
     * 
     * @param grid The cells.
     * @param x The column.
     * @param lowest The lowest row of the cut that is in the map.
     */
    private void clearTrunk(RandomBlocksGrid grid, int x, int lowest)
    {
        for (int y = grid.getHeight() - 1; y > floor; y--)
        {
            final int phase = getPhase(grid.get(x, y));
            if (phase >= 0 && isTrunk(grid, x, y, lowest))
            {
                for (int under = 0; under < y; under++)
                {
                    grid.set(x, under, under < y - floor ? sky : cells.get(phase, floor - y + under), 0);
                }
            }
        }
    }

    /**
     * Get the column of the pattern whose floor is a tile.
     * 
     * @param value The value of the tile.
     * @return The column, -1 for none.
     */
    private int getPhase(int value)
    {
        for (int x = 0; x < cells.getWidth(); x++)
        {
            if (cells.get(x, floor) == value)
            {
                return x;
            }
        }
        return -1;
    }

    /**
     * Tell if the cells under a floor go down to the bottom of the cut, or of the map, without sky.
     * 
     * @param grid The cells.
     * @param x The column.
     * @param y The row of the floor.
     * @param lowest The lowest row of the cut that is in the map.
     * @return {@code true} if they do.
     */
    private static boolean isTrunk(RandomBlocksGrid grid, int x, int y, int lowest)
    {
        for (int under = lowest; under < y; under++)
        {
            if (TileClasses.tileOf(grid.get(x, under)) == RandomBlocksTable.SKY)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Put a column of the pattern in a block.
     * 
     * @param grid The cells.
     * @param x The column of the block.
     * @param ground The row of the floor.
     * @param phase The column of the pattern.
     */
    private void putColumn(RandomBlocksGrid grid, int x, int ground, int phase)
    {
        for (int row = 0; row < cells.getHeight(); row++)
        {
            grid.set(x, ground - floor + row, cells.get(phase, row), 0);
        }
    }

    /**
     * Get the columns of the pattern to add before a cut: the fewest that end with a column seen before the first of
     * the cut, none if the cut starts the pattern.
     * 
     * @param grid The cut.
     * @param entry The row of its ground on the left.
     * @return The columns, {@link #NONE} if no column of the pattern was seen there.
     */
    int getBefore(RandomBlocksGrid grid, int entry)
    {
        final boolean starts = getPhase(grid.get(0, entry)) == 0 && isSeen(grid, 0, entry, cells.getWidth() - 1, true);
        for (int count = starts ? 0 : LEAST; count <= cells.getWidth(); count++)
        {
            if (starts || isSeen(grid, 0, entry, count - 1, true))
            {
                return count;
            }
        }
        return NONE;
    }

    /**
     * Get the columns of the pattern to add after a cut: the fewest that start with a column seen after the last of
     * the cut, at least one: a block ends with the last column of the pattern itself, which every block was made to
     * follow.
     * 
     * @param grid The cut.
     * @param exit The row of its ground on the right.
     * @return The columns, {@link #NONE} if no column of the pattern was seen there.
     */
    int getAfter(RandomBlocksGrid grid, int exit)
    {
        final int last = grid.getWidth() - 1;
        for (int count = LEAST; count <= cells.getWidth(); count++)
        {
            if (isSeen(grid, last, exit, cells.getWidth() - count, false))
            {
                return count;
            }
        }
        return NONE;
    }

    /**
     * Tell if a column of a cut and a column of the pattern were seen side by side.
     * 
     * @param grid The cut.
     * @param x The column of the cut.
     * @param ground The row of its ground.
     * @param phase The column of the pattern.
     * @param before {@code true} if the pattern is on the left.
     * @return {@code true} if each pair of cells was seen.
     */
    private boolean isSeen(RandomBlocksGrid grid, int x, int ground, int phase, boolean before)
    {
        for (int y = 0; y < grid.getHeight(); y++)
        {
            final int cell = grid.get(x, y);
            final int side = cells.get(phase, floor + y - ground);
            final int count = before ? seen.getCount(TileAdjacency.HORIZONTAL, side, cell)
                                     : seen.getCount(TileAdjacency.HORIZONTAL, cell, side);
            if (count == 0)
            {
                return false;
            }
        }
        return true;
    }
}
