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
package com.b3dgs.lionheart.actor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Test of {@link ActorSpawn}: the creation just outside the view of any player (requirement P8, objects.md, "Creation
 * and removal"), the removal windows, the attached records, the records created by generators only, the restart.
 */
final class ActorSpawnTest
{
    /** Type used for the plain objects: the target. */
    private static final int TARGET = 6;
    /** Type of the debris, drawn at random. */
    private static final int DEBRIS = 16;
    /** Type of the eater, drawn at random. */
    private static final int EATER = 8;
    /** Top of the map of the flight, meters: 25 rows of 16 pixels. */
    private static final double MAP_TOP = 25.0;
    /**
     * Bottom of the view of the removal tests of world 6, meters: its top at 15 m, {@code screenY} 160 pixels, so
     * {@code camY} 136 and the window of removal 24 pixels (1.5 m) higher than the view.
     */
    private static final double FLIGHT_VIEW = 2.0;

    /**
     * Make a target kind.
     * 
     * @return The kind.
     */
    private static ActorKind target()
    {
        return ActorFixture.kind(TARGET, null, "star 1 1 loop");
    }

    /**
     * Test the creation window: the area of the record within 16 pixels of the view, on the side it enters.
     */
    @Test
    void testCreationWindow()
    {
        final ActorFixture play = new ActorFixture(target());
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 20.9, 5.0, 0, 0),
                                                 ActorFixture.placed(2, TARGET, 21.1, 5.0, 0, 0),
                                                 ActorFixture.placed(3, TARGET, 5.0, 5.0, Placed.GENERATED_ONLY, 0),
                                                 ActorFixture.placed(4, TARGET, 40.0, 5.0, 0, 0)));
        play.step(1);

        final ActorSpawn spawn = play.getActors().getSpawn();
        assertEquals(1, play.count(TARGET));
        assertTrue(spawn.isInitialized(1));
        assertFalse(spawn.isInitialized(2));
        assertFalse(spawn.isInitialized(3));

        play.view(0, 1.0, 0.0);
        play.step(1);
        assertTrue(spawn.isInitialized(2));
        assertEquals(2, play.count(TARGET));
        assertFalse(spawn.isInitialized(4));
    }

    /**
     * Test a view that jumps 5 m (80 pixels, more than the 16 pixels of the creation window) in one step, as the flight
     * of the cheat mode does: it still creates the record it reaches in sight, out of the creation window of the step
     * before (owner, 2026-12-21: no object left out by a fast flight; objects.md, "Creation and drawing: DoGegner");
     * the creation window of the view of this step still limits it.
     */
    @Test
    void testFastView()
    {
        final ActorFixture play = new ActorFixture(target());
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 24.0, 5.0, 0, 0),
                                                 ActorFixture.placed(2, TARGET, 27.0, 5.0, 0, 0)));
        play.step(1);
        final ActorSpawn spawn = play.getActors().getSpawn();
        assertFalse(spawn.isInitialized(1), "24 m: beyond the creation window of 21 m");

        play.view(0, 5.0, 0.0);
        play.step(1);
        assertTrue(spawn.isInitialized(1), "24 m: out of the view of the step before, in the view of this step");
        assertFalse(spawn.isInitialized(2), "27 m: beyond the creation window of 26 m");
        assertEquals(1, play.count(TARGET));
    }

    /**
     * Test the windows of world 6 (objects.md, "Windows"): the view walking right by 1 m a step, the records at 12 m
     * are created at the step where they enter the creation window, off the view on its right, at any height; walking
     * back left, a record on the left is never created, the inner window starting at x
     * 0. Without the flight the records above and under the view are not created, and the one on the left is.
     */
    @Test
    void testFlightWindows()
    {
        assertEquals(List.of(Boolean.TRUE, Boolean.TRUE, Boolean.TRUE, Boolean.FALSE), walk(true));
        assertEquals(List.of(Boolean.FALSE, Boolean.TRUE, Boolean.FALSE, Boolean.TRUE), walk(false));
    }

    /**
     * Test the windows of removal of world 6 (objects.md, "Windows": {@code camY = screenY x 85 / 100}): with
     * {@code screenY} 160 pixels, {@code camY} is 136, so the window of removal (64 pixels around the window of the
     * original) is 24 pixels higher than the view: from -0.5 m to 20.5 m instead of -2 m to 19 m. A record 1 m under
     * the view minus 2 m is removed in the flight only, one at 20.25 m above the view out of the flight only.
     */
    @Test
    void testFlightRemoval()
    {
        assertTrue(isRemoved(true, -1.0), "under camY + 288 in world 6");
        assertFalse(isRemoved(false, -1.0), "over screenY + 288 out of world 6");
        assertFalse(isRemoved(true, 20.25), "under camY - 64 in world 6");
        assertTrue(isRemoved(false, 20.25), "over screenY - 64 out of world 6");
    }

    /**
     * Test the actors kept in the whole level: one 40 m left of the view, that the window of the view removes, stays;
     * one more than the margin out of the level is removed.
     */
    @Test
    void testWholeLevel()
    {
        assertEquals(List.of(Boolean.FALSE, Boolean.FALSE), keep(false));
        assertEquals(List.of(Boolean.TRUE, Boolean.FALSE), keep(true));
    }

    /**
     * Create an actor in a level of 60 m by 20 m and one right of it, the view 40 m right of the first.
     * 
     * @param whole {@code true} to keep the actors of the whole level.
     * @return For each one, whether it is alive after a step.
     */
    private static List<Boolean> keep(boolean whole)
    {
        final ActorFixture play = new ActorFixture(target());
        final ActorSpawn spawn = play.getActors().getSpawn();
        if (whole)
        {
            spawn.setWholeLevel(60.0, 20.0);
        }
        play.view(0, 41.0, 0.0);
        final long inside = spawn.generate(ActorFixture.placed(1, TARGET, 1.0, 5.0, 0, 0), true);
        final long outside = spawn.generate(ActorFixture.placed(2, TARGET, 80.0, 5.0, 0, 0), true);
        play.step(4);
        return List.of(Boolean.valueOf(play.getActors().exists(inside)),
                       Boolean.valueOf(play.getActors().exists(outside)));
    }

    /**
     * Create a record in view, then move the view to {@link #FLIGHT_VIEW} with the window of the original on it and
     * tell if the record was removed.
     * 
     * @param flight {@code true} for the windows of world 6.
     * @param top The top of the record, meters.
     * @return {@code true} if it was removed.
     */
    private static boolean isRemoved(boolean flight, double top)
    {
        final ActorFixture play = new ActorFixture(target());
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setFlight(flight, MAP_TOP);
        spawn.setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 5.0, top, 0, 0)));
        final double first = top - ActorFixture.VIEW_HEIGHT / 2.0;
        play.view(0, 0.0, first);
        spawn.setWindow(0, 0.0, first + ActorFixture.VIEW_HEIGHT);
        play.step(1);
        assertTrue(spawn.isInitialized(1), "created in view");

        play.view(0, 0.0, FLIGHT_VIEW);
        spawn.setWindow(0, 0.0, FLIGHT_VIEW + ActorFixture.VIEW_HEIGHT);
        play.step(1);
        return !spawn.isInitialized(1);
    }

    /**
     * Walk a view right from x -30 m to 0 by 1 m a step, then left to -45 m, over records at 12 m above, at the
     * height of, and under the view, and one at -40 m.
     * 
     * @param flight {@code true} for the windows of world 6.
     * @return For each record, whether it was created.
     */
    private static List<Boolean> walk(boolean flight)
    {
        final ActorFixture play = new ActorFixture(target());
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setFlight(flight, MAP_TOP);
        spawn.setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 12.0, 30.0, 0, 0),
                                                  ActorFixture.placed(2, TARGET, 12.0, 5.0, 0, 0),
                                                  ActorFixture.placed(3, TARGET, 12.0, -20.0, 0, 0),
                                                  ActorFixture.placed(4, TARGET, -40.0, 5.0, 0, 0)));
        final boolean[] created = new boolean[4];
        for (int left = -30; left <= 0; left++)
        {
            stepView(play, left, created, flight);
        }
        for (int left = -1; left >= -45; left--)
        {
            stepView(play, left, created, flight);
        }
        final List<Boolean> result = new ArrayList<>();
        for (final boolean done : created)
        {
            result.add(Boolean.valueOf(done));
        }
        return result;
    }

    /**
     * Place the view and run a step, noting the records created; in the flight the records at 12 m are created at the
     * left -9 m, their x 1 m right of the view.
     * 
     * @param play The play.
     * @param left The left of the view, meters.
     * @param created The records created, completed.
     * @param flight {@code true} for the windows of world 6.
     */
    private static void stepView(ActorFixture play, int left, boolean[] created, boolean flight)
    {
        play.view(0, left, 0.0);
        play.step(1);
        for (int i = 0; i < created.length; i++)
        {
            if (!created[i] && play.getActors().getSpawn().isInitialized(i + 1))
            {
                created[i] = true;
                if (flight && i < 3)
                {
                    assertEquals(-9, left, "the record " + (i + 1) + " created off the view, on its right");
                }
            }
        }
    }

    /**
     * Test the reach of the parts of an actor: the area of its record widened by its reach plus 16 pixels, for its
     * creation and for its removal.
     */
    @Test
    void testReach()
    {
        final ActorKind plain = target();
        final ActorFactory base = plain.getFactory();
        final ActorKind reaching = new ActorKind(plain.getKey(),
                                                 plain.getFile(),
                                                 plain.getSheet(),
                                                 ActorFactory.of(base::create, (p, s) -> 2.0));
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(TARGET),
                                                                       plain,
                                                                       Integer.valueOf(TARGET + 1),
                                                                       reaching),
                                                                Map.of()));
        final Placed alone = new Placed(1, TARGET, TARGET, new PlacedArea(23.5, 4.0, 1.0, 1.0), 0, 0, 0, new int[0]);
        final Placed reached = new Placed(2, TARGET + 1, TARGET, new PlacedArea(23.5, 6.0, 1.0, 1.0), 0, 0, 0, new int[0]);
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setPlacement(ActorFixture.placement(alone, reached));
        play.step(1);
        assertFalse(spawn.isInitialized(1), "23.5 m: beyond the creation window of 21 m");
        assertTrue(spawn.isInitialized(2), "widened by 2 + 1 m");
        assertEquals(3.0, spawn.getWidening(reached), 1.0E-9);
        assertEquals(0.0, spawn.getWidening(alone), 1.0E-9);

        play.view(0, 23.5 + 1.0 + 4.0 + 2.5, 0.0);
        play.step(1);
        assertTrue(spawn.isInitialized(2), "still in its window of removal widened by 3 m");
        play.view(0, 23.5 + 1.0 + 4.0 + 3.5, 0.0);
        play.step(1);
        assertFalse(spawn.isInitialized(2));
    }

    /**
     * Test that a generator is refused by the area of its attached record alone (objects-common.md, "Type 13:
     * generator", point 5), not by its area widened by the reach of its parts: the swing at 23, 44 of 7_1, whose chain
     * hangs below its record, is created by its generator while its record is out of the view.
     */
    @Test
    void testGenerateIgnoresReach()
    {
        final ActorKind plain = target();
        final ActorFactory base = plain.getFactory();
        final ActorKind reaching = new ActorKind(plain.getKey(),
                                                 plain.getFile(),
                                                 plain.getSheet(),
                                                 ActorFactory.of(base::create, (p, s) -> 2.0));
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(TARGET),
                                                                       plain,
                                                                       Integer.valueOf(TARGET + 1),
                                                                       reaching),
                                                                Map.of()));
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setPlacement(ActorFixture.placement());
        play.step(1);
        final Placed outside = new Placed(2,
                                          TARGET + 1,
                                          TARGET,
                                          new PlacedArea(21.5, 6.0, 1.0, 1.0),
                                          0,
                                          0,
                                          Placed.GENERATED_ONLY,
                                          new int[0]);
        assertEquals(3.0, spawn.getWidening(outside), 1.0E-9, "widened into the view of 20 m");
        assertNotEquals(World.NO_OBJECT, spawn.generate(outside, false), "its own area is out of the view");
        final Placed inside = new Placed(3,
                                         TARGET + 1,
                                         TARGET,
                                         new PlacedArea(18.5, 6.0, 1.0, 1.0),
                                         0,
                                         0,
                                         Placed.GENERATED_ONLY,
                                         new int[0]);
        assertEquals(World.NO_OBJECT, spawn.generate(inside, false), "its own area is in the view");
        assertNotEquals(World.NO_OBJECT, spawn.generate(inside, true), "created even in view");
    }

    /**
     * Test the window of the original of a player: the area of a record against 336 x 224 pixels from its top left
     * corner plus a margin; without a window, the view.
     */
    @Test
    void testWindow()
    {
        final ActorFixture play = new ActorFixture(target());
        final ActorSpawn spawn = play.getActors().getSpawn();
        final Placed placed = ActorFixture.placed(1, TARGET, 30.0, 8.0, 0, 0);
        assertFalse(spawn.touchesWindow(placed, ActorSpawn.CREATION), "the view, 20 m wide");
        spawn.setWindow(0, 7.5, 14.0);
        assertFalse(spawn.touchesWindow(placed, ActorSpawn.CREATION));
        assertTrue(spawn.touchesWindow(placed, 1.0 + 0.5), "28.5 m + 1.5 m reaches 30 m");
        spawn.setWindow(0, 9.0, 14.0);
        assertTrue(spawn.touchesWindow(placed, ActorSpawn.CREATION));
        spawn.setWindow(0, 9.0, 6.0 - 1.0);
        assertFalse(spawn.touchesWindow(placed, 0.0), "the window above the record: 7 m to 8 m");
        assertTrue(spawn.touchesWindow(placed, 2.0));
        assertEquals(ActorSpawn.REMOVAL_SMALL,
                     ActorSpawn.getRemovalMargin(ActorFixture.placed(2, TARGET, 0.0, 1.0, Placed.SMALL_WINDOW, 0)),
                     1.0E-9);
    }

    /**
     * Test that the objects of a level have no limit of 32 (requirement P8).
     */
    @Test
    void testNoLimit()
    {
        final Placed[] records = new Placed[100];
        for (int i = 0; i < records.length; i++)
        {
            records[i] = ActorFixture.placed(i + 1, TARGET, i % 20, 1.0 + i / 20, 0, 0);
        }
        final ActorFixture play = new ActorFixture(target());
        play.getActors().getSpawn().setPlacement(ActorFixture.placement(records));
        play.step(1);

        assertEquals(100, play.count(TARGET));
    }

    /**
     * Test the removal windows: 64 pixels, 176 with the small window flag, 640 with the large one; a removed record is
     * created again when it comes back to the edge of the view.
     */
    @Test
    void testRemovalWindows()
    {
        final ActorFixture play = new ActorFixture(target());
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 19.0, 5.0, 0, 0),
                                                 ActorFixture.placed(2, TARGET, 19.0, 7.0, Placed.SMALL_WINDOW, 0),
                                                 ActorFixture.placed(3, TARGET, 19.0, 9.0, Placed.LARGE_WINDOW, 0)));
        play.step(1);
        final ActorSpawn spawn = play.getActors().getSpawn();
        assertEquals(3, play.count(TARGET));

        play.view(0, 19.0 - 20.0 - 4.0, 0.0);
        play.step(1);
        assertEquals(3, play.count(TARGET));
        play.view(0, 19.0 - 20.0 - 4.5, 0.0);
        play.step(1);
        assertFalse(spawn.isInitialized(1));
        assertTrue(spawn.isInitialized(2));

        play.view(0, 19.0 - 20.0 - 11.5, 0.0);
        play.step(1);
        assertFalse(spawn.isInitialized(2));
        assertTrue(spawn.isInitialized(3));

        play.view(0, 19.0 - 20.0 - 40.5, 0.0);
        play.step(1);
        assertFalse(spawn.isInitialized(3));
        assertEquals(0, play.count(TARGET));

        play.view(0, 19.0 - 20.0 - 0.5, 0.0);
        play.step(1);
        assertTrue(spawn.isInitialized(1), "at the edge of the view");
        assertEquals(3, play.count(TARGET));
    }

    /**
     * Test the views of two players: a record near the view of the second player only is created.
     */
    @Test
    void testTwoViews()
    {
        final ActorFixture play = new ActorFixture(2, ActorFixture.set(target()));
        play.view(1, 100.0, 0.0);
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 110.0, 5.0, 0, 0),
                                                 ActorFixture.placed(2, TARGET, 60.0, 5.0, 0, 0)));
        play.step(1);

        assertTrue(play.getActors().getSpawn().isInitialized(1));
        assertFalse(play.getActors().getSpawn().isInitialized(2));
    }

    /**
     * Test the attached records: created with the first, whatever their place.
     */
    @Test
    void testAttached()
    {
        final ActorFixture play = new ActorFixture(target());
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 5.0, 5.0, 0, 2),
                                                 ActorFixture.placed(2, TARGET, 30.0, 5.0, 0, 3),
                                                 ActorFixture.placed(3, TARGET, 31.0, 5.0, Placed.GENERATED_ONLY, 0)));
        play.step(1);

        final ActorSpawn spawn = play.getActors().getSpawn();
        assertTrue(spawn.isInitialized(2));
        assertFalse(spawn.isInitialized(3));
        assertNotEquals(World.NO_OBJECT, spawn.getObject(2));
    }

    /**
     * Test the restart after a death: the objects alive start again, the dead stay dead.
     */
    @Test
    void testRestart()
    {
        final ActorFixture play = new ActorFixture(target());
        final ActorSpawn spawn = play.getActors().getSpawn();
        spawn.setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 5.0, 5.0, 0, 0),
                                                  ActorFixture.placed(2, TARGET, 7.0, 5.0, 0, 0)));
        play.step(1);
        play.getActors().erase(spawn.getObject(1));
        play.step(1);
        assertEquals(1, play.count(TARGET));

        final long before = spawn.getObject(2);
        spawn.restart(false);
        play.step(1);
        assertEquals(1, play.count(TARGET));
        assertNotEquals(before, spawn.getObject(2));
        assertTrue(spawn.isInitialized(1));
        assertEquals(World.NO_OBJECT, spawn.getObject(1));

        spawn.restart(true);
        play.step(2);
        assertEquals(2, play.count(TARGET));
    }

    /**
     * Test that the same seed gives the same game with one and with two players, the second player far away.
     */
    @Test
    void testSameGame()
    {
        assertEquals(play(1), play(2));
    }

    /**
     * Play the objects drawn at random.
     * 
     * @param players The number of players.
     * @return The places of the objects at each step.
     */
    private static List<String> play(int players)
    {
        final ActorFixture play = new ActorFixture(players,
                                                   ActorFixture.set(ActorFixture.kind(DEBRIS, null, "star 2 2 loop"),
                                                                    ActorFixture.kind(EATER,
                                                                                      null,
                                                                                      "star 1 1 loop",
                                                                                      "move 4 2 once")));
        if (players > 1)
        {
            play.view(1, 500.0, 0.0);
        }
        final Placed[] records = new Placed[20];
        for (int i = 0; i < records.length; i++)
        {
            records[i] = ActorFixture.placed(i + 1, i % 2 == 0 ? DEBRIS : EATER, i, 8.0, 0, 0, i % 3);
        }
        play.getActors().getSpawn().setPlacement(ActorFixture.placement(records));
        final List<String> places = new ArrayList<>();
        final Simulation simulation = play.getSimulation();
        for (int step = 0; step < 400; step++)
        {
            play.step(1);
            final StringBuilder line = new StringBuilder();
            for (int i = 0; i < play.getActors().getCount(); i++)
            {
                final long id = play.getActors().getOrdered(i);
                if (simulation.getWorld().isAlive(id))
                {
                    line.append(play.getActors().get(id).getType())
                        .append(' ')
                        .append(simulation.getTransformables().get(id).getY())
                        .append(' ')
                        .append(play.getActors().get(id).getAnimation().getName())
                        .append(';');
                }
            }
            places.add(line.toString());
        }
        return places;
    }

    /**
     * Test the window of the logic apart from the view (docs/remake/views.md, "Decisions", 1): a record out of the view
     * but within 16 pixels of the window is created, an actor in the window is heard, an actor in the view but far from
     * the window is removed: the spawn never reads the view drawn.
     */
    @Test
    void testLogicWindow()
    {
        final ActorFixture play = new ActorFixture(target());
        play.view(0, 0.0, 0.0);
        play.window(0, 0.0, 0.0, 426, 240);
        play.getActors()
            .getSpawn()
            .setPlacement(ActorFixture.placement(ActorFixture.placed(1, TARGET, 5.0, 5.0, 0, 0),
                                                 ActorFixture.placed(2, TARGET, 26.0, 5.0, 0, 0),
                                                 ActorFixture.placed(3, TARGET, 28.0, 5.0, 0, 0)));
        play.step(1);
        final ActorSpawn spawn = play.getActors().getSpawn();
        assertTrue(spawn.isInitialized(2), "26 m: out of the view of 20 m, inside the window of 26.6 m");
        assertFalse(spawn.isInitialized(3), "28 m: beyond the creation window of 27.6 m");
        play.step(1);
        assertTrue(play.getActors().get(spawn.getObject(2)).isVisible(), "heard: in the window, out of the view");

        play.window(0, 60.0, 0.0, 426, 240);
        play.step(1);
        assertFalse(play.getSimulation().getWorld().isAlive(spawn.getObject(1)), "in the view, far from the window");
        assertEquals(World.NO_OBJECT, spawn.getObject(1));
    }
}
