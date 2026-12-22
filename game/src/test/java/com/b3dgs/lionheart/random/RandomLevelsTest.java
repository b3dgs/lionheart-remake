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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionheart.reach.Arrival;
import com.b3dgs.lionheart.reach.Place;
import com.b3dgs.lionheart.reach.Route;

/**
 * The proof of the random levels (requirement E7): a level can be ended whatever its seed. The real hero replays the
 * routes of the blocks, joined, from the start of the level to its exit ({@link SeedRun}).
 */
final class RandomLevelsTest
{
    /** The stage. */
    private static final RandomStage STAGE = new RandomStage(BlockRoutes.RESOURCES, BlockRoutes.STAGE);
    /** Seeds replayed. */
    private static final int SEEDS = 50;
    /** Steps to walk to the edge of the hole, 12 cells, then to fall: 2 and 4 seconds. */
    private static final int FALL_STEPS = 300;

    /**
     * Test the route of each block alone: it ends at rest exactly on the exit, without a hit.
     */
    @Test
    void testBlocks()
    {
        for (final String name : STAGE.getBlocks().getNames())
        {
            final JoinedLevel level = new JoinedLevel(STAGE.getBlocks(), List.of(name));
            final Arrival arrival = BlockRoutes.reach(STAGE, level).replay(BlockRoutes.place(level.getSeams().get(0)),
                                                                          BlockRoutes.getRoute(name));

            assertTrue(arrival.rest(), name);
            assertFalse(arrival.lost(), name);
            assertEquals(0, arrival.hurts(), name);
            assertEquals(BlockRoutes.place(level.getSeams().get(1)), arrival.place(), name);
        }
    }

    /**
     * Test a fall in a hole, from the highest ground a level can have: a life is lost within 4 seconds.
     */
    @Test
    void testFall()
    {
        final List<String> names = List.of("slope-up", "slope-up-palms", "slope-up-short", "hole-4", "slope-down");
        final JoinedLevel level = new JoinedLevel(STAGE.getBlocks(), names);
        final Place edge = BlockRoutes.place(level.getSeams().get(3));
        final Route right = Route.read(new JsonReader().read("""
            {"steps": %d, "input": [{"step": 0, "action": "right", "down": true}]}
            """.formatted(Integer.valueOf(FALL_STEPS)), "right").asObject());
        final Arrival arrival = BlockRoutes.reach(STAGE, level).replay(edge, right);

        assertTrue(arrival.lost());
        assertEquals(20, level.getSeams().get(3).row() - level.getSeams().get(0).row());
        assertTrue(arrival.steps() < FALL_STEPS, () -> arrival.toString());
    }

    /**
     * Test 50 of the seeds 0 to 999: the exit is taken, no life nor hit point lost. The thousand takes more than half a
     * minute in a build that measures its coverage: {@link SeedRun#main(String[])} proves it.
     */
    @Test
    void testSeeds()
    {
        final List<SeedRun.Result> results = IntStream.range(0, SEEDS)
                                                      .map(index -> index * (SeedRun.SEEDS / SEEDS))
                                                      .parallel()
                                                      .mapToObj(seed -> SeedRun.run(STAGE, seed))
                                                      .toList();

        assertEquals(List.of(), results.stream().filter(run -> !SeedRun.ENDED.equals(run.result())).toList());
        assertEquals(0, results.stream().mapToInt(SeedRun.Result::hurts).sum());
        assertEquals(SEEDS, results.size());
    }
}
