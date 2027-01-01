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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionheart.editor.ground.GroundColumn.Bottom;

/**
 * Cuts the maps of a tileset into columns of ground: each surface of each column of a map, with its body down to the
 * outside, to the plain inside of the ground or to the bottom of the map, and with the small things that grow on it,
 * once with them and once without.
 */
final class GroundLearner
{
    /** The rows of a body that a column holds. */
    private static final int BODY = 12;
    /** What the cut of a ground that goes on costs. */
    private static final double CUT = 4.0;

    /** The pairs seen. */
    private final GroundPairs pairs;
    /** The columns found with the number of times each was seen. */
    private final List<GroundColumn> columns = new ArrayList<>();
    /** The index of each column. */
    private final Map<GroundColumn, Integer> indexes = new HashMap<>();
    /** The pairs of columns that follow each other in a map: the left one in the high bits. */
    private final Set<Long> follows = new HashSet<>();
    /** The number of times each column was seen. */
    private final List<Integer> uses = new ArrayList<>();

    /**
     * Create the learner.
     * 
     * @param pairs The pairs seen.
     */
    GroundLearner(GroundPairs pairs)
    {
        super();
        this.pairs = pairs;
    }

    /**
     * Get the columns found.
     * 
     * @return The columns, each once.
     */
    List<GroundColumn> getColumns()
    {
        return columns;
    }

    /**
     * Get the number of times a column was seen.
     * 
     * @param column The index of the column.
     * @return The number of times.
     */
    int getUses(int column)
    {
        return uses.get(column).intValue();
    }

    /**
     * Tell whether a column was seen on the right of another one.
     * 
     * @param left The index of the left one.
     * @param right The index of the right one.
     * @return {@code true} if it was.
     */
    boolean isFollowing(int left, int right)
    {
        return follows.contains(Long.valueOf(join(left, right)));
    }

    /**
     * Get the pairs of columns that follow each other.
     * 
     * @return The pairs, the left one in the high bits.
     */
    Set<Long> getFollows()
    {
        return follows;
    }

    /**
     * Join two indexes.
     * 
     * @param left The left one.
     * @param right The right one.
     * @return Both.
     */
    private static long join(int left, int right)
    {
        return (long) left << Integer.SIZE | right;
    }

    /**
     * Learn the columns of a map.
     * 
     * @param map The map.
     */
    void learn(GroundMap map)
    {
        final GroundScan scan = new GroundScan(pairs, map);
        Map<Integer, List<Integer>> before = Map.of();
        Map<Integer, List<Integer>> here = new HashMap<>();
        int x = 0;
        for (final GroundScan.Found one : scan.getFound())
        {
            if (one.x() != x)
            {
                before = one.x() == x + 1 ? here : Map.of();
                here = new HashMap<>();
                x = one.x();
            }
            for (final GroundColumn column : cut(scan, one))
            {
                final int index = add(column);
                before.getOrDefault(Integer.valueOf(one.left()), List.of())
                      .forEach(left -> follows.add(Long.valueOf(join(left.intValue(), index))));
                here.computeIfAbsent(Integer.valueOf(one.right()), key -> new ArrayList<>())
                    .add(Integer.valueOf(index));
            }
        }
    }

    /**
     * Add a column.
     * 
     * @param column The column.
     * @return Its index.
     */
    private int add(GroundColumn column)
    {
        final Integer known = indexes.putIfAbsent(column, Integer.valueOf(columns.size()));
        final int index = known == null ? columns.size() : known.intValue();
        if (known == null)
        {
            columns.add(column);
            uses.add(Integer.valueOf(1));
        }
        else
        {
            uses.set(index, Integer.valueOf(uses.get(index).intValue() + 1));
        }
        return index;
    }

