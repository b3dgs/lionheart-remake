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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.b3dgs.lionheart.input.Actions;

/**
 * The end of a route at rest: the actions released until the hero stands still, then short holds to the left and to the
 * right that bring him to the place, the last to the right so that he looks to the right. What a short hold moves is
 * measured there with the real hero, then the holds are chosen by their sum and played again.
 */
final class Settle
{
    /** Most plays of an end. */
    static final int TRIES = 2;
    /** Longest short hold, steps. */
    private static final int TAPS = 14;
    /** Most short holds. */
    private static final int DEPTH = 4;
    /** Most steps until he stands still. */
    private static final int STILL = 80;
    /** Steps at rest at the end of a route. */
    private static final int REST = 10;
    /** Parts of a meter that tell two places at rest apart. */
    private static final double FINE = 1024.0;
    /** Short hold to the right by a hero who looks to the right. */
    private static final int RIGHT = 0;
    /** Short hold to the right by a hero who looks to the left. */
    private static final int BACK = 1;
    /** Short hold to the left by a hero who looks to the right. */
    private static final int LEFT = 2;

    /** Creates a play at the start. */
    private final Supplier<Run> runs;
    /** The goal. */
    private final Goal goal;
    /** The places at rest already tried. */
    private final Set<Long> tried = new HashSet<>();
    /** The plays tried. */
    private int tries;
    /** What each short hold moves, by kind then steps, meters, {@link Double#NaN} if not measured. */
    private final double[][] moves = new double[LEFT + 1][TAPS + 1];
    /** The steps of each short hold until the hero is still again, by kind then steps. */
    private final int[][] waits = new int[LEFT + 1][TAPS + 1];
    /** The short holds chosen, those to the left negative. */
    private int[] best = {};
    /** The distance to the place after the short holds chosen, meters. */
    private double bestMiss;
    /** The steps of the short holds chosen. */
    private int bestSteps;

    /**
     * Create the end of the routes of a search.
     * 
     * @param runs Creates a play with the hero at rest at the start.
     * @param goal The goal.
     */
    Settle(Supplier<Run> runs, Goal goal)
    {
        super();

        this.runs = runs;
        this.goal = goal;
    }

    /**
     * Get the plays tried since the last call.
     * 
     * @return The count.
     */
    int takeTries()
    {
        final int count = tries;
        tries = 0;
        return count;
    }

    /**
     * End a route at rest at the goal.
     * 
     * @param route The route to a place beside the goal.
     * @return The route with its end, {@code null} for none.
     */
    Route end(Route route)
    {
        final List<Hold> holds = new ArrayList<>(route.holds());
        int[] taps = null;
        try (Run run = runs.get())
        {
            tries++;
            run.play(route);
            final int still = still(run);
            if (still >= 0 && isNew(run))
            {
                if (still > 0)
                {
                    holds.add(new Hold(0, still));
                }
                final double aside = goal.getAside(run);
                final boolean right = run.getHero().isRight();
                measure(run);
                taps = choose(aside, right);
            }
        }
        return taps == null ? null : play(holds, taps);
    }

    /**
     * Keep a place at rest, tried once.
     * 
     * @param run The run, at rest.
     * @return {@code true} if it is new.
     */
    private boolean isNew(Run run)
    {
        final int side = run.getHero().isRight() ? 1 : 0;
        return tried.add(Long.valueOf(Math.round(run.getX() * FINE) * 2 + side));
    }

    /**
     * Play the short holds after a route and rest.
     * 
     * @param holds The holds of the route, until the hero is still.
     * @param taps The short holds.
     * @return The whole route, {@code null} if it does not end at rest at the goal.
     */
    private Route play(List<Hold> holds, int[] taps)
    {
        try (Run run = runs.get())
        {
            tries++;
            run.play(new Route(holds));
            for (final int tap : taps)
            {
                final Hold hold = hold(tap);
                run.play(new Route(List.of(hold)));
                holds.add(hold);
                final int before = run.getSteps();
                still(run);
                if (run.getSteps() > before)
                {
                    holds.add(new Hold(0, run.getSteps() - before));
                }
            }
            final Hold rest = new Hold(0, REST);
            run.play(new Route(List.of(rest)));
            holds.add(rest);
            return goal.isMet(run) ? new Route(holds) : null;
        }
    }

