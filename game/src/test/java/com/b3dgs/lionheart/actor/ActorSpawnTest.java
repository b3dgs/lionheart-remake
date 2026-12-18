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
     * created again when it comes back to the edge of the view, never in its middle.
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

        play.view(0, 0.0, 0.0);
        play.step(1);
        assertFalse(spawn.isInitialized(1), "never created in the middle of the view");
        play.view(0, 19.0 - 20.0 - 0.5, 0.0);
        play.step(1);
        assertTrue(spawn.isInitialized(1));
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
}
