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
import java.util.List;
import java.util.Objects;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import com.b3dgs.lionheart.editor.ground.GroundColumn.Bottom;
import com.b3dgs.lionheart.editor.ground.GroundSolver.Placed;
import com.b3dgs.lionheart.editor.ground.GroundTarget.Kept;

/**
 * Draws and erases lines of ground in a map: what was there in the columns of the line goes, the new ground joins the
 * ones beside it at the same height, whose last columns change if the link needs it, and a ground erased gets new ends.
 */
public final class GroundBrush
{
    /** The steepest column of a ground replaced, half tiles. */
    private static final int STEEP = 2;
    /** The rows between two grounds of a column. */
    private static final int APART = 3;
    /** The columns of a ground beside the line that may change. */
    private static final int LINK = 3;
    /** How far over the line an old ground is replaced, half tiles. */
    private static final int OVER = 8;
    /** How far under it. */
    private static final int UNDER = 12;
    /** How near the line a ground is erased, half tiles. */
    private static final int NEAR = 4;

    /** The pairs seen. */
    private final GroundPairs pairs;
    /** The sides of the filled grounds. */
    private final GroundWalls walls;
    /** The map before the stroke. */
    private final GroundMap before;
    /** What it holds. */
    private final GroundScan scan;

    /**
     * Create the brush.
     * 
     * @param pairs The pairs seen.
     * @param walls The sides of the filled grounds.
     * @param before The map.
     */
    public GroundBrush(GroundPairs pairs, GroundWalls walls, GroundMap before)
    {
        super();
        this.walls = walls;
        this.pairs = pairs;
        this.before = before;
        scan = new GroundScan(pairs, before);
    }

    /**
     * Draw a line: one slope of the style from an end to the other.
     * 
     * @param style The style.
     * @param stroke The line.
     * @param options How to draw it.
     * @return The map with the line, as before if the style has no such slope or if nothing fits.
     */
    public GroundMap draw(GroundStyle style, GroundStroke stroke, GroundOptions options)
    {
        GroundMap map = null;
        if (stroke.width() > 0 && style.hasSlope(stroke.slope()))
        {
            final int[] line = stroke.heights();
            final List<Integer> former = follow(style, stroke.left() - 1, line[0], -1);
            final List<Integer> after = follow(style, stroke.left() + stroke.width(), line[line.length - 1], 1);
            final boolean from = former.size() < 2
                                 || style.isFollowed(former.get(0) - former.get(1), stroke.slope());
            final boolean to = after.size() < 2 || style.isFollowed(stroke.slope(), after.get(1) - after.get(0));
            if (from && to)
            {
                final Linked alone = new Linked(IntStream.of(line).boxed().toList(), Kept.NONE);
                map = Objects.requireNonNullElseGet(draw(style, link(line, former, after), stroke, options),
                                                    () -> drawOr(style, alone, stroke, options));
            }
        }
        return map == null ? before.copy() : map;
    }

    /**
     * Draw a line with the columns it is linked to.
     * 
     * @param style The style.
     * @param linked The heights with those of these columns.
     * @param stroke The line.
     * @param options How to draw it.
     * @return The map with the line, as before if nothing fits.
     */
    private GroundMap drawOr(GroundStyle style, Linked linked, GroundStroke stroke, GroundOptions options)
    {
        final GroundMap map = draw(style, linked, stroke, options);
        return map == null ? before.copy() : map;
    }

    /**
     * Get what makes a drag a line of a style over this map.
     * 
     * @param style The style.
     * @return The trail.
     */
    GroundTrail getTrail(GroundStyle style)
    {
        return new GroundTrail(style, this, before);
    }

    /**
     * Draw a line with the columns it is linked to.
     * 
     * @param style The style.
     * @param linked The heights with those of these columns.
     * @param stroke The line.
     * @param options How to draw it.
     * @return The map with the line, {@code null} if nothing fits.
     */
    private GroundMap draw(GroundStyle style, Linked linked, GroundStroke stroke, GroundOptions options)
    {
        final GroundMap map = before.copy();
        final int first = stroke.left() - linked.kept().left();
        final int[] all = linked.heights().stream().mapToInt(Integer::intValue).toArray();
        final boolean[] filled = new boolean[all.length - 1];
        final GroundTarget target = new GroundTarget(first,
                                                     all,
                                                     linked.kept(),
                                                     filled,
                                                     options.decorated(),
                                                     options.seed());
        for (int i = 0; i < filled.length; i++)
        {
            final boolean old = target.isKept(i);
            final int low = Math.min(all[i], all[i + 1]) - (old ? 0 : UNDER);
            final int high = Math.max(all[i], all[i + 1]) + (old ? 0 : OVER);
            filled[i] = clear(map, style, first + i, old, height -> height >= low && height <= high)
                        || options.filled() && !old;
        }
        Placed[] placed = new GroundSolver(style, pairs, target, map, before).solve();
        if (fill(target, placed))
        {
            placed = new GroundSolver(style, pairs, target, map, before).solve();
        }
        if (placed != null)
        {
            write(map, target, placed, style.hasSlope(0));
            IntStream.range(0, filled.length).forEach(i -> restore(map, first + i, target.isKept(i)));
        }
        return placed == null ? null : map;
    }

