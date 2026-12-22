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
package com.b3dgs.lionheart.random;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.reach.Answer;
import com.b3dgs.lionheart.reach.Budget;
import com.b3dgs.lionheart.reach.Goal;
import com.b3dgs.lionheart.reach.Place;
import com.b3dgs.lionheart.reach.Reach;
import com.b3dgs.lionheart.reach.Route;
import com.b3dgs.lionheart.scene.StageStart;

/**
 * The routes of the blocks of the random levels, one file each in {@code routes/} of the test resources: found once by
 * the search with the real hero ({@link #main(String[])}), from standing at rest on the entry of the block to standing
 * at rest on its exit, in a level of this block alone. The routes of the blocks of a level, one after the other, then
 * the one from the last block to the exit, are the route of the level.
 */
final class BlockRoutes
{
    /** The stage of the mode. */
    static final ResourceKey STAGE = new ResourceKey("worlds/random/stage.json");
    /** The resources of the game. */
    static final Resources RESOURCES = new Resources(files());

    /** The routes read, by several threads at once. */
    private static final Map<String, Route> READ = new ConcurrentHashMap<>();
    /** The most bytes of a route. */
    private static final int LIMIT = 1 << 20;

    /**
     * Search the route of each block, or of the blocks named, and write them.
     * 
     * @param args The folder of the routes, then the names of the blocks, none for every one.
     * @throws IOException If a file cannot be written.
     */
    public static void main(String[] args) throws IOException // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final List<String> named = List.of(args).subList(1, args.length);
        final RandomStage stage = new RandomStage(RESOURCES, STAGE);
        for (final String name : stage.getBlocks().getNames())
        {
            if (named.isEmpty() || named.contains(name))
            {
                final JoinedLevel level = new JoinedLevel(stage.getBlocks(), List.of(name));
                final Place exit = place(level.getSeams().get(1));
                write(Path.of(args[0]), name, reach(stage, level), place(level.getSeams().get(0)), Goal.stand(exit, 0.0));
            }
        }
        if (named.isEmpty() || named.contains(BlockSet.END))
        {
            final JoinedLevel level = new JoinedLevel(stage.getBlocks(), List.of());
            final Seam seam = level.getSeams().get(0);
            final LevelArea area = new LevelArea((double) seam.column() + LevelPoints.EXIT_COLUMNS, seam.feet(), 1.0, 1.0);
            final LevelExit exit = new LevelExit("exit", area, STAGE, "start", Transition.FADE);
            write(Path.of(args[0]), BlockSet.END, reach(stage, level), place(seam), Goal.exit(exit));
        }
    }

    /**
     * Search a route and write it.
     * 
     * @param folder The folder of the routes.
     * @param name The name of the block.
     * @param reach The tool on its level.
     * @param from Where the hero starts.
     * @param goal What he reaches.
     * @throws IOException If the file cannot be written.
     */
    private static void write(Path folder, String name, Reach reach, Place from, Goal goal) throws IOException
    {
        final long start = System.nanoTime();
        final Answer answer = reach.search(from, goal, Budget.DEFAULT);
        final double seconds = (System.nanoTime() - start) / 1.0E9;
        System.out.printf("%s found=%s steps=%d tries=%d left=%.1f %s %.1f s%n",
                          name,
                          answer.found(),
                          answer.route().getSteps(),
                          answer.tries(),
                          answer.left(),
                          answer.arrival(),
                          seconds);
        if (answer.found())
        {
            final JsonWriter json = new JsonWriter();
            json.beginObject();
            answer.route().write(json);
            json.endObject();
            Files.write(folder.resolve(name + ".json"), json.toBytes());
        }
    }

    /**
     * Get the files of the game.
     * 
     * @return The class path.
     */
    static ClassPathProvider files()
    {
        return new ClassPathProvider(BlockRoutes.class.getClassLoader(), "");
    }

    /**
     * Get the tool on a level.
     * 
     * @param stage The stage.
     * @param level The level.
     * @return The tool.
     */
    static Reach reach(RandomStage stage, JoinedLevel level)
    {
        return new Reach(new Resources(stage.makeFiles(level), files()), StageStart.of(STAGE), Reach.VIEW);
    }

    /**
     * Get the place of the hero on a seam.
     * 
     * @param seam The seam.
     * @return The place.
     */
    static Place place(Seam seam)
    {
        return new Place(seam.x(), seam.feet());
    }

    /**
     * Get the route of a block.
     * 
     * @param name The name of the block, {@link BlockSet#END} for the way to the exit.
     * @return The route.
     */
    static Route getRoute(String name)
    {
        return READ.computeIfAbsent(name, BlockRoutes::read);
    }

    /**
     * Read the route of a block.
     * 
     * @param name The name of the block.
     * @return The route.
     */
    private static Route read(String name)
    {
        final String path = "routes/" + name + ".json";
        try (InputStream input = BlockRoutes.class.getClassLoader().getResourceAsStream(path))
        {
            return Route.read(new JsonReader().read(input.readNBytes(LIMIT), path).asObject());
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Get the route of a level: those of its blocks, then the way to the exit.
     * 
     * @param names The names of the blocks.
     * @return The route.
     */
    static Route join(List<String> names)
    {
        Route route = Route.EMPTY;
        for (final String name : names)
        {
            route = route.then(getRoute(name));
        }
        return route.then(getRoute(BlockSet.END));
    }

    /**
     * No instance.
     */
    private BlockRoutes()
    {
        throw new UnsupportedOperationException();
    }
}
