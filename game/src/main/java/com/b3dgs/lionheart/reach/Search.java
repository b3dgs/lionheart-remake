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
package com.b3dgs.lionheart.reach;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.Supplier;

import com.b3dgs.lionheart.core.Scale;

/**
 * A search of a route to a goal, the nearest states first. A round tries every option of {@link Tries} from
 * {@value #ROUND} states at once, on every core, and keeps the new states in the order of the options: the answer does
 * not depend on the cores.
 */
final class Search
{
    /** States tried in a round. */
    private static final int ROUND = 4;
    /** Way of a step at full speed, meters. */
    private static final double SPEED = Scale.toMeters(2.0);
    /** Weight of the way left against the way done. */
    private static final double GREED = 2.0;
    /** Cost of each state already kept in the same cell, meters. */
    private static final double KNOWN = 0.5;
    /** Cost of a hit point lost, meters. */
    private static final double HURT = 20.0;

    /** Creates a play at the start. */
    private final Supplier<Run> runs;
    /** The goal. */
    private final Goal goal;
    /** The budget. */
    private final Budget budget;
    /** The threads. */
    private final ExecutorService pool;
    /** What is tried from a state. */
    private final Tries options;
    /** The end at rest. */
    private final Settle settle;
    /** The states to try, the best first. */
    private final PriorityQueue<Entry> open = new PriorityQueue<>(Comparator.comparingDouble(Entry::score)
                                                                            .thenComparingInt(Entry::number));
    /** The states kept. */
    private final Set<Long> known = new HashSet<>();
    /** The states kept by cell. */
    private final Map<Integer, Integer> cells = new HashMap<>();
    /** The nearest state to the goal. */
    private Node nearest;
    /** The route found, {@code null} for none yet. */
    private Route found;
    /** The plays tried. */
    private int tries;
    /** The states kept, in their order. */
    private int number;

    /**
     * Create a search.
     * 
     * @param runs Creates a play with the hero at rest at the start.
     * @param goal The goal.
     * @param budget The budget.
     * @param pool The threads.
     */
    Search(Supplier<Run> runs, Goal goal, Budget budget, ExecutorService pool)
    {
        super();

        this.runs = runs;
        this.goal = goal;
        this.budget = budget;
        this.pool = pool;
        options = new Tries(runs, goal, budget);
        nearest = options.start();
        settle = new Settle(runs, goal);
    }

    /**
     * Search until a route is found, the budget is spent or no state is left to try.
     * 
     * @return The route to the goal, else to the nearest state reached.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a play failed.
     */
    Answer run() throws InterruptedException, ExecutionException
    {
        keep(List.of(nearest));
        while (found == null && tries < budget.tries() && !open.isEmpty())
        {
            for (final Future<List<Node>> future : start())
            {
                keep(future.get());
            }
        }
        final Route route = found != null ? found : nearest.getRoute();
        try (Run run = runs.get())
        {
            run.play(route);
            final boolean reached = found != null && goal.isMet(run);
            return new Answer(reached, route, run.getArrival(), reached ? 0.0 : nearest.left(), tries);
        }
    }

    /**
     * Start a round: every option of the best states, within the budget.
     * 
     * @return The states each option will give, in the order of the options.
     */
    private List<Future<List<Node>>> start()
    {
        final List<Future<List<Node>>> futures = new ArrayList<>();
        for (int i = 0; i < ROUND && !open.isEmpty(); i++)
        {
            final Node node = open.poll().node();
            for (final int option : Tries.OPTIONS)
            {
                if (tries < budget.tries())
                {
                    tries++;
                    futures.add(pool.submit(() -> options.extend(node, option)));
                }
            }
        }
        return futures;
    }

    /**
     * Keep the new states of a hold, and the route if one of them meets the goal.
     * 
     * @param nodes The states, in the order of the steps.
     */
    private void keep(List<Node> nodes)
    {
        for (final Node node : nodes)
        {
            if (found == null && node.met())
            {
                found = node.getRoute();
            }
            if (known.add(Long.valueOf(node.key())))
            {
                final int before = cells.merge(Integer.valueOf(node.cell()), Integer.valueOf(1), Integer::sum) - 1;
                final double score = GREED * node.left() + SPEED * node.steps() + KNOWN * before + HURT * node.hurts();
                open.add(new Entry(score, number, node));
                number++;
                if (node.left() < nearest.left())
                {
                    nearest = node;
                }
                end(node);
            }
        }
    }

    /**
     * Try to end at rest from a state beside the place.
     * 
     * @param node The state.
     */
    private void end(Node node)
    {
        if (found == null && node.near() && tries + Settle.TRIES <= budget.tries())
        {
            found = settle.end(node.getRoute());
            tries += settle.takeTries();
        }
    }

    /**
     * A state to try.
     * 
     * @param score The score, the lowest first.
     * @param number The number of the state, in the order they are kept.
     * @param node The state.
     */
    private record Entry(double score, int number, Node node)
    {
    }
}
