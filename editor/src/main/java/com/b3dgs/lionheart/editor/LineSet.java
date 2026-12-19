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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileCollision;

/**
 * The columns learnt along the lines of ground of the maps of a tileset (batch F6). A line is a run of surface cells,
 * a floor or a slope without marks, the top one of each column with no surface above it. For each, the column of
 * values is learnt from the first sky above it (the most frequent value: grass, a stem) down to the first value of
 * fill, a value whose pairs with itself were seen in both directions (the sky under a floating ground, the inside of
 * a ground). At each end of a line, the column beside it, from the sky to the same fill, is learnt as the end of that
 * side. The columns are grouped by their fill, the kind of their line (the classes of its surface cells: a floor, each
 * half of a gentle slope, a steep slope of two cells) and their part: a column of the line, a left end, a right end.
 * A column is left out when it crosses another surface or a marked cell, does not reach the sky within
 * {@link #MAX_ABOVE} cells or a fill within {@link #MAX_LENGTH} cells.
 * 
 * <p>
 * The pairs come from the {@link TileAdjacency} of the engine, learnt from the same maps. A column learnt is a seen
 * vertical sequence; two columns side by side fit when every pair of values they make in a row fits, the sky
 * taken above them and the fill below. A pair fits when it was seen, or, for a set {@link #withEdges(LineEdges)}, when
 * the pixels of its touching edges agree (batch F9): the joins seen only are the default, as learnt.
 * </p>
 */
public final class LineSet
{
    /** Most cells of a column from its top surface cell down (batch F6, about twice the usual swamp ground). */
    public static final int MAX_LENGTH = 12;
    /** Most cells of a column above its top surface cell (batch F6). */
    public static final int MAX_ABOVE = 4;
    /** No offset between two kinds: they cannot follow each other. */
    static final int NONE = Integer.MIN_VALUE;
    /** Half cells of the floor line above the bottom of its cell. */
    private static final int FLOOR_HALVES = 2;
    /** Mask of an int as a long. */
    private static final long INT_MASK = 0xFFFF_FFFFL;

    /**
     * Learn the columns of the maps of a tileset.
     * 
     * @param adjacency The pairs of the tileset, learnt from the maps.
     * @param sky The value around the lines, the most frequent of the maps.
     * @param layers The tile layers of the maps, of that tileset.
     * @return The columns learnt.
     * @throws IllegalArgumentException If a layer is of another tileset.
     */
    public static LineSet learn(TileAdjacency adjacency, int sky, Iterable<TileLayer> layers)
    {
        final LineSet set = new LineSet(adjacency, sky);
        final LineLearner learner = new LineLearner(set);
        for (final TileLayer layer : layers)
        {
            if (!layer.tileset().equals(set.classes.getTilesetId()))
            {
                throw new IllegalArgumentException("Another tileset: " + layer.tileset());
            }
            learner.learn(layer);
        }
        learner.store(set.stacks, set.fills);
        return set;
    }

    /**
     * Get the key of a slope.
     * 
     * @param left The left height in half cells.
     * @param right The right height in half cells.
     * @return The key.
     */
    private static long key(int left, int right)
    {
        return (long) left << Integer.SIZE ^ right & INT_MASK;
    }

    /**
     * Get the rows between the tops of two kinds side by side.
     * 
     * @param left The kind on the left.
     * @param right The kind on the right.
     * @return The top of the right one minus the top of the left one, {@link #NONE} if they do not meet.
     */
    static int offset(Kind left, Kind right)
    {
        final int halves = left.right() - right.left();
        if (halves % Line.HALVES != 0)
        {
            return NONE;
        }
        return halves / Line.HALVES;
    }

    /**
     * Tell if a line drawn can join two kinds: they meet, and the first ends on a whole cell or the second goes on
     * with the same slope (a polyline has its points on whole cells).
     * 
     * @param left The kind on the left.
     * @param right The kind on the right.
     * @return {@code true} if they can follow each other.
     */
    static boolean joins(Kind left, Kind right)
    {
        return offset(left, right) != NONE
               && (left.right() % Line.HALVES == 0 || left.right() - left.left() == right.right() - right.left());
    }

