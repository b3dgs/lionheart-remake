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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionheart.reach.Arrival;
import com.b3dgs.lionheart.reach.Reach;
import com.b3dgs.lionheart.reach.Route;

/**
 * The proof of a seed of the random levels: the level is built, the routes of its blocks are joined and the real hero
 * replays them from the start of the stage to its exit. {@link #main(String[])} writes the table of the seeds 0 to 999.
 */
final class SeedRun
{
    /** The seeds proven. */
    static final int SEEDS = 1000;
    /** The result of a seed whose exit is taken without a life lost. */
    static final String ENDED = "ended";
    /** Nanoseconds in a millisecond. */
    private static final double MILLIS = 1.0E6;

    /**
     * Write the table of the seeds, one line each, one after the other on one thread.
     * 
     * @param args The file.
     * @throws IOException If it cannot be written.
     */
    public static void main(String[] args) throws IOException // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final RandomStage stage = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE);
        final List<String> lines = new ArrayList<>();
        lines.add("seed\tblocks\tcells\tsteps\tbuild ms\treplay ms\tresult");
        for (int seed = 0; seed < SEEDS; seed++)
        {
            lines.add(run(stage, seed).toLine());
        }
        Files.write(Path.of(args[0]), lines, StandardCharsets.UTF_8);
    }

    /**
     * Build the level of a seed and replay its route.
     * 
     * @param stage The stage of the mode.
     * @param seed The seed.
     * @return The result.
     */
    static Result run(RandomStage stage, int seed)
    {
        final long start = System.nanoTime();
        final List<String> names = stage.choose(seed);
        final JoinedLevel level = new JoinedLevel(stage.getBlocks(), names);
        final Reach reach = BlockRoutes.reach(stage, level);
        final long built = System.nanoTime();
        final Arrival arrival = reach.replay(null, BlockRoutes.join(names));
        final long end = System.nanoTime();
        final boolean ended = arrival.exit() != null && !arrival.lost();
        return new Result(seed,
                          names.size(),
                          level.getWidth(),
                          arrival.steps(),
                          (built - start) / MILLIS,
                          (end - built) / MILLIS,
                          arrival.hurts(),
                          ended ? ENDED : findSeam(reach, level, names));
    }

    /**
     * Find the first seam that the hero does not reach at rest, exactly there.
     * 
     * @param reach The tool on the level.
     * @param level The level.
     * @param names The names of its blocks.
     * @return What happened there.
     */
    private static String findSeam(Reach reach, JoinedLevel level, List<String> names)
    {
        Route route = Route.EMPTY;
        for (int i = 0; i < names.size(); i++)
        {
            route = route.then(BlockRoutes.getRoute(names.get(i)));
            final Arrival arrival = reach.replay(null, route);
            if (!arrival.rest() || !arrival.place().equals(BlockRoutes.place(level.getSeams().get(i + 1))))
            {
                return "seam " + (i + 1) + " after " + names.get(i) + ": " + arrival;
            }
        }
        return "exit not taken";
    }

    /**
     * The result of a seed.
     * 
     * @param seed The seed.
     * @param blocks The blocks of the level.
     * @param cells The columns of the level.
     * @param steps The steps played.
     * @param build The time to build the level, milliseconds.
     * @param replay The time to replay the route, a new play included, milliseconds.
     * @param hurts The hit points lost.
     * @param result {@link #ENDED}, or where the route is lost.
     */
    record Result(int seed, int blocks, int cells, int steps, double build, double replay, int hurts, String result)
    {
        /**
         * Get the line of the table.
         * 
         * @return The values, a tabulation between them.
         */
        private String toLine()
        {
            return String.format(Locale.ROOT,
                                 "%d\t%d\t%d\t%d\t%.2f\t%.2f\t%s",
                                 Integer.valueOf(seed),
                                 Integer.valueOf(blocks),
                                 Integer.valueOf(cells),
                                 Integer.valueOf(steps),
                                 Double.valueOf(build),
                                 Double.valueOf(replay),
                                 result);
        }
    }

    /**
     * No instance.
     */
    private SeedRun()
    {
        throw new UnsupportedOperationException();
    }
}