    /**
     * Fill the whole line when a part of it has to be: its slope may exist for filled grounds only.
     * 
     * @param target The line, filled.
     * @param placed The columns chosen, {@code null} for none.
     * @return {@code true} if the line changed.
     */
    private static boolean fill(GroundTarget target, Placed[] placed)
    {
        boolean filling = false;
        for (int i = 0; placed != null && i < placed.length; i++)
        {
            filling |= placed[i].column().bottom() == Bottom.FILLED && !target.filled()[i];
        }
        for (int i = target.kept().left(); filling && i < target.width() - target.kept().right(); i++)
        {
            target.filled()[i] = true;
        }
        return filling;
    }

    /**
     * Erase the ground near a line.
     * 
     * @param style The style of the new ends.
     * @param stroke The line.
     * @param seed The seed of the choice among grounds as good.
     * @return The map without this ground.
     */
    public GroundMap erase(GroundStyle style, GroundStroke stroke, long seed)
    {
        GroundMap map = before.copy();
        final int[] line = stroke.heights();
        final int left = stroke.left();
        final int right = left + stroke.width();
        for (int x = left; x < right; x++)
        {
            final int low = Math.min(line[x - left], line[x - left + 1]) - NEAR;
            final int high = Math.max(line[x - left], line[x - left + 1]) + NEAR;
            clear(map, style, x, false, height -> height >= low && height <= high);
        }
        if (stroke.width() > 0)
        {
            for (final GroundScan.Found found : scan.getFound())
            {
                if (found.x() == left - 1 && Math.abs(found.right() - line[0]) <= NEAR)
                {
                    final List<Integer> heights = follow(style, left - 1, found.right(), -1).reversed();
                    map = end(map, style, heights, left - heights.size() + 1, seed);
                }
                else if (found.x() == right && Math.abs(found.left() - line[line.length - 1]) <= NEAR)
                {
                    map = end(map, style, follow(style, right, found.left(), 1), right, seed);
                }
            }
        }
        return map;
    }

    /**
     * Give a new end to a ground cut.
     * 
     * @param cut The map without the ground.
     * @param style The style.
     * @param heights The heights of its last columns, from the left.
     * @param first The first of these columns.
     * @param seed The seed of the choice among grounds as good.
     * @return The map with the end, as cut if the style has none that fits.
     */
    private GroundMap end(GroundMap cut, GroundStyle style, List<Integer> heights, int first, long seed)
    {
        final GroundMap map = cut.copy();
        final int width = heights.size() - 1;
        final int[] all = heights.stream().mapToInt(Integer::intValue).toArray();
        final boolean[] filled = new boolean[width];
        for (int i = 0; i < width; i++)
        {
            final int low = Math.min(all[i], all[i + 1]);
            final int high = Math.max(all[i], all[i + 1]);
            filled[i] = clear(map, style, first + i, true, height -> height >= low && height <= high);
        }
        final GroundTarget target = new GroundTarget(first, all, new Kept(width, 0), filled, false, seed);
        final Placed[] placed = width == 0 ? null : new GroundSolver(style, pairs, target, map, before).solve();
        write(map, target, placed, style.hasSlope(0));
        return placed == null ? cut : map;
    }

    /**
     * Find the height of the ground nearest to a side of a column.
     * 
     * @param x The side.
     * @param y The height, half tiles.
     * @param near How far the ground can be, half tiles.
     * @return The height of the ground, the one given without a ground near.
     */
    int findHeight(int x, int y, int near)
    {
        int height = y;
        int best = near + 1;
        for (final GroundScan.Found found : scan.getFound())
        {
            if (found.x() == x || found.x() == x - 1)
            {
                final int one = found.x() == x ? found.left() : found.right();
                if (Math.abs(one - y) < best)
                {
                    best = Math.abs(one - y);
                    height = one;
                }
            }
        }
        return height;
    }

    /**
     * Tell whether a ground has a side at a height.
     * 
     * @param x The side.
     * @param y The height, half tiles.
     * @return {@code true} if it has.
     */
    boolean isGround(int x, int y)
    {
        return scan.getFound()
                   .stream()
                   .anyMatch(found -> found.x() == x && found.left() == y || found.x() == x - 1 && found.right() == y);
    }