    /** The classes of the tileset. */
    private final TileClasses classes;
    /** The pairs of the tileset. */
    private final TileAdjacency adjacency;
    /** The edges of the tiles that accept the pairs not seen, {@code null} for the pairs seen only. */
    private final LineEdges edges;
    /** The value around the lines. */
    private final int sky;
    /** The class of the floor, -1 for none. */
    private final int floor;
    /** The classes of the slopes by their heights in half cells. */
    private final Map<Long, Integer> slopes = new HashMap<>();
    /** The surface classes. */
    private final boolean[] surface;
    /** The fills, the most frequent first, and their columns of line seen. */
    private final Map<Integer, Integer> fills = new LinkedHashMap<>();
    /** The columns by group. */
    private final Map<Group, List<Stack>> stacks = new LinkedHashMap<>();
    /** The values of the columns by group. */
    private final Map<Group, int[][]> arrays = new HashMap<>();
    /** The cells above the top of the columns by group. */
    private final Map<Group, int[]> aboves = new HashMap<>();
    /** The pairs that do not fit of the columns side by side. */
    private final Map<Join, byte[]> cores = new HashMap<>();

    /**
     * Create an empty set.
     * 
     * @param adjacency The pairs of the tileset.
     * @param sky The value around the lines.
     */
    private LineSet(TileAdjacency adjacency, int sky)
    {
        this.adjacency = adjacency;
        this.sky = sky;
        edges = null;
        classes = adjacency.getClasses();
        surface = new boolean[classes.getCount()];
        int found = -1;
        for (int i = 0; i < classes.getCount(); i++)
        {
            if (isFloor(i))
            {
                found = i;
                surface[i] = true;
            }
            else if (isSlope(i))
            {
                slopes.put(Long.valueOf(key(halves(classes.getSlopeLeft(i)), halves(classes.getSlopeRight(i)))),
                           Integer.valueOf(i));
                surface[i] = true;
            }
        }
        floor = found;
    }

    /**
     * Create the set of one fill with some of the columns of another.
     * 
     * @param other The other set.
     * @param fill The fill.
     * @param kept The columns kept by group, of that fill.
     */
    LineSet(LineSet other, int fill, Map<Group, List<Stack>> kept)
    {
        adjacency = other.adjacency;
        edges = other.edges;
        classes = other.classes;
        sky = other.sky;
        floor = other.floor;
        slopes.putAll(other.slopes);
        surface = other.surface.clone();
        int count = 0;
        for (final Map.Entry<Group, List<Stack>> group : kept.entrySet())
        {
            if (!group.getValue().isEmpty())
            {
                stacks.put(group.getKey(), List.copyOf(group.getValue()));
                if (group.getKey().part() == Part.LINE)
                {
                    count += group.getValue().stream().mapToInt(Stack::count).sum();
                }
            }
        }
        fills.put(Integer.valueOf(fill), Integer.valueOf(count));
    }

    /**
     * Create the same set with another judge of its pairs.
     * 
     * @param other The other set.
     * @param edges The edges of the tiles, {@code null} for the pairs seen only.
     */
    private LineSet(LineSet other, LineEdges edges)
    {
        adjacency = other.adjacency;
        this.edges = edges;
        classes = other.classes;
        sky = other.sky;
        floor = other.floor;
        slopes.putAll(other.slopes);
        surface = other.surface.clone();
        fills.putAll(other.fills);
        stacks.putAll(other.stacks);
    }

    /**
     * Get the same columns, their pairs fitting when seen or when their edges agree (batch F9).
     * 
     * @param edges The edges of the tiles of the set, {@code null} for the pairs seen only.
     * @return The set judged by the edges.
     */
    public LineSet withEdges(LineEdges edges)
    {
        return new LineSet(this, edges);
    }

    /**
     * Get the edges that judge the pairs not seen.
     * 
     * @return The edges, {@code null} for the pairs seen only.
     */
    public LineEdges getEdges()
    {
        return edges;
    }

    /**
     * Get a height in half cells.
     * 
     * @param height The height in cells.
     * @return The half cells.
     */
    private static int halves(double height)
    {
        return (int) Math.round(height * Line.HALVES);
    }

    /**
     * Tell if a class is the floor: no collision but on its top, no marks.
     * 
     * @param index The class.
     * @return {@code true} for the floor.
     */
    private boolean isFloor(int index)
    {
        return classes.getMarks(index) == 0
               && classes.getCollision(index) == TileCollision.EMPTY
               && classes.getSides(index) == TileSides.TOP;
    }

