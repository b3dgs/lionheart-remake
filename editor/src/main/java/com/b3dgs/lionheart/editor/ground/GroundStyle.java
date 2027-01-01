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
import java.util.HashSet;
import java.util.List;
import java.util.NavigableSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import com.b3dgs.lionheart.editor.ground.GroundColumn.Bottom;

/**
 * A style of ground ready to draw: its columns and the slopes of every style, with what it costs to put each of them on
 * the right of each other.
 */
public final class GroundStyle
{
    /** What a column of another style costs. */
    private static final double OTHER = 1.2;
    /** What a slope of another style costs. */
    private static final double OTHER_SLOPE = 0.2;
    /** What a column as thin as the style is not costs more. */
    private static final double UNLIKE = 4.0;
    /** What two columns that do not follow each other in a map cost. */
    private static final double JUMP = 0.3;
    /** The rows under the surface where the context counts. */
    private static final int CONTEXT = 4;
    /** Two columns that cannot be side by side. */
    private static final double NEVER = Double.POSITIVE_INFINITY;

    /** The pairs seen. */
    private final GroundPairs pairs;
    /** The learner. */
    private final GroundLearner learner;
    /** The columns. */
    private final GroundColumn[] columns;
    /** The indexes of the columns in the learner. */
    private final int[] indexes;
    /** What each column costs by itself. */
    private final double[] costs;
    /** The values of the surfaces of the style. */
    private final Set<Integer> surfaces = new HashSet<>();
    /** The slopes it draws, half tiles for a column. */
    private final NavigableSet<Integer> slopes = new TreeSet<>();
    /** {@code true} if most of its columns are filled down. */
    private final boolean filled;
    /** What each pair costs: the left column first, {@code null} until it is asked. */
    private final double[][] joins;

    /**
     * Create the style.
     * 
     * @param pairs The pairs seen.
     * @param learner The columns of the maps.
     * @param own The indexes of the columns of the style.
     */
    GroundStyle(GroundPairs pairs, GroundLearner learner, List<Integer> own)
    {
        super();
        this.pairs = pairs;
        this.learner = learner;
        final List<GroundColumn> all = learner.getColumns();
        final double[] extra = measure(learner);
        own.forEach(index -> extra[index.intValue()] = 0.0);
        indexes = IntStream.range(0, extra.length).filter(i -> extra[i] < NEVER).toArray();
        columns = Arrays.stream(indexes).mapToObj(all::get).toArray(GroundColumn[]::new);
        costs = new double[indexes.length];
        final boolean thin = 2 * own.stream().filter(index -> isThin(all.get(index))).count() > own.size();
        for (int i = 0; i < costs.length; i++)
        {
            costs[i] = extra[indexes[i]] + columns[i].cut();
            if (extra[indexes[i]] > 0.0 && isThin(columns[i]) != thin)
            {
                costs[i] += UNLIKE;
            }
        }
        joins = new double[indexes.length][];
        own.forEach(index -> surfaces.add(Integer.valueOf(all.get(index).surface())));
        filled = 2 * own.stream().filter(index -> all.get(index).bottom() == Bottom.FILLED).count() > own.size();
        findSlopes(thin);
    }

    /**
     * Measure what the columns that are not those of a style cost: those of slopes, and those beside them.
     * 
     * @param learner The columns of the maps.
     * @return The costs, {@link #NEVER} for a column left out.
     */
    private static double[] measure(GroundLearner learner)
    {
        final List<GroundColumn> all = learner.getColumns();
        final double[] extra = new double[all.size()];
        for (int i = 0; i < extra.length; i++)
        {
            extra[i] = all.get(i).slope() == 0 ? NEVER : OTHER_SLOPE;
        }
        for (final Long follow : learner.getFollows())
        {
            final int left = (int) (follow.longValue() >>> Integer.SIZE);
            final int right = follow.intValue();
            if (all.get(left).slope() != 0 || all.get(right).slope() != 0)
            {
                extra[left] = Math.min(extra[left], OTHER);
                extra[right] = Math.min(extra[right], OTHER);
            }
        }
        return extra;
    }

