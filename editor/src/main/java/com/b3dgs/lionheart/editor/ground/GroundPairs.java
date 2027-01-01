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
package com.b3dgs.lionheart.editor.ground;

import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * What the maps of a tileset put side by side: a pair of tiles seen in a map costs nothing, another one costs more the
 * more the pixels that touch differ. The squares of four cells seen give the context of a pair.
 */
public final class GroundPairs
{
    /** What an unseen pair costs at least. */
    private static final double UNSEEN = 0.3;
    /** What the distance of its pixels adds. */
    private static final double PIXELS = 6.0;
    /** What an unseen square costs at least. */
    private static final double SQUARE = 0.2;
    /** What the distance of its pixels adds. */
    private static final double SQUARE_PIXELS = 3.0;
    /** The number of bits that remember the squares, a power of two. */
    private static final int BITS = 1 << 26;
    /** Spreads the squares over the bits. */
    private static final long SPREAD = 0x9E37_79B9_7F4A_7C15L;
    /** The shift of a hash to its best bits. */
    private static final int SHIFT = 38;

    /** The tiles. */
    private final GroundTiles tiles;
    /** The value around the grounds: the sky, or the inside of a cave. */
    private final int outside;
    /** The plain value that fills the grounds. */
    private final int inside;
    /** The number of values. */
    private final int count;
    /** The cost of each pair side by side, 0 for a seen one. */
    private final double[][] beside;
    /** The cost of each pair one over the other, 0 for a seen one. */
    private final double[][] over;
    /** The squares seen. */
    private final BitSet squares = new BitSet(BITS);

    /**
     * Learn the pairs.
     * 
     * @param tiles The tiles.
     * @param maps The maps.
     */
    public GroundPairs(GroundTiles tiles, List<GroundMap> maps)
    {
        super();
        this.tiles = tiles;
        count = tiles.getNone() + 1;
        beside = new double[count][count];
        over = new double[count][count];
        for (int i = 0; i < count; i++)
        {
            for (int j = 0; j < count; j++)
            {
                beside[i][j] = UNSEEN + PIXELS * tiles.getBeside(i, j);
                over[i][j] = UNSEEN + PIXELS * tiles.getOver(i, j);
            }
        }
        final int[] uses = new int[count];
        for (final GroundMap map : maps)
        {
            learn(map, uses);
        }
        outside = findMost(uses, i -> true);
        inside = findMost(uses, i -> isInside(i) && beside[i][i] <= 0.0 && over[i][i] <= 0.0);
        beside[outside][outside] = 0.0;
        over[outside][outside] = 0.0;
    }

    /**
     * Find the value used the most.
     * 
     * @param uses The number of cells of each value.
     * @param concerned Tells whether a value counts.
     * @return The value, -1 if none counts.
     */
    private static int findMost(int[] uses, IntPredicate concerned)
    {
        int most = -1;
        for (int i = 0; i < uses.length; i++)
        {
            most = concerned.test(i) && (most < 0 || uses[i] > uses[most]) ? i : most;
        }
        return most;
    }

    /**
     * Learn the pairs of a map.
     * 
     * @param map The map.
     * @param uses The number of cells of each value, increased.
     */
    private void learn(GroundMap map, int[] uses)
    {
        for (int y = 0; y < map.getHeight(); y++)
        {
            for (int x = 0; x < map.getWidth(); x++)
            {
                final int value = map.get(x, y);
                final int right = map.get(x + 1, y);
                final int up = map.get(x, y + 1);
                uses[value]++;
                if (map.isIn(x + 1, y))
                {
                    beside[value][right] = 0.0;
                }
                if (map.isIn(x, y + 1))
                {
                    over[value][up] = 0.0;
                }
                if (map.isIn(x + 1, y + 1))
                {
                    squares.set(hash(value, right, up, map.get(x + 1, y + 1)));
                }
            }
        }
    }

    /**
     * Get the bit of a square.
     * 
     * @param value The value at the bottom left.
     * @param right The one on its right.
     * @param up The one over it.
     * @param corner The last one.
     * @return The bit.
     */
    private int hash(int value, int right, int up, int corner)
    {
        final long key = ((value * (long) count + right) * count + up) * count + corner;
        return (int) (key * SPREAD >>> SHIFT);
    }

    /**
     * Get the tiles.
     * 
     * @return The tiles.
     */
    public GroundTiles getTiles()
    {
        return tiles;
    }

    /**
     * Get the value around the grounds.
     * 
     * @return The value.
     */
    public int getOutside()
    {
        return outside;
    }

    /**
     * Get the plain value that fills the grounds.
     * 
     * @return The value, below 0 if the maps have none.
     */
    int getInside()
    {
        return inside;
    }

    /**
     * Tell whether a value is the plain inside of a ground.
     * 
     * @param value The value.
     * @return {@code true} if it is, never for the one around the grounds.
     */
    boolean isInside(int value)
    {
        return value != outside && tiles.isPlain(value);
    }

    /**
     * Tell whether a value is part of the body of a ground.
     * 
     * @param value The value.
     * @return {@code true} if it is neither the outside nor a plain inside.
     */
    boolean isBody(int value)
    {
        return value != outside && !isInside(value);
    }

    /**
     * Get the cost of a pair side by side.
     * 
     * @param left The left value.
     * @param right The right one.
     * @return The cost, 0 for a pair seen.
     */
    public double getBeside(int left, int right)
    {
        return beside[left][right];
    }

    /**
     * Get the cost of a pair one over the other.
     * 
     * @param low The lower value.
     * @param high The upper one.
     * @return The cost, 0 for a pair seen.
     */
    public double getOver(int low, int high)
    {
        return over[low][high];
    }

    /**
     * Get the cost of a square of four cells never seen.
     * 
     * @param value The value at the bottom left.
     * @param right The one on its right.
     * @param up The one over it.
     * @param corner The last one.
     * @return The cost, 0 for a square seen.
     */
    double getSquare(int value, int right, int up, int corner)
    {
        double cost = 0.0;
        if (!squares.get(hash(value, right, up, corner)))
        {
            cost = SQUARE + SQUARE_PIXELS * tiles.getBeside(value, right) + SQUARE_PIXELS * tiles.getBeside(up, corner);
        }
        return cost;
    }

    /**
     * Get the values of a column of the outside.
     * 
     * @return The values.
     */
    int[] createColumn()
    {
        final int[] column = new int[GroundColumn.ROWS];
        Arrays.fill(column, outside);
        return column;
    }
}
