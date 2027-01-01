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
import java.util.Random;
import java.util.stream.IntStream;

import com.b3dgs.lionheart.editor.ground.GroundColumn.Bottom;

/**
 * Chooses the columns of a line of ground: the chain that costs the least, found exactly along the line (dynamic
 * programming). The line follows the heights wanted, up to {@value #AWAY} half tiles away between its ends where the
 * columns of the maps ask for it.
 */
final class GroundSolver
{
    /** How far from the height wanted a side can be, half tiles. */
    private static final int AWAY = 2;
    /** What each half tile away costs. */
    private static final double FAR = 1.1;
    /** What a ground that does not end as wanted costs. */
    private static final double WRONG_BOTTOM = 9.0;
    /** What a ground cut at the bottom of its map costs where the map goes on. */
    private static final double OPEN = 1.5;
    /** What a change of a column that exists costs. */
    private static final double CHANGED = 1.0;
    /** The part of chance in the choice. */
    private static final double CHANCE = 0.12;
    /** What something that grows costs, to keep it rare. */
    private static final double GROWN = 0.05;
    /** The heights of a joint. */
    private static final int STEPS = 2 * AWAY + 1;

    /** The style. */
    private final GroundStyle style;
    /** The pairs seen. */
    private final GroundPairs pairs;
    /** The line. */
    private final GroundTarget target;
    /** The map, without the ground that the line replaces. */
    private final GroundMap map;
    /** What the map held before. */
    private final GroundMap before;

    /**
     * Create the solver.
     * 
     * @param style The style.
     * @param pairs The pairs seen.
     * @param target The line.
     * @param map The map, without the ground that the line replaces.
     * @param before What the map held before.
     */
    GroundSolver(GroundStyle style, GroundPairs pairs, GroundTarget target, GroundMap map, GroundMap before)
    {
        super();
        this.style = style;
        this.pairs = pairs;
        this.target = target;
        this.map = map;
        this.before = before;
    }

    /**
     * Choose the columns.
     * 
     * @return The index of each column and the row of its surface, {@code null} if nothing fits.
     */
    Placed[] solve()
    {
        final int width = target.width();
        final int count = style.size();
        final Random random = new Random(target.seed());
        final int[][] from = new int[width][];
        double[] costs = new double[count * STEPS];
        Arrays.fill(costs, Double.POSITIVE_INFINITY);
        for (int column = 0; column < width; column++)
        {
            final double[] own = getOwn(column, random);
            final double[] next = new double[count * STEPS];
            final int[] back = new int[count * STEPS];
            final double[] last = costs;
            final int place = column;
            IntStream.range(0, STEPS).parallel().forEach(step -> advance(place, step, last, own, next, back));
            from[column] = back;
            costs = next;
        }
        return trace(costs, from);
    }

    /**
     * Get what each column costs at a place, whatever its height.
     * 
     * @param column The place.
     * @param random The chance.
     * @return The costs.
     */
    private double[] getOwn(int column, Random random)
    {
        final double[] own = new double[style.size()];
        for (int i = 0; i < own.length; i++)
        {
            final GroundColumn one = style.get(i);
            own[i] = style.getCost(i) + random.nextDouble() * CHANCE;
            if (one.decorated())
            {
                own[i] += target.decorated() && !target.isKept(column) ? GROWN : WRONG_BOTTOM;
            }
            if (one.bottom() == Bottom.FILLED != target.filled()[column])
            {
                own[i] += WRONG_BOTTOM;
            }
        }
        return own;
    }

    /**
     * Extend the chains by a column whose left side is at a height.
     * 
     * @param column The place of the column.
     * @param step The height of its left side, from the lowest one allowed.
     * @param last The cost of each chain so far, by column then height of its left side.
     * @param own The cost of each column.
     * @param next The cost of each chain with the column.
     * @param back The column before in the best chain.
     */
    private void advance(int column, int step, double[] last, double[] own, double[] next, int[] back)
    {
        final int count = style.size();
        final int height = target.heights()[column] + step - AWAY;
        final double[] best = new double[count];
        final int[] previous = new int[count];
        Arrays.fill(best, column == 0 && step == AWAY ? 0.0 : Double.POSITIVE_INFINITY);
        if (column > 0)
        {
            reach(column, height, last, best, previous);
        }
        for (int i = 0; i < count; i++)
        {
            final int state = i * STEPS + step;
            back[state] = previous[i];
            next[state] = Double.POSITIVE_INFINITY;
            final GroundColumn one = style.get(i);
            final int away = Math.abs(height + one.slope() - target.heights()[column + 1]);
            final boolean end = column == target.width() - 1;
            if (best[i] < Double.POSITIVE_INFINITY && (height - one.left() & 1) == 0 && away <= (end ? 0 : AWAY))
            {
                next[state] = best[i] + own[i] + away * FAR + place(column, one, (height - one.left()) / 2);
            }
        }
    }