    /**
     * Link a line to the grounds beside it.
     * 
     * @param line The heights of the line.
     * @param former The heights of the ground at its left, from the line.
     * @param after The heights of the ground at its right, from the line.
     * @return The heights with those of these grounds.
     */
    private static Linked link(int[] line, List<Integer> former, List<Integer> after)
    {
        final List<Integer> heights = new ArrayList<>(former.reversed());
        for (int i = 1; i < line.length; i++)
        {
            heights.add(Integer.valueOf(line[i]));
        }
        heights.addAll(after.subList(1, after.size()));
        return new Linked(heights, new Kept(former.size() - 1, after.size() - 1));
    }

    /**
     * Follow the surface of a ground from a side.
     * 
     * @param style The style of the line.
     * @param start The first column.
     * @param height The height of its side.
     * @param way 1 for to the right, -1 for to the left.
     * @return The heights of the sides along the way, the first one included, for {@value #LINK} columns at most.
     */
    private List<Integer> follow(GroundStyle style, int start, int height, int way)
    {
        final List<Integer> heights = new ArrayList<>();
        heights.add(Integer.valueOf(height));
        boolean going = true;
        for (int i = 0; i < LINK && going; i++)
        {
            going = false;
            final int last = heights.getLast().intValue();
            for (final GroundScan.Found found : scan.getFound())
            {
                final int near = way > 0 ? found.left() : found.right();
                if (!going && found.x() == start + i * way && near == last && isLike(style, found))
                {
                    heights.add(Integer.valueOf(way > 0 ? found.right() : found.left()));
                    going = true;
                }
            }
        }
        return heights;
    }

    /**
     * Take the grounds of a column away, but those too steep to be walked, as a trunk: the line is drawn over them.
     * 
     * @param map The map changed.
     * @param style The style of the line: a rope replaces ropes only.
     * @param x The column.
     * @param kept {@code true} to keep what grows on them.
     * @param concerned Tells whether a surface is taken, by its height.
     * @return {@code true} if a ground taken was filled.
     */
    private boolean clear(GroundMap map, GroundStyle style, int x, boolean kept, IntPredicate concerned)
    {
        boolean filled = false;
        for (final GroundScan.Found found : scan.getFound())
        {
            final boolean near = found.x() == x
                                 && concerned.test(Math.min(found.left(), found.right()))
                                 && concerned.test(Math.max(found.left(), found.right()));
            if (near && isLike(style, found) && (kept || !isTrunk(found)))
            {
                clear(map, found, kept);
                filled |= isFilled(x, found.end());
            }
        }
        return filled;
    }

    /**
     * Tell whether a line of a style can take the place of a ground.
     * 
     * @param style The style.
     * @param found The surface of the ground.
     * @return {@code true} if it can: a rope only meets itself.
     */
    private boolean isLike(GroundStyle style, GroundScan.Found found)
    {
        return style.hasSlope(0) || style.isOwn(before.get(found.x(), found.y()));
    }

    /**
     * Tell whether a surface belongs to a trunk: a body with a side too steep to be walked.
     * 
     * @param surface The surface.
     * @return {@code true} if it does.
     */
    private boolean isTrunk(GroundScan.Found surface)
    {
        return scan.getFound()
                   .stream()
                   .filter(found -> found.x() == surface.x() && found.end() == surface.end())
                   .anyMatch(found -> Math.abs(found.left() - found.right()) > STEEP);
    }

    /**
     * Tell whether a ground is filled down to the next one: the plain tiles behind a trunk end in the open.
     * 
     * @param x The column.
     * @param end The row under its body.
     * @return {@code true} if it is.
     */
    private boolean isFilled(int x, int end)
    {
        int y = end;
        while (y >= 0 && pairs.isInside(before.get(x, y)))
        {
            y--;
        }
        return y < end && (y < 0 || before.get(x, y) != pairs.getOutside());
    }

    /**
     * Take a ground away.
     * 
     * @param map The map changed.
     * @param found The surface of the ground.
     * @param kept {@code true} to keep what grows on it.
     */
    private void clear(GroundMap map, GroundScan.Found found, boolean kept)
    {
        final int x = found.x();
        final int end = findEnd(found, kept);
        for (int y = found.y(); y > end; y--)
        {
            map.set(x, y, pairs.getOutside(), 0);
        }
        if (before.isIn(x, found.y() + 1) && pairs.isBody(before.get(x, found.y() + 1)))
        {
            map.set(x, found.y() + 1, pairs.getOutside(), 0);
        }
        for (int y = found.y() + 1; !kept && y <= found.y() + 2; y++)
        {
            scan.removeSmall(map, x, y);
        }
    }

