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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.level.TileLayer;

/**
 * The reading of the columns of the lines of the maps of a tileset ({@link LineSet}, batch F6).
 */
final class LineLearner
{
    /** Rows above and under a column where a surface beside it makes it part of the line, not an end. */
    private static final int NEAR = 2;

    /** The set learning, for its classes and pairs. */
    private final LineSet set;
    /** The columns seen by group, with their count. */
    private final Map<LineSet.Group, Map<Shape, int[]>> seen = new LinkedHashMap<>();
    /** The columns of line seen by fill. */
    private final Map<Integer, int[]> fills = new LinkedHashMap<>();

    /**
     * Create the reading.
     * 
     * @param set The set learning.
     */
    LineLearner(LineSet set)
    {
        this.set = set;
    }

    /**
     * Read the columns of a map.
     * 
     * @param layer The tile layer.
     */
    void learn(TileLayer layer)
    {
        for (int tx = 0; tx < layer.width(); tx++)
        {
            for (int ty = layer.height() - 1; ty >= 0; ty--)
            {
                if (isTop(layer, tx, ty))
                {
                    learnAt(layer, tx, ty);
                }
            }
        }
    }

    /**
     * Store what was read, the most frequent fill first.
     * 
     * @param stacks The columns by group, filled.
     * @param counts The fills and their columns of line, filled.
     */
    void store(Map<LineSet.Group, List<LineSet.Stack>> stacks, Map<Integer, Integer> counts)
    {
        final List<Map.Entry<Integer, int[]>> order = new ArrayList<>(fills.entrySet());
        order.sort((a, b) -> a.getValue()[0] == b.getValue()[0] ? Integer.compare(a.getKey().intValue(),
                                                                                  b.getKey().intValue())
                                                                 : Integer.compare(b.getValue()[0], a.getValue()[0]));
        order.forEach(entry -> counts.put(entry.getKey(), Integer.valueOf(entry.getValue()[0])));
        for (final Map.Entry<LineSet.Group, Map<Shape, int[]>> group : seen.entrySet())
        {
            final List<LineSet.Stack> list = new ArrayList<>();
            group.getValue()
                 .forEach((shape, count) -> list.add(new LineSet.Stack(shape.cells(), shape.above(), count[0])));
            stacks.put(group.getKey(), Collections.unmodifiableList(list));
        }
    }

    /**
     * Tell if a cell is the top surface cell of a column of a line.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if a surface without a surface above.
     */
    private boolean isTop(TileLayer layer, int tx, int ty)
    {
        return set.isSurface(value(layer, tx, ty))
               && (ty + 1 >= layer.height() || !set.isSurface(value(layer, tx, ty + 1)));
    }

    /**
     * Learn the column of a top surface cell, and the ends beside it.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row of the top surface cell.
     */
    private void learnAt(TileLayer layer, int tx, int ty)
    {
        final LineSet.Column column = set.columnAt(layer, tx, ty);
        final Shape shape = column == null ? null : walk(layer, tx, ty, column.cells());
        if (shape != null)
        {
            final int fill = shape.fill();
            add(new LineSet.Group(fill, column.kind(), LineSet.Part.LINE), shape);
            fills.computeIfAbsent(Integer.valueOf(fill), key -> new int[1])[0]++;
            learnEnd(layer, tx - 1, ty, new LineSet.Group(fill, column.kind(), LineSet.Part.LEFT));
            learnEnd(layer, tx + 1, ty, new LineSet.Group(fill, column.kind(), LineSet.Part.RIGHT));
        }
    }

    /**
     * Learn the column beside a column of a line if it ends the line.
     * 
     * @param layer The layer.
     * @param tx The column beside.
     * @param ty The row of the top surface cell of the line.
     * @param group The group of the end.
     */
    private void learnEnd(TileLayer layer, int tx, int ty, LineSet.Group group)
    {
        boolean end = tx >= 0 && tx < layer.width();
        for (int y = Math.max(0, ty - NEAR); end && y <= Math.min(layer.height() - 1, ty + NEAR); y++)
        {
            end = !set.isSurface(value(layer, tx, y));
        }
        final Shape shape = end ? walk(layer, tx, ty, 0) : null;
        if (shape != null && shape.fill() == group.fill())
        {
            add(group, shape);
        }
    }