    /**
     * Find the best chain that reaches each column at a height.
     * 
     * @param column The place of the column.
     * @param height The height.
     * @param last The cost of each chain so far.
     * @param best The cost of the best chain for each column, filled.
     * @param before The last column of that chain, filled.
     */
    private void reach(int column, int height, double[] last, double[] best, int[] before)
    {
        final int count = style.size();
        for (int i = 0; i < count; i++)
        {
            final int step = height - style.get(i).slope() - target.heights()[column - 1] + AWAY;
            if (step >= 0 && step < STEPS && last[i * STEPS + step] < Double.POSITIVE_INFINITY)
            {
                final double cost = last[i * STEPS + step];
                join(i, cost, best, before);
            }
        }
    }

    /**
     * Keep a chain for each column it reaches at a lower cost.
     * 
     * @param last The last column of the chain.
     * @param cost The cost of the chain.
     * @param best The cost of the best chain for each column, changed.
     * @param before The last column of that chain, changed.
     */
    private void join(int last, double cost, double[] best, int[] before)
    {
        final double[] joins = style.getJoins(last);
        for (int i = 0; i < best.length; i++)
        {
            if (cost + joins[i] < best[i])
            {
                best[i] = cost + joins[i];
                before[i] = last;
            }
        }
    }

    /**
     * Get what a column costs at its place in the map: its bottom, the cells beside the ends of the line, and the
     * column it replaces.
     * 
     * @param column The place.
     * @param one The column.
     * @param row The row of its surface.
     * @return The cost.
     */
    private double place(int column, GroundColumn one, int row)
    {
        final int x = target.x() + column;
        final int base = row - GroundColumn.DOWN;
        double cost = 0.0;
        if (one.bottom() == Bottom.OPEN && base + getLowest(one) > 0)
        {
            cost += OPEN;
        }
        if (column == 0 && x > 0)
        {
            cost += touch(one, base, x, x - 1);
        }
        if (column == target.width() - 1 && x < map.getWidth() - 1)
        {
            cost += touch(one, base, x, x + 1);
        }
        if (target.isKept(column) && isChanging(one, base, x))
        {
            cost += CHANGED;
        }
        return cost;
    }

    /**
     * Get the lowest cell of a column.
     * 
     * @param one The column.
     * @return Its row, from the lowest one the column holds.
     */
    private int getLowest(GroundColumn one)
    {
        int lowest = 0;
        while (one.cells()[lowest] == pairs.getOutside())
        {
            lowest++;
        }
        return lowest;
    }

    /**
     * Get what a column costs beside a column of the map.
     * 
     * @param one The column.
     * @param base The row of its first cell.
     * @param x The column of the map it takes.
     * @param side The column of the map beside.
     * @return The cost.
     */
    private double touch(GroundColumn one, int base, int x, int side)
    {
        double cost = 0.0;
        for (int i = 0; i < GroundColumn.ROWS; i++)
        {
            final int y = base + i;
            if (map.isIn(x, y))
            {
                final int value = one.cells()[i] == pairs.getOutside() ? map.get(x, y) : one.cells()[i];
                final int beside = map.get(side, y);
                cost += side < x ? pairs.getBeside(beside, value) : pairs.getBeside(value, beside);
            }
        }
        return cost;
    }

    /**
     * Tell whether a column differs from what the map held.
     * 
     * @param one The column.
     * @param base The row of its first cell.
     * @param x The column of the map.
     * @return {@code true} if a cell of its ground does.
     */
    private boolean isChanging(GroundColumn one, int base, int x)
    {
        boolean changing = false;
        for (int i = 0; i <= GroundColumn.DOWN + 1; i++)
        {
            if (one.cells()[i] != pairs.getOutside() && before.isIn(x, base + i))
            {
                changing |= one.cells()[i] != before.get(x, base + i);
            }
        }
        return changing;
    }

    /**
     * Get the columns of the best chain.
     * 
     * @param costs The cost of each chain.
     * @param from The column before each one in its best chain.
     * @return The columns, {@code null} if no chain is possible.
     */
    private Placed[] trace(double[] costs, int[][] from)
    {
        int best = 0;
        for (int i = 0; i < costs.length; i++)
        {
            best = costs[i] < costs[best] ? i : best;
        }
        Placed[] placed = null;
        if (costs[best] < Double.POSITIVE_INFINITY)
        {
            placed = new Placed[target.width()];
            int column = best / STEPS;
            int height = target.heights()[target.width() - 1] + best % STEPS - AWAY;
            for (int i = placed.length - 1; i >= 0; i--)
            {
                final GroundColumn one = style.get(column);
                placed[i] = new Placed(one, (height - one.left()) / 2);
                if (i > 0)
                {
                    column = from[i][column * STEPS + height - target.heights()[i] + AWAY];
                    height -= style.get(column).slope();
                }
            }
        }
        return placed;
    }

    /**
     * A column chosen.
     * 
     * @param column The column.
     * @param row The row of its surface in the map.
     */
    record Placed(GroundColumn column, int row)
    {
        // Data only.
    }
}
