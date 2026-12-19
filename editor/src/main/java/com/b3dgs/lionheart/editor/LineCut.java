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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The cut of the columns learnt (batch F6): the joins of kinds, the kinds a line starts with and the columns are left
 * out until every line drawn with what is left has a solution, every pair seen, on a blank map of the sky of the set,
 * the lowest point of the line at least {@link LineSet#MAX_LENGTH} rows above the bottom of the area.
 * 
 * <p>
 * A line of columns of kinds has a solution when a chain of columns learnt fits it: a left end with the sky on its
 * left, a column per kind, each fitting the one before, a right end with the sky on its right. The cut explores every
 * line at once, by length: the columns that can be at the last place of the lines of the same kinds form a set, the
 * sets reached are kept, and a line fails when the set of its next kind is empty, or when it could end there (on a
 * whole cell) and no column of the set fits a right end. The shortest line that fails loses its last join of kinds
 * (its first kind if it has one column), and the exploration starts again until no line fails. The columns kept are
 * those of the sets reached, the ends kept those with the sky on their outer side: the line tool, which finds the
 * best columns, then finds a chain without an unseen pair for every line the cut allows.
 * </p>
 */
public final class LineCut
{
    /** Most sets explored before the cut stops, unproven (batch F6). */
    public static final int MAX_SETS = 100_000;

    /**
     * Cut the columns of a fill.
     * 
     * @param set The columns learnt.
     * @param fill The fill.
     * @return The cut.
     */
    public static LineCut cut(LineSet set, int fill)
    {
        return new LineCut(set, fill);
    }

    /** The columns learnt. */
    private final LineSet set;
    /** The fill. */
    private final int fill;
    /** The kinds. */
    private final List<LineSet.Kind> kinds;
    /** The columns each column fits, by join of kinds, {@code null} if the kinds cannot join. */
    private final BitSet[][][] next;
    /** The columns that fit a left end, by kind. */
    private final BitSet[] starting;
    /** The columns that fit a right end, by kind. */
    private final BitSet[] ending;
    /** The joins kept. */
    private final boolean[][] joins;
    /** The kinds a line can start with. */
    private final boolean[] starts;
    /** The joins before the cut. */
    private final int joinsBefore;
    /** The columns kept by kind. */
    private final BitSet[] reached;
    /** The lines that failed, each cut. */
    private final List<List<LineSet.Kind>> failed = new ArrayList<>();
    /** {@code true} if the exploration ended within {@link #MAX_SETS}. */
    private boolean proven = true;
    /** The columns kept. */
    private final LineSet kept;

    /**
     * Cut the columns of a fill.
     * 
     * @param set The columns learnt.
     * @param fill The fill.
     */
    private LineCut(LineSet set, int fill)
    {
        this.set = set;
        this.fill = fill;
        kinds = set.getKinds(fill);
        final int count = kinds.size();
        next = new BitSet[count][count][];
        starting = new BitSet[count];
        ending = new BitSet[count];
        joins = new boolean[count][count];
        starts = new boolean[count];
        reached = new BitSet[count];
        int before = 0;
        for (int k = 0; k < count; k++)
        {
            starting[k] = ends(k, LineSet.Part.LEFT);
            ending[k] = ends(k, LineSet.Part.RIGHT);
            starts[k] = kinds.get(k).left() % Line.HALVES == 0 && !starting[k].isEmpty();
            for (int n = 0; n < count; n++)
            {
                if (LineSet.joins(kinds.get(k), kinds.get(n)))
                {
                    next[k][n] = fits(k, n);
                    joins[k][n] = true;
                    before++;
                }
            }
        }
        joinsBefore = before;
        List<Integer> fail = explore();
        while (fail != null)
        {
            failed.add(fail.stream().map(kinds::get).toList());
            if (fail.size() == 1)
            {
                starts[fail.get(0).intValue()] = false;
            }
            else
            {
                joins[fail.get(fail.size() - 2).intValue()][fail.get(fail.size() - 1).intValue()] = false;
            }
            fail = explore();
        }
        kept = keep();
    }

    /**
     * Get the group of a kind.
     * 
     * @param k The kind.
     * @param part The part.
     * @return The group.
     */
    private LineSet.Group group(int k, LineSet.Part part)
    {
        return new LineSet.Group(fill, kinds.get(k), part);
    }

    /**
     * Get the ends of a side with seen pairs with the sky on their outer side.
     * 
     * @param k The kind.
     * @param part The side.
     * @return The ends.
     */
    private BitSet sideKept(int k, LineSet.Part part)
    {
        final LineSet.Group group = group(k, part);
        final BitSet sides = new BitSet();
        for (int i = 0; i < set.values(group).length; i++)
        {
            sides.set(i, set.beside(group, i, part == LineSet.Part.LEFT) == 0);
        }
        return sides;
    }

    /**
     * Get the columns of line of a kind that fit an end kept of a side, or the sky if the kind has no end.
     * 
     * @param k The kind.
     * @param part The side.
     * @return The columns.
     */
    private BitSet ends(int k, LineSet.Part part)
    {
        final LineSet.Group line = group(k, LineSet.Part.LINE);
        final LineSet.Group end = group(k, part);
        final boolean left = part == LineSet.Part.LEFT;
        final int count = set.values(line).length;
        final int ends = set.values(end).length;
        final BitSet fit = new BitSet();
        if (ends == 0)
        {
            for (int s = 0; s < count; s++)
            {
                fit.set(s, set.beside(line, s, left) == 0);
            }
            return fit;
        }
        final BitSet sides = sideKept(k, part);
        final byte[] core = left ? set.core(end, line, 0) : set.core(line, end, 0);
        for (int s = 0; s < count; s++)
        {
            for (int e = sides.nextSetBit(0); e >= 0 && !fit.get(s); e = sides.nextSetBit(e + 1))
            {
                fit.set(s, core[left ? e * count + s : s * ends + e] == 0);
            }
        }
        return fit;
    }

    /**
     * Get the columns of a kind each column of another fits on its right.
     * 
     * @param k The kind on the left.
     * @param n The kind on the right.
     * @return The columns of the kind on the right, by column of the kind on the left.
     */
    private BitSet[] fits(int k, int n)
    {
        final LineSet.Group left = group(k, LineSet.Part.LINE);
        final LineSet.Group right = group(n, LineSet.Part.LINE);
        final byte[] core = set.core(left, right, LineSet.offset(kinds.get(k), kinds.get(n)));
        final int width = set.values(right).length;
        final BitSet[] fits = new BitSet[set.values(left).length];
        for (int s = 0; s < fits.length; s++)
        {
            fits[s] = new BitSet();
            for (int t = 0; t < width; t++)
            {
                fits[s].set(t, core[s * width + t] == 0);
            }
        }
        return fits;
    }

    /**
     * Explore every line by length.
     * 
     * @return The kinds of the shortest line that fails, {@code null} if none.
     */
    private List<Integer> explore()
    {
        for (int k = 0; k < kinds.size(); k++)
        {
            reached[k] = new BitSet();
        }
        final Set<Node> seen = new HashSet<>();
        final Deque<Node> queue = new ArrayDeque<>();
        for (int k = 0; k < kinds.size(); k++)
        {
            if (starts[k])
            {
                queue.add(new Node(k, starting[k], List.of(Integer.valueOf(k))));
            }
        }
        List<Integer> fail = null;
        while (fail == null && !queue.isEmpty() && proven)
        {
            final Node node = queue.poll();
            if (seen.add(new Node(node.kind(), node.columns(), List.of())))
            {
                reached[node.kind()].or(node.columns());
                fail = visit(node, queue);
                proven = seen.size() <= MAX_SETS;
            }
        }
        return fail;
    }

    /**
     * Visit the set of a line: check its end, add the sets of the lines one column longer.
     * 
     * @param node The set.
     * @param queue The sets to visit, added.
     * @return The kinds of a line that fails, {@code null} if none.
     */
    private List<Integer> visit(Node node, Deque<Node> queue)
    {
        final int k = node.kind();
        final boolean whole = kinds.get(k).right() % Line.HALVES == 0;
        List<Integer> fail = null;
        if (node.path().size() > 1 && whole && !node.columns().intersects(ending[k]))
        {
            fail = node.path();
        }
        for (int n = 0; fail == null && n < kinds.size(); n++)
        {
            if (joins[k][n])
            {
                final BitSet[] fits = next[k][n];
                final BitSet columns = new BitSet();
                node.columns().stream().forEach(s -> columns.or(fits[s]));
                final List<Integer> path = new ArrayList<>(node.path());
                path.add(Integer.valueOf(n));
                if (columns.isEmpty())
                {
                    fail = path;
                }
                queue.add(new Node(n, columns, List.copyOf(path)));
            }
        }
        return fail;
    }

    /**
     * Keep the columns reached and the ends with the sky beside them.
     * 
     * @return The columns kept.
     */
    private LineSet keep()
    {
        final Map<LineSet.Group, List<LineSet.Stack>> stacks = new LinkedHashMap<>();
        for (int k = 0; k < kinds.size(); k++)
        {
            stacks.put(group(k, LineSet.Part.LINE), select(group(k, LineSet.Part.LINE), reached[k]));
            stacks.put(group(k, LineSet.Part.LEFT),
                       select(group(k, LineSet.Part.LEFT), sideKept(k, LineSet.Part.LEFT)));
            stacks.put(group(k, LineSet.Part.RIGHT),
                       select(group(k, LineSet.Part.RIGHT), sideKept(k, LineSet.Part.RIGHT)));
        }
        return new LineSet(set, fill, stacks);
    }

    /**
     * Get some columns of a group.
     * 
     * @param group The group.
     * @param indices The columns.
     * @return The columns.
     */
    private List<LineSet.Stack> select(LineSet.Group group, BitSet indices)
    {
        final List<LineSet.Stack> all = set.getStacks(group);
        final List<LineSet.Stack> list = new ArrayList<>();
        indices.stream().forEach(index -> list.add(all.get(index)));
        return list;
    }

    /**
     * Tell if a line can be drawn after the cut.
     * 
     * @param columns The columns of the line.
     * @return {@code true} if its first kind can start a line and its joins are kept.
     */
    public boolean allows(List<LineSet.Column> columns)
    {
        boolean allowed = proven
                          && columns.stream().allMatch(column -> kinds.contains(column.kind()))
                          && starts[kinds.indexOf(columns.get(0).kind())];
        for (int i = 0; allowed && i + 1 < columns.size(); i++)
        {
            allowed = joins[kinds.indexOf(columns.get(i).kind())][kinds.indexOf(columns.get(i + 1).kind())];
        }
        if (allowed && columns.size() == 1)
        {
            allowed = starting[kinds.indexOf(columns.get(0).kind())].intersects(ending[kinds.indexOf(columns.get(0)
                                                                                                         .kind())]);
        }
        return allowed;
    }

    /**
     * Get the columns kept: those of the sets reached and the ends with the sky beside them.
     * 
     * @return The columns kept, of the fill only.
     */
    public LineSet getKept()
    {
        return kept;
    }

    /**
     * Get the lines that failed, in the order they were cut.
     * 
     * @return The kinds of each line.
     */
    public List<List<LineSet.Kind>> getFailed()
    {
        return List.copyOf(failed);
    }

    /**
     * Tell if the exploration ended within {@link #MAX_SETS}: else the cut allows nothing.
     * 
     * @return {@code true} if proven.
     */
    public boolean isProven()
    {
        return proven;
    }

    /**
     * Get the count of the joins of kinds a polyline can make before the cut.
     * 
     * @return The count.
     */
    public int getJoinsBefore()
    {
        return joinsBefore;
    }

    /**
     * Get the joins of kinds kept that a line can reach from a kind it starts with.
     * 
     * @return The joins, each the kind on the left then the kind on the right.
     */
    public List<List<LineSet.Kind>> getJoins()
    {
        final List<List<LineSet.Kind>> list = new ArrayList<>();
        for (int k = 0; k < kinds.size(); k++)
        {
            for (int n = 0; n < kinds.size(); n++)
            {
                if (joins[k][n] && !reached[k].isEmpty())
                {
                    list.add(List.of(kinds.get(k), kinds.get(n)));
                }
            }
        }
        return list;
    }

    /**
     * Get the kinds a line can start with.
     * 
     * @return The kinds.
     */
    public List<LineSet.Kind> getStarts()
    {
        final List<LineSet.Kind> list = new ArrayList<>();
        for (int k = 0; k < kinds.size(); k++)
        {
            if (starts[k])
            {
                list.add(kinds.get(k));
            }
        }
        return list;
    }

    /**
     * A set of columns that can be at the last place of the lines of some kinds.
     * 
     * @param kind The kind of the last place.
     * @param columns The columns.
     * @param path The kinds of the shortest line that reached it.
     */
    private record Node(int kind, BitSet columns, List<Integer> path)
    {
        // Value.
    }
}
