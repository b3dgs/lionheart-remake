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
package com.b3dgs.lionheart.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.brood.BroodRegistry;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;

/**
 * Test {@link Waves}: the objects of each wave at its step, the places of each type, the end.
 */
final class WavesTest
{
    /** Type of an enemy that stays: an egg over its ground. */
    private static final int EGG = BroodRegistry.EGG;
    /** Type of another enemy that stays: a passive part. */
    private static final int BOX = 25;
    /** Type of a pickup. */
    private static final int POTION = PickupRegistry.SMALL_POTION;
    /** Most enemies of a type. */
    private static final int MOST = 2;
    /** Step of the end. */
    private static final int END = 20;

    /** The play. */
    private final ActorFixture play = new ActorFixture(ActorFixture.kind(EGG, null, "move 1 1 once"),
                                                       ActorFixture.kind(BOX, null, "move 1 1 once"),
                                                       ActorFixture.kind(POTION, null, "star 1 1 loop"));

    /**
     * Create an object of a wave.
     * 
     * @param record Its number.
     * @param type Its type, the number of its kind.
     * @return The object.
     */
    private static Placed at(int record, int type)
    {
        return ActorFixture.placed(record, type, record, 8.0, 0, 0);
    }

    /**
     * Start waves in the play.
     * 
     * @param waves The waves.
     * @return The system.
     */
    private Waves start(Wave... waves)
    {
        final Waves system = new Waves(new WaveFile(END, MOST, List.of(waves)), play.getActors());
        play.getActors().getSpawn().setWholeLevel(20.0, 13.0);
        play.getSimulation().getWorld().addSystem(system, Waves.SLOT);
        return system;
    }

    /**
     * Find the first live object of a type.
     * 
     * @param type The type.
     * @return The object, -1 for none.
     */
    private long find(int type)
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getActors().exists(id) && play.getActors().get(id).getType() == type)
            {
                return id;
            }
        }
        return -1L;
    }

    /**
     * Test the steps of the waves: nothing before, both waves of a same step together, in sight.
     */
    @Test
    void testSteps()
    {
        final Waves waves = start(new Wave(3, List.of(at(1, POTION))),
                                  new Wave(5, List.of(at(2, POTION))),
                                  new Wave(5, List.of(at(3, POTION))));
        play.step(2);
        assertEquals(0, play.count(POTION));
        play.step(2);
        assertEquals(1, play.count(POTION));
        play.step(2);
        assertEquals(3, play.count(POTION));
        assertEquals(6, waves.getSteps());
    }

    /**
     * Test the places: an enemy waits while its type has no place, one of another type and a pickup come, and the first
     * that waits comes once one is gone.
     */
    @Test
    void testPlaces()
    {
        final Waves waves = start(new Wave(1, List.of(at(1, BOX), at(2, BOX), at(3, BOX), at(4, BOX))),
                                  new Wave(2, List.of(at(5, EGG), at(6, POTION), at(7, POTION), at(8, POTION))));
        play.step(4);
        assertEquals(MOST, play.count(BOX));
        assertEquals(1, play.count(EGG));
        assertEquals(3, play.count(POTION));
        assertEquals(2, waves.getWaiting());

        play.getActors().erase(find(BOX));
        play.step(3);
        assertEquals(MOST, play.count(BOX));
        assertEquals(1, waves.getWaiting());
    }

    /**
     * Test the end: the steps stop, what waits does not come any more.
     */
    @Test
    void testEnd()
    {
        final Waves waves = start(new Wave(1, List.of(at(1, BOX), at(2, BOX), at(3, BOX))));
        play.step(END - 1);
        assertFalse(waves.isOver());
        assertEquals(1, waves.getWaiting());
        play.step(1);
        assertTrue(waves.isOver());
        assertEquals(0, waves.getWaiting());
        play.getActors().erase(find(BOX));
        play.step(3);
        assertEquals(1, play.count(BOX));
        assertEquals(END, waves.getSteps());
    }
}