    /**
     * Tell if a class is a slope of a line: no sides, no marks.
     * 
     * @param index The class.
     * @return {@code true} for a slope.
     */
    private boolean isSlope(int index)
    {
        return classes.getMarks(index) == 0
               && classes.getCollision(index) == TileCollision.SLOPE
               && classes.getSides(index) == TileSides.NONE;
    }

    /**
     * Tell if a value is a surface: a floor or a slope without marks.
     * 
     * @param value The value.
     * @return {@code true} for a surface.
     */
    boolean isSurface(int value)
    {
        return surface[classes.classOf(value)];
    }

    /**
     * Tell if a value has marks in the tileset.
     * 
     * @param value The value.
     * @return {@code true} if marked.
     */
    boolean isMarked(int value)
    {
        return classes.getMarks(classes.classOf(value)) != 0;
    }

    /**
     * Tell if a value is a fill: its pair with itself seen in both directions.
     * 
     * @param value The value.
     * @return {@code true} for a fill.
     */
    boolean isFill(int value)
    {
        return seen(TileAdjacency.HORIZONTAL, value, value) && seen(TileAdjacency.VERTICAL, value, value);
    }

    /**
     * Get the column of a line between two heights.
     * 
     * @param tx The column.
     * @param left The height of the line on its left edge, in half cells.
     * @param right The height of the line on its right edge, in half cells.
     * @return The column, its kind {@code null} if the tileset has no class for it.
     */
    Column column(int tx, int left, int right)
    {
        if (left == right)
        {
            final int top = Math.floorDiv(left, Line.HALVES) - 1;
            final boolean fits = Math.floorMod(left, Line.HALVES) == 0 && floor >= 0;
            final Kind kind = new Kind(List.of(Integer.valueOf(floor)), FLOOR_HALVES, FLOOR_HALVES);
            return new Column(tx, top, 1, fits ? kind : null);
        }
        final int low = Math.floorDiv(Math.min(left, right), Line.HALVES);
        final int high = Math.ceilDiv(Math.max(left, right), Line.HALVES) - 1;
        final List<Integer> cells = new ArrayList<>();
        for (int y = high; y >= low; y--)
        {
            final Integer slope = slopes.get(Long.valueOf(key(left - Line.HALVES * y, right - Line.HALVES * y)));
            if (slope != null)
            {
                cells.add(slope);
            }
        }
        final Kind kind;
        if (cells.size() == high - low + 1)
        {
            kind = new Kind(List.copyOf(cells), left - Line.HALVES * high, right - Line.HALVES * high);
        }
        else
        {
            kind = null;
        }
        return new Column(tx, high, high - low + 1, kind);
    }

    /**
     * Get the column of a top surface cell of a map, if its cells are those of a line.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row of its top cell.
     * @return The column, {@code null} if the cells are not those of a line.
     */
    Column columnAt(TileLayer layer, int tx, int ty)
    {
        final int top = classes.classOf(BrushMeasure.valueAt(layer, tx, ty));
        final Column column;
        if (top == floor)
        {
            column = column(tx, Line.HALVES * ty + FLOOR_HALVES, Line.HALVES * ty + FLOOR_HALVES);
        }
        else
        {
            column = column(tx,
                            Line.HALVES * ty + halves(classes.getSlopeLeft(top)),
                            Line.HALVES * ty + halves(classes.getSlopeRight(top)));
        }
        boolean match = column.kind() != null && column.top() == ty && ty - column.cells() + 1 >= 0;
        for (int i = 0; match && i < column.cells(); i++)
        {
            match = classes.classOf(BrushMeasure.valueAt(layer, tx, ty - i)) == column.kind()
                                                                                       .classes()
                                                                                       .get(i)
                                                                                       .intValue();
        }
        return match ? column : null;
    }

    /**
     * Get the columns of a line.
     * 
     * @param line The line.
     * @return The columns, from the left.
     */
    public List<Column> columns(Line line)
    {
        final int[] heights = line.edges();
        final List<Column> columns = new ArrayList<>();
        for (int i = 0; i + 1 < heights.length; i++)
        {
            columns.add(column(line.first() + i, heights[i], heights[i + 1]));
        }
        return columns;
    }

    /**
     * Tell if a pair was seen in the maps.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} (left then right) or {@link TileAdjacency#VERTICAL} (lower
     *            then upper).
     * @param first The first value.
     * @param second The second value.
     * @return {@code true} if seen.
     */
    boolean seen(int direction, int first, int second)
    {
        return adjacency.getCount(direction, first, second) > 0;
    }

