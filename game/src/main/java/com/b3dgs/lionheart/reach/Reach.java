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

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.StageStart;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The tool "can this place be reached": it plays a stage with the real hero, without drawing nor sound, to search a
 * route or to play one again. The stage is read from its resources, so a level built in memory is one more provider of
 * them. The same stage, start, goal and budget give the same answer, on every machine.
 * 
 * <p>
 * A route starts from the hero at rest, looking to the right: at a place given, or where the stage puts him (its start,
 * or the restart of a checkpoint). A search blocks its thread and uses every core: run it apart from the thread of a
 * window. It walks, jumps, climbs and strikes; it is not made for a boss, the ride or the flight.
 * </p>
 */
public final class Reach
{
    /** Size of the view of the original on a base frame: the actors are created around it. */
    public static final ViewSize VIEW = new ViewSize(320, 240);
    /** Steps after which the hero stands at rest at the start. */
    private static final int START_STEPS = 2;

    /** The plays of the stage. */
    private final Plays plays;

    /**
     * Create the tool for a stage.
     * 
     * @param resources The resources of the game and of the stage, read by several threads at once.
     * @param stage The stage and how it starts, without the black steps ({@link StageStart#waits()}).
     * @param view The size of the view, {@link #VIEW} by default: a route past actors depends on it.
     */
    public Reach(Resources resources, StageStart stage, ViewSize view)
    {
        super();

        plays = new Plays(resources, stage, view);
    }

    /**
     * Search a route.
     * 
     * @param from The place where the hero stands at rest, {@code null} for the start of the stage.
     * @param goal What to reach.
     * @param budget What the search may spend.
     * @return The route, else the nearest place to the goal reached.
     * @throws IllegalArgumentException If the hero does not stand at rest at the place given.
     * @throws IllegalStateException If the thread is interrupted or a play fails.
     */
    public Answer search(Place from, Goal goal, Budget budget)
    {
        if (from != null)
        {
            checkRest(from);
        }
        final ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        try
        {
            return new Search(() -> plays.open(from), goal, budget, pool).run();
        }
        catch (final InterruptedException exception)
        {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
        catch (final ExecutionException exception)
        {
            throw new IllegalStateException(exception);
        }
        finally
        {
            pool.shutdownNow();
        }
    }

    /**
     * Check that the hero stands at rest at a place.
     * 
     * @param from The place.
     * @throws IllegalArgumentException If he does not.
     */
    private void checkRest(Place from)
    {
        final Arrival arrival = replay(from, new Route(List.of(new Hold(0, START_STEPS))));
        if (!arrival.rest())
        {
            throw new IllegalArgumentException("The hero is not at rest at " + from);
        }
    }

    /**
     * Play a route again.
     * 
     * @param from The place where the hero stands at rest, {@code null} for the start of the stage.
     * @param route The route.
     * @return Where the hero ends and what he lost.
     */
    public Arrival replay(Place from, Route route)
    {
        try (Run run = plays.open(from))
        {
            run.play(route);
            return run.getArrival();
        }
    }
}