    /**
     * Cut the columns of a surface.
     * 
     * @param scan The map.
     * @param found The surface.
     * @return The columns: with what grows on it, if any, and without.
     */
    private List<GroundColumn> cut(GroundScan scan, GroundScan.Found found)
    {
        final GroundMap map = scan.getMap();
        final int[] cells = pairs.createColumn();
        final int[] marks = new int[GroundColumn.ROWS];
        final int base = getBase(found);
        final int row = base + GroundColumn.DOWN;
        final Bottom bottom = getBottom(map, found);
        cutBody(map, found, bottom, cells, marks);
        final List<GroundColumn> cut = new ArrayList<>();
        final double deep = bottom == Bottom.DEEP ? CUT : 0.0;
        final int over = found.y() + 1;
        double plant = 0.0;
        if (map.isIn(found.x(), over) && pairs.isBody(map.get(found.x(), over)))
        {
            copy(map, found.x(), over, base, cells, marks);
            plant = pairs.getOver(map.get(found.x(), over), pairs.getOutside());
        }
        final int[] grown = cells.clone();
        final int[] grownMarks = marks.clone();
        cutGrown(scan, found, grown, grownMarks);
        final int surface = map.get(found.x(), found.y());
        final int left = found.left() - 2 * row;
        final int right = found.right() - 2 * row;
        if (!Arrays.equals(cells, grown))
        {
            cut.add(new GroundColumn(grown, grownMarks, left, right, bottom, true, surface, deep));
        }
        cut.add(new GroundColumn(cells, marks, left, right, bottom, false, surface, deep + plant));
        return cut;
    }

    /**
     * Cut the ground under a surface.
     * 
     * @param map The map.
     * @param found The surface.
     * @param bottom How the ground ends.
     * @param cells The cells of the column.
     * @param marks The marks of the column.
     */
    private void cutBody(GroundMap map, GroundScan.Found found, Bottom bottom, int[] cells, int[] marks)
    {
        final int base = getBase(found);
        for (int y = Math.max(base, found.end() + 1); y <= found.y(); y++)
        {
            copy(map, found.x(), y, base, cells, marks);
        }
        if (bottom == Bottom.FILLED && pairs.getInside() >= 0)
        {
            for (int y = base; y <= found.end(); y++)
            {
                cells[y - base] = y == found.end() ? map.get(found.x(), y) : pairs.getInside();
            }
        }
    }

    /**
     * Cut what grows over a surface.
     * 
     * @param scan The map.
     * @param found The surface.
     * @param cells The cells of the column.
     * @param marks The marks of the column.
     */
    private static void cutGrown(GroundScan scan, GroundScan.Found found, int[] cells, int[] marks)
    {
        final GroundMap map = scan.getMap();
        for (int y = found.y() + 2; map.isIn(found.x(), y) && !scan.isBody(found.x(), y); y++)
        {
            if (scan.isSmall(found.x(), y))
            {
                copy(map, found.x(), y, getBase(found), cells, marks);
            }
        }
    }

    /**
     * Get the row of the first cell of the column of a surface.
     * 
     * @param found The surface.
     * @return The row.
     */
    private static int getBase(GroundScan.Found found)
    {
        return Math.floorDiv(Math.min(found.left(), found.right()), 2) - 1 - GroundColumn.DOWN;
    }

    /**
     * Copy a cell of a map to a column.
     * 
     * @param map The map.
     * @param x The column of the map.
     * @param y The row of the map.
     * @param base The row of the first cell of the column.
     * @param cells The cells of the column.
     * @param marks The marks of the column.
     */
    private static void copy(GroundMap map, int x, int y, int base, int[] cells, int[] marks)
    {
        if (y - base >= 0 && y - base < cells.length)
        {
            cells[y - base] = map.get(x, y);
            marks[y - base] = map.getMarks(x, y);
        }
    }

    /**
     * Get how the ground under a surface ends.
     * 
     * @param map The map.
     * @param found The surface.
     * @return How it ends.
     */
    private Bottom getBottom(GroundMap map, GroundScan.Found found)
    {
        final Bottom bottom;
        if (found.y() - found.end() > BODY)
        {
            bottom = Bottom.DEEP;
        }
        else if (found.end() < 0)
        {
            bottom = Bottom.OPEN;
        }
        else if (map.get(found.x(), found.end()) == pairs.getOutside())
        {
            bottom = Bottom.HANGING;
        }
        else
        {
            bottom = Bottom.FILLED;
        }
        return bottom;
    }
}