    /**
     * Tell if a pair fits: seen in the maps, or accepted by the edges of its tiles when the set has them.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} (left then right) or {@link TileAdjacency#VERTICAL} (lower
     *            then upper).
     * @param first The first value.
     * @param second The second value.
     * @return {@code true} if it fits.
     */
    boolean fits(int direction, int first, int second)
    {
        return seen(direction, first, second) || edges != null && edges.accepts(direction, first, second);
    }

    /**
     * Get the classes of the tileset.
     * 
     * @return The classes.
     */
    public TileClasses getClasses()
    {
        return classes;
    }

    /**
     * Get the value around the lines.
     * 
     * @return The sky.
     */
    public int getSky()
    {
        return sky;
    }

    /**
     * Get the fills, the most frequent first.
     * 
     * @return The fills.
     */
    public List<Integer> getFills()
    {
        return List.copyOf(fills.keySet());
    }

    /**
     * Get the count of the columns of line of a fill seen in the maps.
     * 
     * @param fill The fill.
     * @return The count.
     */
    public int getSeen(int fill)
    {
        return fills.getOrDefault(Integer.valueOf(fill), Integer.valueOf(0)).intValue();
    }

    /**
     * Get the kinds of the lines of a fill.
     * 
     * @param fill The fill.
     * @return The kinds, in the order of their first column.
     */
    public List<Kind> getKinds(int fill)
    {
        return stacks.keySet()
                     .stream()
                     .filter(group -> group.fill() == fill && group.part() == Part.LINE)
                     .map(Group::kind)
                     .toList();
    }

    /**
     * Get the columns of a group.
     * 
     * @param group The group.
     * @return The columns, distinct, in the order they were first seen.
     */
    public List<Stack> getStacks(Group group)
    {
        return stacks.getOrDefault(group, List.of());
    }

    /**
     * Get the count of the distinct columns of a fill.
     * 
     * @param fill The fill.
     * @param part The part.
     * @return The count.
     */
    public int getStackCount(int fill, Part part)
    {
        return stacks.entrySet()
                     .stream()
                     .filter(entry -> entry.getKey().fill() == fill && entry.getKey().part() == part)
                     .mapToInt(entry -> entry.getValue().size())
                     .sum();
    }

    /**
     * Get the values of the columns of a group.
     * 
     * @param group The group.
     * @return The values of each column, top first, from the top of the cells above it.
     */
    int[][] values(Group group)
    {
        return arrays.computeIfAbsent(group, key ->
        {
            final List<Stack> list = getStacks(key);
            final int[][] values = new int[list.size()][];
            for (int i = 0; i < values.length; i++)
            {
                values[i] = list.get(i).cells().stream().mapToInt(Integer::intValue).toArray();
            }
            return values;
        });
    }

    /**
     * Get the cells above the top of the columns of a group.
     * 
     * @param group The group.
     * @return The counts.
     */
    int[] above(Group group)
    {
        return aboves.computeIfAbsent(group, key -> getStacks(key).stream().mapToInt(Stack::above).toArray());
    }

    /**
     * Get the value of a column at a depth: the sky above its cells, the fill under them.
     * 
     * @param cells The cells.
     * @param above The cells above its top.
     * @param depth The rows under its top, negative above.
     * @param fill The fill.
     * @return The value.
     */
    int at(int[] cells, int above, int depth, int fill)
    {
        final int index = depth + above;
        if (index < 0)
        {
            return sky;
        }
        return index < cells.length ? cells[index] : fill;
    }

    /**
     * Get the pairs that do not fit of the columns of two groups side by side: their cells, the sky above and the fill
     * under.
     * 
     * @param left The group on the left.
     * @param right The group on the right.
     * @param offset The top of the right one minus the top of the left one.
     * @return The counts, {@code left index * right count + right index}.
     */
    byte[] core(Group left, Group right, int offset)
    {
        return cores.computeIfAbsent(new Join(left, right, offset), join ->
        {
            final int[][] a = values(left);
            final int[][] b = values(right);
            final int[] aboveA = above(left);
            final int[] aboveB = above(right);
            final byte[] costs = new byte[a.length * b.length];
            for (int i = 0; i < a.length; i++)
            {
                for (int j = 0; j < b.length; j++)
                {
                    costs[i * b.length + j] = (byte) pairs(new Placed(a[i], aboveA[i], 0),
                                                           new Placed(b[j], aboveB[j], offset),
                                                           left.fill());
                }
            }
            return costs;
        });
    }

