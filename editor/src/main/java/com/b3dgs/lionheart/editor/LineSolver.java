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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.tilemap.TileAdjacency;

/**
 * The choice of the columns of one line of the {@link LineBrush} (batch F6).
 */
final class LineSolver
{
    /** No column chosen. */
    private static final int NO = -1;

    /** The columns learnt. */
    private final LineSet set;
    /** The fill. */
    private final int fill;
    /** The values before. */
    private final LineGrid grid;
    /** The bottom row. */
    private final int bottom;
    /** The places of the chain: the left end, the columns of the line, the right end. */
    private final List<Place> chain = new ArrayList<>();
    /** The unseen pairs of each place and the next one, by run, {@code null} outside. */
    private byte[][] cores;
    /** The count of columns of the group of each place. */
    private int[] widths;

    /**
     * Create the solver.
     * 
     * @param set The columns learnt.
     * @param fill The fill.
     * @param grid The values before.
     * @param columns The columns of the line.
     * @param bottom The bottom row.
     */
    LineSolver(LineSet set, int fill, LineGrid grid, List<LineSet.Column> columns, int bottom)
    {
        this.set = set;
        this.fill = fill;
        this.grid = grid;
        this.bottom = bottom;
        for (final LineSet.Column column : columns)
        {
            final LineSet.Group group;
            if (column.kind() == null)
            {
                group = null;
            }
            else
            {
                group = new LineSet.Group(fill, column.kind(), LineSet.Part.LINE);
            }
            chain.add(new Place(column.tx(), column.top(), group, domain(group, column.top()), column.cells()));
        }
        addEnd(chain.get(0), -1, LineSet.Part.LEFT);
        addEnd(chain.get(chain.size() - 1), 1, LineSet.Part.RIGHT);
    }

    /**
     * Add the end of a side of the line if it has columns that fit.
     * 
     * @param place The place at the end of the line.
     * @param side -1 for the left, 1 for the right.
     * @param part The part.
     */
    private void addEnd(Place place, int side, LineSet.Part part)
    {
        final int tx = place.tx() + side;
        if (place.group() == null || place.domain().length == 0 || tx < 0 || tx >= grid.width())
        {
            return;
        }
        final LineSet.Group group = new LineSet.Group(fill, place.group().kind(), part);
        final int[] domain = domain(group, place.top());
        if (domain.length > 0)
        {
            chain.add(side < 0 ? 0 : chain.size(), new Place(tx, place.top(), group, domain, 0));
        }
    }

    /**
     * Get the columns learnt that fit a place.
     * 
     * @param group The group of the place, {@code null} for none.
     * @param top The top row of the place.
     * @return The indices of the columns of the group that fit between the top of the grid and the bottom.
     */
    private int[] domain(LineSet.Group group, int top)
    {
        if (group == null || top >= grid.height() || top < bottom)
        {
            return new int[0];
        }
        final int[][] values = set.values(group);
        final int[] above = set.above(group);
        return IntStream.range(0, values.length)
                        .filter(i -> top + above[i] < grid.height()
                                     && top - (values[i].length - above[i]) + 1 >= bottom)
                        .toArray();
    }

    /**
     * Draw the line.
     * 
     * @param random The random source.
     * @return The line drawn.
     */
    LineDrawn draw(Random random)
    {
        final int[] chosen = new int[chain.size()];
        Arrays.fill(chosen, NO);
        prepare();
        int start = 0;
        while (start < chain.size())
        {
            int end = start;
            while (chain.get(start).domain().length > 0
                   && end + 1 < chain.size()
                   && chain.get(end + 1).domain().length > 0)
            {
                end++;
            }
            if (chain.get(start).domain().length > 0)
            {
                solve(start, end, chosen, random);
            }
            start = end + 1;
        }
        return write(chosen);
    }

    /**
     * Get the pairs of the places side by side that both have columns.
     */
    private void prepare()
    {
        cores = new byte[chain.size()][];
        widths = new int[chain.size()];
        for (int i = 0; i < chain.size(); i++)
        {
            final Place place = chain.get(i);
            widths[i] = place.domain().length == 0 ? 0 : set.values(place.group()).length;
            if (i + 1 < chain.size() && widths[i] > 0 && chain.get(i + 1).domain().length > 0)
            {
                final Place right = chain.get(i + 1);
                cores[i] = set.core(place.group(), right.group(), right.top() - place.top());
            }
        }
    }

    /**
     * Get the unseen pairs of a place with the sky beside it, at the ends of a run.
     * 
     * @param i The place.
     * @param index The column in its group.
     * @param run The first and last place of the run.
     * @return The count.
     */
    private int unary(int i, int index, int[] run)
    {
        int cost = 0;
        if (i == run[0])
        {
            cost += set.beside(chain.get(i).group(), index, true);
        }
        if (i == run[1])
        {
            cost += set.beside(chain.get(i).group(), index, false);
        }
        return cost;
    }

