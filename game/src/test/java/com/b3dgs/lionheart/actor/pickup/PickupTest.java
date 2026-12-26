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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.EffectService;
import com.b3dgs.lionheart.sound.SoundBank;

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
     * Test the sound heard when a crystal is taken in 1-1: the effect 0 of 1_x, the instrument {@code fx7} rendered
     * (objects-common.md "Type 5: crystal"; audio.md "Which instrument").
     */
    @Test
    void testTakenHeard()
    {
        final ActorKind crystal = ActorFixture.kind(PickupRegistry.CRYSTAL, null, "star 4 2 loop");
        final ActorKind stars = ActorFixture.kind(11, null, "star 4 2 once");
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(PickupRegistry.CRYSTAL), crystal),
                                                                Map.of(ActorSet.CRYSTAL_STARS, stars)));
        final List<String> heard = new ArrayList<>();
        final EffectService sounds = new EffectService(SoundBank.load(Game.createResources()),
                                                       (effect, notes, x, y) -> heard.add(effect.file().path()));
        sounds.setModule("1-x");
        play.getSimulation().getEvents().addListener(sounds);
        play.create(crystal, 5.0, 8.0);
        play.step(2);
        play.hero(0, 5.5, 7.0);
        for (int step = 0; step < 2; step++)
        {
            play.step(1);
            sounds.step();
        }

        assertEquals(List.of("sounds/1-e/synthetic-note-80.wav"), heard);
    }

    /**
     * Test that the effect of every pickup but the amulet has a sound in every module of the game. In world 7 the
     * potions have none: the original gives their effects 3 and 4 no instrument there (audio.md "Which instrument").
     */
    @Test
    void testSoundsInEveryModule()
    {
        final SoundBank bank = SoundBank.load(Game.createResources());
        final int[] types =
        {
            PickupRegistry.CRYSTAL,
            PickupRegistry.SMALL_POTION,
            PickupRegistry.BIG_POTION,
            PickupRegistry.EXTRA_LIFE,
            PickupRegistry.SWORD
        };
        for (final String module : List.of("1-x", "2-x", "3-x", "4-x", "5-x", "6-x", "7-x", "8-x", "1-e", "6-e"))
        {
            for (final int type : types)
            {
                final int sound = Pickup.getSound(type);
                final boolean potion = sound != Pickup.SOUND_PICKUP;
                if (!"7-x".equals(module) || !potion)
                {
                    assertTrue(bank.get(module, sound).isAudible(), module + " " + type);
                }
            }
        }
    }

    /**
     * Test a potion that falls, from 0.125 pixel per step: it stays on the first ground, its picture on it, and is taken
     * there; a potion without the flag does not move.
     */
    @Test
    void testFalls()
    {
        final ActorKind potion = ActorFixture.kind(PickupRegistry.SMALL_POTION, null, "star 1 1 loop");
        final ActorFixture play = new ActorFixture(potion);
        play.solid(0.0, 0.0, 20.0, 2.0);
        final Placed placed = Placed.at(PickupRegistry.SMALL_POTION, 5.0, 9.0, Pickup.FALLS);
        final long id = play.getActors().create(potion, placed, 5.0, 9.0, 0, false);
        final long still = play.create(potion, 10.0, 9.0);
        play.step(2);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(9.0 - Scale.toMeters(0.125), place.getY(), 1.0E-6);
        int steps = 2;
        while (place.getY() > 3.0 && steps < 200)
        {
            final double before = place.getY();
            play.step(1);
            assertTrue(before - place.getY() <= Scale.toMeters(6.0) + 1.0E-6);
            steps++;
        }
        play.step(20);
        assertEquals(3.0, place.getY(), 1.0E-6, "its picture of 1 m on the ground");
        assertEquals(9.0, play.getActors().getTransformable(still).getY(), 1.0E-6);

        play.hero(0, 5.5, 2.0);
        play.step(2);
        assertTrue(play.takeEvents().contains(EventKind.PICKUP + " " + PickupRegistry.SMALL_POTION + " 0"));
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