    /**
     * Add a column seen.
     * 
     * @param group The group.
     * @param shape The column.
     */
    private void add(LineSet.Group group, Shape shape)
    {
        seen.computeIfAbsent(group, key -> new LinkedHashMap<>()).computeIfAbsent(shape, key -> new int[1])[0]++;
    }

    /**
     * Read a column: from the sky above a row down to a fill.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row of its top.
     * @param surfaces The surface cells from its top, kept even if they repeat.
     * @return The column, {@code null} if it crosses a surface or a mark, or misses the sky or a fill.
     */
    private Shape walk(TileLayer layer, int tx, int ty, int surfaces)
    {
        final List<Integer> above = up(layer, tx, ty);
        final List<Integer> under = above == null ? null : down(layer, tx, ty, surfaces);
        if (under == null)
        {
            return null;
        }
        final List<Integer> cells = new ArrayList<>(above);
        cells.addAll(under);
        return new Shape(List.copyOf(cells), above.size(), value(layer, tx, ty - under.size()));
    }

    /**
     * Read the cells from a row down to a fill.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row of its top.
     * @param surfaces The surface cells from its top, kept even if they repeat.
     * @return The cells, the highest first, {@code null} if they cross a surface or a mark or miss a fill.
     */
    private List<Integer> down(TileLayer layer, int tx, int ty, int surfaces)
    {
        final List<Integer> cells = new ArrayList<>();
        final int last = Math.max(0, ty - LineSet.MAX_LENGTH + 1);
        int y = ty;
        boolean going = true;
        while (going && y >= last)
        {
            final boolean under = ty - y >= surfaces;
            going = !isFillUnder(layer, tx, y, under) && !isBlocked(layer, tx, y, under);
            if (going)
            {
                cells.add(Integer.valueOf(value(layer, tx, y)));
                y--;
            }
        }
        return isFillUnder(layer, tx, y, ty - y >= surfaces) ? cells : null;
    }

    /**
     * Tell if a cell stops a column: marked, or a surface under the surface cells of the column.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row.
     * @param under {@code true} if under the surface cells.
     * @return {@code true} if it stops the column.
     */
    private boolean isBlocked(TileLayer layer, int tx, int ty, boolean under)
    {
        return isMarked(layer, tx, ty) || under && set.isSurface(value(layer, tx, ty));
    }

    /**
     * Tell if a cell is a fill under the surface cells of a column.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row, negative under the map.
     * @param under {@code true} if under the surface cells.
     * @return {@code true} for a fill.
     */
    private boolean isFillUnder(TileLayer layer, int tx, int ty, boolean under)
    {
        return ty >= 0 && under && set.isFill(value(layer, tx, ty));
    }

    /**
     * Read the cells above a row up to the sky.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row.
     * @return The cells, the highest first, {@code null} if there are too many or one is a surface or marked.
     */
    private List<Integer> up(TileLayer layer, int tx, int ty)
    {
        final List<Integer> above = new ArrayList<>();
        int y = ty + 1;
        boolean valid = true;
        while (valid && y < layer.height() && value(layer, tx, y) != set.getSky())
        {
            final int value = value(layer, tx, y);
            valid = above.size() < LineSet.MAX_ABOVE && !isMarked(layer, tx, y) && !set.isSurface(value);
            above.add(0, Integer.valueOf(value));
            y++;
        }
        return valid ? above : null;
    }

    /**
     * Tell if a cell is marked, by its tile or by the layer.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if marked.
     */
    private boolean isMarked(TileLayer layer, int tx, int ty)
    {
        return layer.hasMarks() && layer.getMarks(tx, ty) != 0 || set.isMarked(value(layer, tx, ty));
    }

    /**
     * Get the value of a cell.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row.
     * @return The value.
     */
    private static int value(TileLayer layer, int tx, int ty)
    {
        return BrushMeasure.valueAt(layer, tx, ty);
    }

    /**
     * A column read.
     * 
     * @param cells The values from the top of the cells above its top down to the cell above the fill.
     * @param above The cells above its top.
     * @param fill The fill under it.
     */
    private record Shape(List<Integer> cells, int above, int fill)
    {
        // Value.
    }
}