    /**
     * Find the slopes the style draws: those the maps repeat.
     * 
     * @param thin {@code true} if its grounds are thin.
     */
    private void findSlopes(boolean thin)
    {
        final List<GroundColumn> all = learner.getColumns();
        for (final Long follow : learner.getFollows())
        {
            final GroundColumn left = all.get((int) (follow.longValue() >>> Integer.SIZE));
            final GroundColumn right = all.get(follow.intValue());
            if (left.slope() != 0 && left.slope() == right.slope() && isThin(left) == thin && isThin(right) == thin)
            {
                slopes.add(Integer.valueOf(Math.abs(left.slope())));
            }
        }
    }

    /**
     * Tell whether a value is a surface of the style.
     * 
     * @param value The value.
     * @return {@code true} if it is.
     */
    boolean isOwn(int value)
    {
        return surfaces.contains(Integer.valueOf(value));
    }

    /**
     * Tell whether the grounds of the style are filled down in the maps.
     * 
     * @return {@code true} if most of them are.
     */
    boolean isFilled()
    {
        return filled;
    }

    /**
     * Get the slopes the style draws.
     * 
     * @return The half tiles a column takes, the gentlest first.
     */
    NavigableSet<Integer> getSlopes()
    {
        return slopes;
    }

    /**
     * Tell whether a column is thin, as a vine or a bridge.
     * 
     * @param column The column.
     * @return {@code true} if it is.
     */
    private boolean isThin(GroundColumn column)
    {
        return column.depth(pairs.getOutside()) <= GroundStyles.THIN;
    }

    /**
     * Get the number of columns.
     * 
     * @return The number of columns.
     */
    int size()
    {
        return columns.length;
    }

    /**
     * Get a column.
     * 
     * @param index Its index.
     * @return The column.
     */
    GroundColumn get(int index)
    {
        return columns[index];
    }

    /**
     * Get what a column costs by itself.
     * 
     * @param index Its index.
     * @return The cost.
     */
    double getCost(int index)
    {
        return costs[index];
    }

    /**
     * Get what it costs to put each column on the right of one.
     * 
     * @param left The index of the left one.
     * @return The costs by index, infinite where the heights do not meet.
     */
    double[] getJoins(int left)
    {
        double[] join = joins[left];
        if (join == null)
        {
            join = new double[columns.length];
            for (int right = 0; right < join.length; right++)
            {
                join[right] = measure(left, right);
            }
            joins[left] = join;
        }
        return join;
    }

    /**
     * Measure the cost of two columns side by side.
     * 
     * @param left The index of the left one.
     * @param right The index of the right one.
     * @return The cost.
     */
    private double measure(int left, int right)
    {
        final GroundColumn first = columns[left];
        final GroundColumn second = columns[right];
        final int shift = first.right() - second.left();
        final double cost;
        if ((shift & 1) != 0)
        {
            cost = NEVER;
        }
        else if (learner.isFollowing(indexes[left], indexes[right]))
        {
            cost = first.decorated() == second.decorated() ? 0.0 : measure(first, second, shift / 2);
        }
        else
        {
            cost = JUMP + measure(first, second, shift / 2);
        }
        return cost;
    }

    /**
     * Measure the cost of the cells of two columns side by side.
     * 
     * @param first The left one.
     * @param second The right one.
     * @param shift The rows the right one is over the left one.
     * @return The cost.
     */
    private double measure(GroundColumn first, GroundColumn second, int shift)
    {
        final int outside = pairs.getOutside();
        double cost = 0.0;
        int here = -1;
        int there = -1;
        for (int y = Math.max(0, shift); y < Math.min(GroundColumn.ROWS, GroundColumn.ROWS + shift); y++)
        {
            final int value = first.cells()[y];
            final int beside = second.cells()[y - shift];
            if (value != outside || beside != outside)
            {
                cost += pairs.getBeside(value, beside);
                if (here >= 0 && y >= GroundColumn.DOWN - CONTEXT && y <= GroundColumn.DOWN + 2)
                {
                    cost += pairs.getSquare(here, there, value, beside);
                }
            }
            here = value;
            there = beside;
        }
        return cost;
    }
}
