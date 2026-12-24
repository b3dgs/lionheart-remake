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
package com.b3dgs.lionheart.actor.thrower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test the grenades of the deck of the metal dragon (docs/reference/specs/objects-castle-flight.md, "99
 * GranatenSchmeissa", "100 Granate").
 */
final class GrenadeTest
{
    /** Tolerance of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the grenades. */
    private static final int GRENADE_ENEMY = 14;
    /** Enemy index of the blasts. */
    private static final int BLAST_ENEMY = 15;

    /**
     * Make the kind of a grenade.
     *
     * @return The kind.
     */
    private static ActorKind grenade()
    {
        return ActorFixture.kind(ThrowerRegistry.GRENADE, 16, 8, 0, "{\"blastEnemy\": 15}", "move 1 1 once");
    }

    /**
     * Make a play of the deck.
     *
     * @param thrower The kind of the thrower.
     * @return The play.
     */
    private static ActorFixture play(ActorKind thrower)
    {
        return new ActorFixture(1,
                                new ActorSet(Map.of(Integer.valueOf(13),
                                                    thrower,
                                                    Integer.valueOf(GRENADE_ENEMY),
                                                    grenade(),
                                                    Integer.valueOf(BLAST_ENEMY),
                                                    ActorFixture.kind(ThrowerRegistry.BLAST,
                                                                      32,
                                                                      32,
                                                                      0,
                                                                      "{\"drift\": 4}",
                                                                      "move 8 4 once")),
                                            Map.of()));
    }

    /**
     * Create an actor, alive at once.
     *
     * @param play The play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param params The parameters.
     * @return The object.
     */
    private static long place(ActorFixture play, ActorKind kind, double x, double top, int... params)
    {
        final Placed placed = new Placed(3,
                                         kind.getType(),
                                         kind.getType(),
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         0,
                                         params);
        final long id = play.getActors().create(kind, placed, x, top, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Test the thrower: its counter of 100 starts a throw when the hero is more than 80 lines under it, the grenade
     * comes 36 steps later towards {@code heroY - 30}, then 50 steps before the next throw; a hero too high delays it.
     */
    @Test
    void testThrows()
    {
        final ActorKind kind = ActorFixture.kind(ThrowerRegistry.GRENADE_THROWER,
                                                 32,
                                                 36,
                                                 0,
                                                 "{\"grenadeEnemy\": 14}",
                                                 "move 16 3 once",
                                                 "jump 5 4 once");
        final ActorFixture play = play(kind);
        play.hero(0, 5.0, 0.0);
        final long id = place(play, kind, 10.0, 8.0);
        play.getActors().get(id).setHitPoints(100);
        final GrenadeThrower thrower = play.behaviour(id, GrenadeThrower.class);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, play.getActors().get(id).getBits());
        play.step(GrenadeThrower.COUNTER);
        assertEquals(0, thrower.getCounter(), "the throw begins");
        play.step(GrenadeThrower.THROW - 1);
        assertEquals(0, play.count(ThrowerRegistry.GRENADE));
        play.step(1);
        assertEquals(GrenadeThrower.PAUSE, thrower.getCounter());
        play.step(1);
        assertEquals(1, play.count(ThrowerRegistry.GRENADE), "36 steps after the start of the throw");

        play.hero(0, 5.0, 6.0);
        play.step(GrenadeThrower.PAUSE + 5);
        assertEquals(1, thrower.getCounter(), "the hero is not 80 lines under it: it tries again");
    }

    /**
     * Test the hits of the thrower: effect 7, a flash of 20 pictures without hit, it falls at 0 without contact, and
     * comes back with all its hit points once right of the screen ({@code screenX + 304 <= x}), the screen at the
     * right of the window of the logic (docs/remake/views.md, "Decisions", 3).
     */
    @Test
    void testHits()
    {
        final ActorKind kind = ActorFixture.kind(ThrowerRegistry.GRENADE_THROWER,
                                                 32,
                                                 36,
                                                 0,
                                                 "{\"grenadeEnemy\": 14}",
                                                 "move 16 3 once",
                                                 "jump 5 4 once");
        final ActorFixture play = play(kind);
        final long id = place(play, kind, 10.0, 8.0);
        final Actor actor = play.getActors().get(id);
        actor.setHitPoints(100);
        final GrenadeThrower thrower = play.behaviour(id, GrenadeThrower.class);
        actor.strike(60, Actor.RIGHT);
        play.step(1);
        play.takeEvents();
        play.step(1);
        assertEquals(40, actor.getHitPoints());
        assertFalse(actor.has(Actor.HITABLE), "no hit while it flashes");
        int steps = 0;
        while (!actor.has(Actor.HITABLE) && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertTrue(steps >= 37 && steps <= 40, "20 pictures of two steps");
        actor.strike(60, Actor.RIGHT);
        play.step(2);
        assertTrue(thrower.isFalling(), "0 or less: it falls");
        assertEquals(0, actor.getBits(), "no contact");
        assertEquals("jump", actor.getAnimation().getChunk());
        play.getActors().getGround().setScreenX(Scale.toMeters(160.0 - 304.0));
        play.getActors()
            .getGround()
            .setWindow(Scale.toMeters(160.0 - 304.0 + 20.0 - 78.0),
                       Scale.toMeters(160.0 - 304.0 + 20.0 - 78.0 + 426.0),
                       Scale.toMeters(20.0));
        play.step(1);
        assertTrue(thrower.isFalling(), "inside the window of the logic, 68 columns right of the original");
        play.getActors()
            .getGround()
            .setWindow(Scale.toMeters(160.0 - 304.0 - 68.0 + 20.0 - 78.0),
                       Scale.toMeters(160.0 - 304.0 - 68.0 + 20.0 - 78.0 + 426.0),
                       Scale.toMeters(20.0));
        play.step(1);
        assertFalse(thrower.isFalling(), "right of the window: it comes back");
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
    }

    /**
     * Test the grenade: 2 pixels by step down, 0.09375 more by step, 1 pixel to the left; at its height a blast at (x -
     * 6, y - 10) and the effect 12, always heard; it does not hurt.
     */
    @Test
    void testGrenade()
    {
        final ActorFixture play = play(grenade());
        final long id = place(play, grenade(), 5.0, 10.0, -100);
        assertEquals(0, play.getActors().get(id).getBits(), "it does not hurt");
        final Transformable place = play.getActors().getTransformable(id);
        final double x = place.getX();
        final double y = place.getY();
        play.step(1);
        assertEquals(-1.0, Scale.toPixels(place.getX() - x), EPSILON, "1 to the left");
        assertEquals(-2.09375, Scale.toPixels(place.getY() - y), EPSILON, "2.09375 down");
        int steps = 0;
        while (play.count(ThrowerRegistry.GRENADE) > 0 && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(1, play.countEvents(EventKind.SOUND, 12));
        play.step(1);
        assertEquals(1, play.count(ThrowerRegistry.BLAST), "a blast");
    }

    /**
     * Test the throw at the feet of the hero ("99 GranatenSchmeissa": {@code heroY - 80 > y} begins it, the grenade gets the
     * height {@code heroY - 30}): 80 pixels under the thrower it waits, 81 it throws, a grenade that explodes 51 pixels
     * under it.
     */
    @Test
    void testThrowsAtTheFeet()
    {
        for (final int under : new int[] { 80, 81 })
        {
            final ActorKind kind = ActorFixture.kind(ThrowerRegistry.GRENADE_THROWER,
                                                     32,
                                                     36,
                                                     0,
                                                     "{\"grenadeEnemy\": 14}",
                                                     "move 16 3 once",
                                                     "jump 5 4 once");
            final ActorFixture play = play(kind);
            play.hero(0, 5.0, 8.0 - Scale.toMeters(under));
            final long id = place(play, kind, 10.0, 8.0);
            play.getActors().get(id).setHitPoints(100);
            play.step(GrenadeThrower.COUNTER + GrenadeThrower.THROW + 1);
            final boolean thrown = play.count(ThrowerRegistry.GRENADE) > 0;
            assertEquals(under == 81, thrown, under + " pixels");
            if (thrown)
            {
                final int line = (int) Math.round(-Scale.toPixels(8.0)) + under - 30;
                assertEquals(line, grenadeLine(play), "heroY - 30");
            }
        }
    }

    /**
     * Get the height received by the grenade of a play, the parameter 1 of its record.
     *
     * @param play The play.
     * @return The line, pixels downwards.
     */
    private static int grenadeLine(ActorFixture play)
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getActors().exists(id) && play.getActors().get(id).getType() == ThrowerRegistry.GRENADE)
            {
                return play.getActors().get(id).getRecord().getParam(1);
            }
        }
        throw new IllegalStateException("no grenade");
    }
}