    /**
     * Get the unseen pairs of a place and the next one.
     * 
     * @param i The place.
     * @param index The column of the place.
     * @param next The column of the next place.
     * @return The count.
     */
    private int pair(int i, int index, int next)
    {
        return cores[i][index * widths[i + 1] + next];
    }

    /**
     * Choose the columns of a run of places that all have columns learnt.
     * 
     * @param start The first place.
     * @param end The last place.
     * @param chosen The columns chosen, written.
     * @param random The random source.
     */
    private void solve(int start, int end, int[] chosen, Random random)
    {
        final int[] run =
        {
            start, end
        };
        final int[][] best = new int[end - start + 1][];
        for (int i = end; i >= start; i--)
        {
            final int[] domain = chain.get(i).domain();
            best[i - start] = new int[domain.length];
            for (int d = 0; d < domain.length; d++)
            {
                best[i - start][d] = unary(i, domain[d], run) + (i < end ? next(i, domain[d], best[i + 1 - start]) : 0);
            }
        }
        int previous = NO;
        for (int i = start; i <= end; i++)
        {
            final int[] domain = chain.get(i).domain();
            final int[] cost = best[i - start].clone();
            if (previous != NO)
            {
                for (int d = 0; d < domain.length; d++)
                {
                    cost[d] += pair(i - 1, previous, domain[d]);
                }
            }
            chosen[i] = domain[pick(cost, set.getStacks(chain.get(i).group()), domain, random)];
            previous = chosen[i];
        }
    }

    /**
     * Get the least cost after a column of a place.
     * 
     * @param i The place.
     * @param index The column.
     * @param best The least costs of the next place, by its domain.
     * @return The least cost.
     */
    private int next(int i, int index, int[] best)
    {
        final int[] domain = chain.get(i + 1).domain();
        int min = Integer.MAX_VALUE;
        for (int e = 0; e < domain.length; e++)
        {
            min = Math.min(min, pair(i, index, domain[e]) + best[e]);
        }
        return min;
    }

    /**
     * Pick one of the cheapest columns, weighted by the times it was seen.
     * 
     * @param cost The costs of the domain.
     * @param stacks The columns of the group.
     * @param domain The domain.
     * @param random The random source.
     * @return The index in the domain.
     */
    private static int pick(int[] cost, List<LineSet.Stack> stacks, int[] domain, Random random)
    {
        final int min = Arrays.stream(cost).min().orElseThrow();
        int total = 0;
        for (int d = 0; d < cost.length; d++)
        {
            total += cost[d] == min ? stacks.get(domain[d]).count() : 0;
        }
        int drawn = random.nextInt(total);
        int picked = 0;
        for (int d = 0; d < cost.length && drawn >= 0; d++)
        {
            if (cost[d] == min)
            {
                drawn -= stacks.get(domain[d]).count();
                picked = d;
            }
        }
        return picked;
    }

    /**
     * Write the columns chosen and report the cells.
     * 
     * @param chosen The columns chosen, {@link #NO} for none.
     * @return The line drawn.
     */
    private LineDrawn write(int[] chosen)
    {
        final int width = grid.width();
        final Cells cells = new Cells(grid.values());
        for (int i = 0; i < chain.size(); i++)
        {
            if (chosen[i] == NO)
            {
                report(chain.get(i), cells);
            }
            else
            {
                writeColumn(chain.get(i), chosen[i], cells);
            }
        }
        return mark(new LineGrid(width, grid.height(), cells.after), cells);
    }

    /**
     * Report the written cells of the grid after whose pairs do not fit, and mark the drawn cells joined by edges only.
     * 
     * @param result The values after.
     * @param cells The cells written.
     * @return The line drawn.
     */
    private LineDrawn mark(LineGrid result, Cells cells)
    {
        final int width = result.width();
        final boolean[] joined = new boolean[cells.after.length];
        for (int index = 0; index < cells.after.length; index++)
        {
            final int tx = index % width;
            final int ty = index / width;
            cells.reported[index] = cells.reported[index] || cells.written[index] && !fits(result, tx, ty, false);
            cells.drawn[index] = cells.drawn[index] || cells.reported[index];
            joined[index] = cells.drawn[index] && !cells.reported[index] && !fits(result, tx, ty, true);
        }
        return new LineDrawn(result,
                             cells.written,
                             cells.reported,
                             joined,
                             new LineDrawn.Counts(count(cells.drawn, cells.drawn),
                                                  count(cells.drawn, cells.reported),
                                                  count(joined, joined)));
    }