    /**
     * Get the hold of a short hold.
     * 
     * @param tap The steps, negative to the left.
     * @return The hold.
     */
    private static Hold hold(int tap)
    {
        if (tap < 0)
        {
            return Hold.of(-tap, Actions.LEFT);
        }
        return Hold.of(tap, Actions.RIGHT);
    }

    /**
     * Release the actions until the hero stands still on the ground of the goal.
     * 
     * @param run The run.
     * @return The steps played, -1 if he does not.
     */
    private int still(Run run)
    {
        for (int step = 0; step < STILL && !run.isOver(); step++)
        {
            if (run.isAtRest())
            {
                return goal.isLevel(run) ? step : -1;
            }
            run.step(0);
        }
        return -1;
    }

    /**
     * Measure what each short hold moves, one after the other from where the hero is: to the right then to the left, so
     * that he stays around.
     * 
     * @param run The run, at rest.
     */
    private void measure(Run run)
    {
        for (final double[] kind : moves)
        {
            Arrays.fill(kind, Double.NaN);
        }
        boolean on = true;
        for (int steps = 1; steps <= TAPS && on; steps++)
        {
            on = measure(run, steps) && measure(run, -steps) && measure(run, steps) && measure(run, -steps);
        }
    }

    /**
     * Measure what a short hold moves.
     * 
     * @param run The run, at rest.
     * @param tap The steps, negative to the left.
     * @return {@code true} if he is at rest again.
     */
    private boolean measure(Run run, int tap)
    {
        final boolean right = run.getHero().isRight();
        final double from = run.getX();
        final Hold hold = hold(tap);
        run.play(new Route(List.of(hold)));
        final int still = still(run);
        if (still < 0)
        {
            return false;
        }
        if (tap > 0 || right)
        {
            final int kind = getKind(tap, right);
            moves[kind][hold.steps()] = run.getX() - from;
            waits[kind][hold.steps()] = still;
        }
        return true;
    }

    /**
     * Get the kind of a short hold.
     * 
     * @param tap The steps, negative to the left.
     * @param right {@code true} if the hero looks to the right.
     * @return The kind.
     */
    private static int getKind(int tap, boolean right)
    {
        if (tap < 0)
        {
            return LEFT;
        }
        return right ? RIGHT : BACK;
    }

    /**
     * Choose the short holds that bring the hero to the place: the fewest steps within the tolerance, else the nearest.
     * 
     * @param aside The way to the place, meters.
     * @param right {@code true} if he looks to the right.
     * @return The short holds, {@code null} if none brings him within the tolerance.
     */
    private int[] choose(double aside, boolean right)
    {
        best = null;
        bestMiss = goal.getTolerance();
        bestSteps = Integer.MAX_VALUE;
        choose(new int[0], aside, 0, right);
        return best;
    }

    /**
     * Try each short hold after others.
     * 
     * @param taps The short holds before.
     * @param aside The way left to the place, meters.
     * @param steps The steps before.
     * @param right {@code true} if he looks to the right.
     */
    private void choose(int[] taps, double aside, int steps, boolean right)
    {
        if (right && Math.abs(aside) <= bestMiss && steps < bestSteps)
        {
            best = taps;
            bestSteps = steps;
        }
        for (int tap = right ? -TAPS : 1; tap <= TAPS && taps.length < DEPTH; tap++)
        {
            final int kind = getKind(tap, right);
            final int length = Math.abs(tap);
            if (tap != 0 && !Double.isNaN(moves[kind][length]))
            {
                final int[] next = Arrays.copyOf(taps, taps.length + 1);
                next[taps.length] = tap;
                choose(next, aside - moves[kind][length], steps + length + waits[kind][length], tap > 0);
            }
        }
    }
}