    /**
     * Give back what stood deep under a ground taken away, when the new one ends less deep: a cliff, a trunk.
     * 
     * @param map The map changed.
     * @param x The column.
     * @param kept {@code true} for a ground that was there already.
     */
    private void restore(GroundMap map, int x, boolean kept)
    {
        for (final GroundScan.Found found : scan.getFound())
        {
            if (found.x() == x)
            {
                final int end = findEnd(found, kept);
                int low = end + 1;
                while (low < found.y() && map.get(x, low) == pairs.getOutside())
                {
                    low++;
                }
                for (int y = end + 1; low - end > APART + 1 && y < low; y++)
                {
                    map.set(x, y, before.get(x, y), before.getMarks(x, y));
                }
            }
        }
    }

    /**
     * Find where a ground taken away ends: before the ground under it, even when its body touches it, as a trunk or a
     * cliff that stands on it does. The columns beside it tell where this ground is.
     * 
     * @param taken The surface taken.
     * @param kept {@code true} if one side is enough, {@code false} to need both.
     * @return The row under the last one taken.
     */
    private int findEnd(GroundScan.Found taken, boolean kept)
    {
        int left = -1;
        int right = -1;
        for (final GroundScan.Found found : scan.getFound())
        {
            if (found.y() < taken.y() - APART && found.y() > taken.end())
            {
                left = found.x() == taken.x() - 1 ? Math.max(left, found.y()) : left;
                right = found.x() == taken.x() + 1 ? Math.max(right, found.y()) : right;
            }
        }
        final int end = kept || left >= 0 && right >= 0 ? Math.max(left, right) : -1;
        return Math.max(taken.end(), end);
    }

    /**
     * Write the columns chosen.
     * 
     * @param map The map changed.
     * @param target The line.
     * @param placed The columns, {@code null} for none.
     * @param over {@code true} to write over the grounds, {@code false} for a rope, which goes behind them.
     */
    private void write(GroundMap map, GroundTarget target, Placed[] placed, boolean over)
    {
        for (int i = 0; placed != null && i < placed.length; i++)
        {
            final int x = target.x() + i;
            final int end = write(map, x, placed[i], over);
            if (placed[i].column().bottom() == Bottom.FILLED && pairs.getInside() >= 0)
            {
                fill(map, x, end);
            }
        }
        walls.close(map, target.x(), target.x() + target.width());
    }

    /**
     * Write a column down to the ground under it.
     * 
     * @param map The map changed.
     * @param x The column of the map.
     * @param placed The column written.
     * @param over {@code true} to write over the grounds.
     * @return The row under the last one written.
     */
    private int write(GroundMap map, int x, Placed placed, boolean over)
    {
        final int base = placed.row() - GroundColumn.DOWN;
        int y = base + GroundColumn.ROWS - 1;
        while (y >= 0 && y >= base && !isOnGround(map, x, y, placed.row()))
        {
            final int value = placed.column().cells()[y - base];
            final boolean free = map.isIn(x, y) && map.get(x, y) == pairs.getOutside();
            final boolean behind = !over || y > placed.row() + 2;
            if (value != pairs.getOutside() && (free || !behind && !pairs.isInside(value)))
            {
                map.set(x, y, value, placed.column().marks()[y - base]);
            }
            y--;
        }
        return y;
    }

    /**
     * Fill a column down to the next ground.
     * 
     * @param map The map changed.
     * @param x The column of the map.
     * @param from The first row filled.
     */
    private void fill(GroundMap map, int x, int from)
    {
        for (int y = from; y >= 0 && map.get(x, y) == pairs.getOutside(); y--)
        {
            map.set(x, y, pairs.getInside(), 0);
        }
    }

    /**
     * Tell whether a column written down meets a ground that stays.
     * 
     * @param map The map changed.
     * @param x The column.
     * @param y The row.
     * @param row The row of the surface written.
     * @return {@code true} if the column ends over it.
     */
    private boolean isOnGround(GroundMap map, int x, int y, int row)
    {
        boolean met = false;
        for (final GroundScan.Found found : scan.getFound())
        {
            met |= found.x() == x && found.y() == y && y < row - APART && map.get(x, y) == before.get(x, y);
        }
        return met;
    }

    /**
     * The heights of a line with those of the columns it is linked to.
     * 
     * @param heights The heights of the sides, from the left.
     * @param kept The number of these columns at each end.
     */
    private record Linked(List<Integer> heights, Kept kept)
    {
        // Data only.
    }
}
