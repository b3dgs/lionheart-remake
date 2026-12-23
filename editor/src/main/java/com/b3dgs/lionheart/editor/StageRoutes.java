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
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.reach.Budget;
import com.b3dgs.lionheart.reach.Goal;
import com.b3dgs.lionheart.reach.Reach;
import com.b3dgs.lionheart.scene.StageStart;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageProgress;

/**
 * The routes of a stage: each checkpoint and each exit of its level, reached by the real hero ({@link Reach}) or not
 * found within the budget. The hero starts where the game puts him: at the start of the stage or at the restart of a
 * checkpoint of a lower order, the nearest one first, then the one just before.
 */
final class StageRoutes
{
    /** The resources. */
    private final Resources resources;
    /** The stage file. */
    private final ResourceKey stage;
    /** The version of the levels of the difficulty. */
    private final String levels;
    /** The budget of each search. */
    private final Budget budget;

    /**
     * Create the routes of a stage.
     * 
     * @param resources The resources.
     * @param stage The stage file.
     * @param levels The version of the levels of the difficulty.
     * @param budget The budget of each search.
     */
    StageRoutes(Resources resources, ResourceKey stage, String levels, Budget budget)
    {
        super();

        this.resources = resources;
        this.stage = stage;
        this.levels = levels;
        this.budget = budget;
    }

    /**
     * Add the starts of a layer.
     * 
     * @param objects The layer.
     * @param starts The starts, completed.
     */
    private static void addStarts(ObjectLayer objects, List<Start> starts)
    {
        for (final LevelEntry entry : objects.entries())
        {
            if (StageProgress.START.equals(entry.name()))
            {
                starts.add(new Start(entry.name(), LevelProgress.NO_ORDER, entry.x(), entry.y()));
            }
        }
    }

    /**
     * Search the route of each checkpoint, by its order, then of each exit.
     * 
     * @param listener Gets each answer as soon as it is known.
     * @return The answers, in the same order.
     */
    List<StageRoute> search(Consumer<StageRoute> listener)
    {
        final StageFile file = StageFile.load(resources, stage);
        final List<Start> starts = new ArrayList<>();
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        final List<LevelExit> exits = new ArrayList<>();
        for (final LevelLayer layer : file.loadLevel(resources, file.getDifficultyOrFirst(levels)).layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                addStarts(objects, starts);
                checkpoints.addAll(objects.checkpoints());
                exits.addAll(objects.exits());
            }
        }
        checkpoints.sort(Comparator.comparingInt(LevelCheckpoint::order));
        final List<StageRoute> routes = new ArrayList<>();
        for (final LevelCheckpoint checkpoint : checkpoints)
        {
            final Start next = new Start(checkpoint.name(),
                                         checkpoint.order(),
                                         checkpoint.restartX(),
                                         checkpoint.restartY());
            routes.add(search(sort(starts, next), Goal.checkpoint(checkpoint)));
            listener.accept(routes.get(routes.size() - 1));
            starts.add(next);
        }
        for (final LevelExit exit : exits)
        {
            final Start end = new Start(exit.name(), LevelProgress.NO_ORDER, exit.area().x(), exit.area().y());
            routes.add(search(sort(starts, end), Goal.exit(exit)));
            listener.accept(routes.get(routes.size() - 1));
        }
        return routes;
    }

    /**
     * Get the starts of the searches of a place: the nearest, then the one just before by its order.
     * 
     * @param starts The starts before the place, by their order.
     * @param place The place.
     * @return The starts, one or two.
     */
    private static List<Start> sort(List<Start> starts, Start place)
    {
        final Start last = starts.get(starts.size() - 1);
        Start nearest = last;
        for (final Start start : starts)
        {
            if (start.getDistance(place) < nearest.getDistance(place))
            {
                nearest = start;
            }
        }
        return nearest.equals(last) ? List.of(last) : List.of(nearest, last);
    }

    /**
     * Search a route from each start until one is found.
     * 
     * @param starts The starts.
     * @param goal The goal.
     * @return The first route found, else the answer that came the nearest.
     */
    private StageRoute search(List<Start> starts, Goal goal)
    {
        StageRoute best = null;
        for (final Start start : starts)
        {
            if (best == null || !best.answer().found())
            {
                final Reach reach = new Reach(resources,
                                              new StageStart(stage, levels, 1.0, start.order(), false),
                                              Reach.VIEW);
                final StageRoute route = new StageRoute(goal.toString(),
                                                        start.name(),
                                                        reach.search(null, goal, budget));
                if (best == null || route.answer().left() < best.answer().left())
                {
                    best = route;
                }
            }
        }
        return best;
    }

    /**
     * A place where the game puts the hero.
     * 
     * @param name The name of the entry or of the checkpoint.
     * @param order The order of the checkpoint, {@link LevelProgress#NO_ORDER} for the start.
     * @param x The place, meters.
     * @param y The place, meters, y upwards.
     */
    private record Start(String name, int order, double x, double y)
    {
        /**
         * Get the distance to a place.
         * 
         * @param place The place.
         * @return The distance, meters.
         */
        double getDistance(Start place)
        {
            return Math.hypot(place.x - x, place.y - y);
        }
    }
}
