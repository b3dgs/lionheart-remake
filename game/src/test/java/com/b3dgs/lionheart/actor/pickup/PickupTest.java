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
package com.b3dgs.lionheart.actor.pickup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Stock;

/**
 * Test of the pickups (objects-common.md, "Pickups"; requirements B6 and B7): taken by the hero who touches them,
 * whichever player, with their sound and their stars.
 */
final class PickupTest
{
    /**
     * Test a crystal taken by the hero of the second player: the event names him, the sound 0, the actor gone.
     */
    @Test
    void testTaken()
    {
        final ActorKind crystal = ActorFixture.kind(PickupRegistry.CRYSTAL, null, "star 4 2 loop");
        final ActorKind stars = ActorFixture.kind(11, null, "star 4 2 once");
        final ActorFixture play = new ActorFixture(2,
                                                   new ActorSet(Map.of(Integer.valueOf(PickupRegistry.CRYSTAL), crystal),
                                                                Map.of(ActorSet.CRYSTAL_STARS, stars)));
        final long id = play.create(crystal, 5.0, 8.0);
        play.step(2);
        play.takeEvents();

        play.hero(1, 5.5, 7.0);
        play.step(2);

        final List<String> events = play.takeEvents();
        assertTrue(events.contains(EventKind.PICKUP + " " + PickupRegistry.CRYSTAL + " 1"), events::toString);
        assertTrue(events.contains(EventKind.SOUND + " " + Pickup.SOUND_PICKUP + " -1"), events::toString);
        assertFalse(play.getSimulation().getWorld().isAlive(id) && !play.getActors().get(id).isErased());
        assertEquals(1, play.count(11), "the stars of a crystal");
        assertEquals(1, play.getSimulation().getStock(1).getCrystals(), "the stock of the second player");
        assertEquals(0, play.getSimulation().getStock(0).getCrystals(), "the stock of the first player");
    }

    /**
     * Test that a pickup out of reach stays.
     */
    @Test
    void testNotTaken()
    {
        final ActorKind potion = ActorFixture.kind(PickupRegistry.BIG_POTION, null, "star 1 1 loop");
        final ActorFixture play = new ActorFixture(potion);
        play.create(potion, 5.0, 8.0);
        play.hero(0, 7.0, 7.0);
        play.step(5);

        assertEquals(0, play.countEvents(EventKind.PICKUP, PickupRegistry.BIG_POTION));
        assertEquals(1, play.count(PickupRegistry.BIG_POTION));
    }

    /**
     * Test the sounds: 3 for the big potion, 4 for the small one, none for the amulet, 0 for the others.
     */
    @Test
    void testSounds()
    {
        assertEquals(3, Pickup.getSound(PickupRegistry.BIG_POTION));
        assertEquals(4, Pickup.getSound(PickupRegistry.SMALL_POTION));
        assertEquals(Pickup.NO_SOUND, Pickup.getSound(PickupRegistry.AMULET));
        assertEquals(0, Pickup.getSound(PickupRegistry.CRYSTAL));
        assertEquals(0, Pickup.getSound(PickupRegistry.SWORD));
        assertEquals(0, Pickup.getSound(PickupRegistry.EXTRA_LIFE));
    }

    /**
     * Test the crystals (requirement B6): 100 give a heart up to 8, then an extra life.
     */
    @Test
    void testCrystals()
    {
        final Stock stock = new Stock(7, 7, 3, 1);
        stock.setCrystals(98);
        PickupEffect.apply(stock, PickupRegistry.CRYSTAL, 0);
        assertEquals(99, stock.getCrystals());
        assertEquals(7, stock.getHearts());

        PickupEffect.apply(stock, PickupRegistry.CRYSTAL, 0);
        assertEquals(0, stock.getCrystals());
        assertEquals(8, stock.getHearts());
        assertEquals(3, stock.getLives());

        stock.setCrystals(99);
        PickupEffect.apply(stock, PickupRegistry.CRYSTAL, 0);
        assertEquals(0, stock.getCrystals());
        assertEquals(8, stock.getHearts());
        assertEquals(4, stock.getLives());
    }

    /**
     * Test the other pickups: the potions up to the hearts, the extra life, the sword never weaker (B7), the amulet.
     */
    @Test
    void testOthers()
    {
        final Stock stock = new Stock(5, 2, 3, 2);
        PickupEffect.apply(stock, PickupRegistry.SMALL_POTION, 0);
        assertEquals(3, stock.getHitPoints());
        PickupEffect.apply(stock, PickupRegistry.BIG_POTION, 0);
        assertEquals(5, stock.getHitPoints());
        PickupEffect.apply(stock, PickupRegistry.SMALL_POTION, 0);
        assertEquals(5, stock.getHitPoints());
        PickupEffect.apply(stock, PickupRegistry.EXTRA_LIFE, 0);
        assertEquals(4, stock.getLives());
        PickupEffect.apply(stock, PickupRegistry.SWORD, 1);
        assertEquals(2, stock.getSword());
        PickupEffect.apply(stock, PickupRegistry.SWORD, 3);
        assertEquals(3, stock.getSword());
        assertFalse(stock.hasAmulet());
        PickupEffect.apply(stock, PickupRegistry.AMULET, 0);
        assertTrue(stock.hasAmulet());
        assertThrows(IllegalArgumentException.class, () -> PickupEffect.apply(stock, 3, 0));
    }
}
