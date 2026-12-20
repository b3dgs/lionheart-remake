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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the route tool of the playtests: its holds read back from the events it writes, the second press of a jump,
 * the goals, the copy of a run that a search goes on from, and a short search that reaches its goal.
 */
final class RouteSearchTest
{
    /** The stage of the search. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** Steps of a hold of the search. */
    private static final int SEG = 12;
    /** Meters walked to the goal. */
    private static final double WALK = 3.0;
    /** Most holds of the short search. */
    private static final int DEPTH = 6;
    /** The playtest whose keys the copy plays. */
    private static final ResourceKey PLAYTEST = new ResourceKey("playtests/stage-1-1.json");
    /** Most bytes of a playtest. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Step of the copy. */
    private static final int FORK = 300;
    /** Steps played after the copy. */
    private static final int AFTER = 400;

    /**
     * Get the keys held at each step of holds.
     * 
     * @param holds The holds.
     * @return The keys of each step.
     */
    private static List<Integer> steps(List<RouteSearch.Hold> holds)
    {
        final List<Integer> keys = new ArrayList<>();
        int before = 0;
        for (final RouteSearch.Hold hold : holds)
        {
            for (int i = 0; i < hold.steps(); i++)
            {
                before = RouteSearch.held(hold, i, before);
                keys.add(Integer.valueOf(before));
            }
        }
        return keys;
    }

    /**
     * Get the state of a run: the place, the pose and the hit points of the hero, the objects, the steps and the hit
     * points lost.
     * 
     * @param run The run.
     * @return The state.
     */
    private static String state(RouteSearch.Run run)
    {
        final StagePlay play = run.getPlay();
        return run.getStep() + " " + run.getX() + " " + run.getFeet() + " " + run.getPose() + " "
               + play.getStock(0).getHitPoints() + " " + play.getActors().getCount() + " " + run.getHurts();
    }

    /**
     * Read a script of events.
     * 
     * @param events The events.
     * @param steps The steps.
     * @return The script.
     */
    private static JsonObject script(String events, int steps)
    {
        final String json = "{\"steps\": " + steps + ", \"input\": [" + events + "]}";
        return new JsonReader().read(json.getBytes(StandardCharsets.UTF_8), "script").asObject();
    }

    /**
     * Test that the holds read from the events of holds are held at the same steps, a jump pressed again included.
     */
    @Test
    void testEventsReadBack()
    {
        final List<RouteSearch.Hold> holds = List.of(new RouteSearch.Hold(RouteSearch.keys("R"), 5, true),
                                                     new RouteSearch.Hold(RouteSearch.keys("RJ"), 3, true),
                                                     new RouteSearch.Hold(RouteSearch.keys("J"), 4, true),
                                                     new RouteSearch.Hold(RouteSearch.keys(""), 2, true));
        final List<RouteSearch.Hold> read = RouteSearch.read(script(RouteSearch.events(holds), 14));

        assertEquals(steps(holds), steps(read));
        assertTrue(read.size() > holds.size(), "The jump released for a step is a hold of its own");
    }

    /**
     * Test that a hold pressing again releases a jump held before for its first step only.
     */
    @Test
    void testPressAgain()
    {
        final int jump = RouteSearch.keys("J");
        final RouteSearch.Hold again = new RouteSearch.Hold(jump, 3, true);
        final RouteSearch.Hold kept = new RouteSearch.Hold(jump, 3, false);

        assertEquals(0, RouteSearch.held(again, 0, jump));
        assertEquals(jump, RouteSearch.held(again, 1, 0));
        assertEquals(jump, RouteSearch.held(again, 0, 0));
        assertEquals(jump, RouteSearch.held(kept, 0, jump));
    }

    /**
     * Test the reading of goals.
     */
    @Test
    void testGoals()
    {
        final List<RouteSearch.Goal> goals = RouteSearch.goals("10.5,12,1,1;20,30,2,0;5,6,1,2");

        assertEquals(3, goals.size());
        assertEquals(RouteSearch.Goal.CARRIED, goals.get(2).mode());
        assertEquals(new RouteSearch.Goal(10.5, 12.0, 1.0, RouteSearch.Goal.STAND), goals.get(0));
        assertEquals(RouteSearch.Goal.PASS, goals.get(1).mode());
    }

    /**
     * Test that a copy of a run, made in another thread, plays on as the run and as a replay from step 0: the keys of
     * the playtest of 1_1 played to step 300, then 400 steps on the copy, then on the run, then the replay.
     * 
     * @throws Exception If the copy failed.
     */
    @Test
    void testForkPlaysAsReplay() throws Exception
    {
        final JsonObject script = new JsonReader().read(Game.createResources().readBytes(PLAYTEST, MAX_SCRIPT),
                                                        PLAYTEST.path())
                                                  .asObject();
        final List<Integer> keys = steps(RouteSearch.read(script));
        final ResourceKey stage = new ResourceKey(script.get("level").asString());
        final List<String> forked = new ArrayList<>();
        final List<String> kept = new ArrayList<>();
        final List<String> replayed = new ArrayList<>();
        final ExecutorService pool = Executors.newSingleThreadExecutor();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(stage, new ViewSize(320, 240)));
             RouteSearch.Run replay = new RouteSearch.Run(RouteSearch.create(stage, new ViewSize(320, 240))))
        {
            for (int step = 0; step < FORK; step++)
            {
                run.step(keys.get(step).intValue());
                replay.step(keys.get(step).intValue());
            }
            pool.submit(() ->
            {
                try (RouteSearch.Run fork = run.fork())
                {
                    for (int step = FORK; step < FORK + AFTER; step++)
                    {
                        fork.step(keys.get(step).intValue());
                        forked.add(state(fork));
                    }
                    forked.add(fork.getSeen().toString());
                }
            }).get();
            for (int step = FORK; step < FORK + AFTER; step++)
            {
                run.step(keys.get(step).intValue());
                kept.add(state(run));
                replay.step(keys.get(step).intValue());
                replayed.add(state(replay));
            }
            kept.add(run.getSeen().toString());
            replayed.add(replay.getSeen().toString());
        }
        finally
        {
            pool.shutdownNow();
        }

        assertEquals(replayed, kept);
        assertEquals(replayed, forked);
        assertNotEquals(forked.get(0), forked.get(AFTER - 1), "The hero moves after the copy");
    }

    /**
     * Test that a short search from the start of 1_1 reaches a goal a few meters to the right, and writes a playtest
     * that expects no restart and no death.
     * 
     * @throws Exception If the search failed.
     */
    @Test
    void testSearchReachesGoal() throws Exception
    {
        final RouteSearch search = new RouteSearch(STAGE, new ViewSize(320, 240), SEG, 2, 0);
        final double x;
        final double feet;
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(STAGE, new ViewSize(320, 240))))
        {
            run.play(new RouteSearch.Hold(0, SEG, false));
            x = run.getX();
            feet = run.getFeet();
        }
        final List<RouteSearch.Hold> start = List.of(new RouteSearch.Hold(0, SEG, false));
        final List<RouteSearch.Hold> found = search.extend(start,
                                                           List.of(new RouteSearch.Goal(x + WALK, feet, 1.0, RouteSearch.Goal.PASS)),
                                                           DEPTH);

        assertTrue(search.isDone());
        assertTrue(found.size() > start.size());
        final String json = search.write(found);
        assertTrue(json.contains("\"restarts\""));
        assertTrue(json.contains("\"sfx13\",\n      \"equals\": false"));
    }
}