    /**
     * Count the pairs that do not fit of two columns side by side.
     * 
     * @param left The column on the left.
     * @param right The column on the right.
     * @param fill The fill.
     * @return The count.
     */
    private int pairs(Placed left, Placed right, int fill)
    {
        int cost = 0;
        final int start = Math.min(-left.above(), -right.offset() - right.above());
        for (int d = start; d + left.above() < left.cells().length
                            || d + right.offset() + right.above() < right.cells().length; d++)
        {
            final int a = at(left.cells(), left.above(), d, fill);
            final int b = at(right.cells(), right.above(), d + right.offset(), fill);
            if (!fits(TileAdjacency.HORIZONTAL, a, b))
            {
                cost++;
            }
        }
        return cost;
    }

    /**
     * Count the pairs that do not fit of a column with the sky beside it.
     * 
     * @param group The group.
     * @param index The column in the group.
     * @param left {@code true} for the sky on its left.
     * @return The count.
     */
    int beside(Group group, int index, boolean left)
    {
        int cost = 0;
        for (final int value : values(group)[index])
        {
            cost += besideSky(value, left);
        }
        return cost + besideSky(group.fill(), left);
    }

    /**
     * Tell if a value has a pair that does not fit with the sky beside it.
     * 
     * @param value The value.
     * @param left {@code true} for the sky on its left.
     * @return 1 if it does not fit, 0 if it fits.
     */
    private int besideSky(int value, boolean left)
    {
        final boolean fit;
        if (left)
        {
            fit = fits(TileAdjacency.HORIZONTAL, sky, value);
        }
        else
        {
            fit = fits(TileAdjacency.HORIZONTAL, value, sky);
        }
        return fit ? 0 : 1;
    }

    /**
     * The part of a line a column is.
     */
    public enum Part
    {
        /** A column of the line. */
        LINE,
        /** The column on the left of the line. */
        LEFT,
        /** The column on the right of the line. */
        RIGHT;
    }

    /**
     * The kind of a column: the classes of its surface cells, top first, and the heights of its line above the bottom
     * of its top cell.
     * 
     * @param classes The classes of the surface cells, top first.
     * @param left The height of the line on the left edge, in half cells.
     * @param right The height of the line on the right edge, in half cells.
     */
    public record Kind(List<Integer> classes, int left, int right)
    {
        // Value.
    }

    /**
     * A column of a line drawn.
     * 
     * @param tx The column.
     * @param top The row of its top surface cell.
     * @param cells The count of its surface cells.
     * @param kind The kind, {@code null} if the tileset has no class for its slope.
     */
    public record Column(int tx, int top, int cells, Kind kind)
    {
        // Value.
    }

    /**
     * A group of columns learnt.
     * 
     * @param fill The fill under them.
     * @param kind The kind of their line.
     * @param part Their part.
     */
    public record Group(int fill, Kind kind, Part part)
    {
        // Value.
    }

    /**
     * A column learnt.
     * 
     * @param cells The values from the top of the cells above its top row down to the cell above the fill.
     * @param above The cells above its top row: the row of the top surface cell of its line.
     * @param count The times it was seen.
     */
    public record Stack(List<Integer> cells, int above, int count)
    {
        // Value.
    }

    /**
     * The key of the pairs of two groups side by side.
     * 
     * @param left The group on the left.
     * @param right The group on the right.
     * @param offset The top of the right one minus the top of the left one.
     */
    private record Join(Group left, Group right, int offset)
    {
        // Value.
    }

    /**
     * A column placed.
     * 
     * @param cells The values.
     * @param above The cells above its top.
     * @param offset Its top minus the reference top.
     */
    private record Placed(int[] cells, int above, int offset)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Placed(int[] otherCells, int otherAbove, int otherOffset)
                   && above == otherAbove
                   && offset == otherOffset
                   && java.util.Arrays.equals(cells, otherCells);
        }

        @Override
        public int hashCode()
        {
            return java.util.Arrays.hashCode(cells) * 31 * 31 + above * 31 + offset;
        }

        @Override
        public String toString()
        {
            return "Placed[cells=" + java.util.Arrays.toString(cells) + ", above=" + above + ", offset=" + offset + "]";
        }
    }
}