    /**
     * Count the cells set in two masks.
     * 
     * @param first The first mask.
     * @param second The second mask, of the same length.
     * @return The cells set in both.
     */
    private static int count(boolean[] first, boolean[] second)
    {
        int count = 0;
        for (int index = 0; index < first.length; index++)
        {
            if (first[index] && second[index])
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Report the surface cells of a place without columns.
     * 
     * @param place The place.
     * @param cells The cells.
     */
    private void report(Place place, Cells cells)
    {
        final int top = Math.min(place.top(), grid.height() - 1);
        for (int ty = Math.max(0, place.top() - place.surfaces() + 1); ty <= top; ty++)
        {
            cells.drawn[ty * grid.width() + place.tx()] = true;
            cells.reported[ty * grid.width() + place.tx()] = true;
        }
    }

    /**
     * Write a column chosen: its cells, then the fill down to the bottom.
     * 
     * @param place The place.
     * @param index The column in its group.
     * @param cells The cells to write.
     */
    private void writeColumn(Place place, int index, Cells cells)
    {
        final int[] values = set.values(place.group())[index];
        final int above = set.above(place.group())[index];
        final int top = Math.min(place.top() + above, grid.height() - 1);
        for (int ty = top; ty >= bottom; ty--)
        {
            final int at = ty * grid.width() + place.tx();
            final int depth = place.top() - ty;
            cells.after[at] = set.at(values, above, depth, fill);
            cells.written[at] = true;
            cells.drawn[at] = depth + above < values.length;
        }
    }

    /**
     * Tell if the four pairs of a cell fit (seen, or accepted by the edges of the set when it has them).
     * 
     * @param result The values.
     * @param tx The column.
     * @param ty The row.
     * @param seenOnly {@code true} to count only the pairs seen.
     * @return {@code true} if all fit.
     */
    private boolean fits(LineGrid result, int tx, int ty, boolean seenOnly)
    {
        final int value = result.get(tx, ty);
        final boolean horizontal = (tx == 0 || pair(TileAdjacency.HORIZONTAL, result.get(tx - 1, ty), value, seenOnly))
                                   && (tx + 1 >= result.width()
                                       || pair(TileAdjacency.HORIZONTAL, value, result.get(tx + 1, ty), seenOnly));
        final boolean vertical = (ty == 0 || pair(TileAdjacency.VERTICAL, result.get(tx, ty - 1), value, seenOnly))
                                 && (ty + 1 >= result.height()
                                     || pair(TileAdjacency.VERTICAL, value, result.get(tx, ty + 1), seenOnly));
        return horizontal && vertical;
    }

    /**
     * Tell if a pair fits.
     * 
     * @param direction {@link TileAdjacency#HORIZONTAL} or {@link TileAdjacency#VERTICAL}.
     * @param first The first value.
     * @param second The second value.
     * @param seenOnly {@code true} to count only the pairs seen.
     * @return {@code true} if it fits.
     */
    private boolean pair(int direction, int first, int second, boolean seenOnly)
    {
        return seenOnly ? set.seen(direction, first, second) : set.fits(direction, first, second);
    }

    /**
     * A place of the chain.
     * 
     * @param tx The column.
     * @param top The row of the top surface cell of its line.
     * @param group The group of its columns, {@code null} if the tileset has no class for its slope.
     * @param domain The columns of its group that fit.
     * @param surfaces The surface cells of its line, 0 for an end.
     */
    private record Place(int tx, int top, LineSet.Group group, int[] domain, int surfaces)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Place(int otherTx,
                                           int otherTop,
                                           LineSet.Group otherGroup,
                                           int[] otherDomain,
                                           int otherSurfaces)
                   && tx == otherTx
                   && top == otherTop
                   && surfaces == otherSurfaces
                   && Objects.equals(group, otherGroup)
                   && Arrays.equals(domain, otherDomain);
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(Integer.valueOf(tx),
                                          Integer.valueOf(top),
                                          group,
                                          Integer.valueOf(Arrays.hashCode(domain)),
                                          Integer.valueOf(surfaces));
        }

        @Override
        public String toString()
        {
            return "Place[tx=" + tx + ", top=" + top + ", group=" + group + ", domain=" + Arrays.toString(domain)
                   + ", surfaces=" + surfaces + "]";
        }
    }

    /**
     * The cells being written.
     */
    private static final class Cells
    {
        /** The values after. */
        private final int[] after;
        /** The cells written. */
        private final boolean[] written;
        /** The cells drawn. */
        private final boolean[] drawn;
        /** The cells reported. */
        private final boolean[] reported;

        /**
         * Create the cells.
         * 
         * @param after The values before, written.
         */
        Cells(int[] after)
        {
            this.after = after;
            written = new boolean[after.length];
            drawn = new boolean[after.length];
            reported = new boolean[after.length];
        }
    }
}
