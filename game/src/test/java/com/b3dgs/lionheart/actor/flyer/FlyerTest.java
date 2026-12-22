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
package com.b3dgs.lionheart.actor.flyer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.part.PartRegistry;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the flyers (docs/reference/specs/objects-swamp-tower.md, "Type 23: straight flyer", "Type 26: flying
 * shell").
 */
final class FlyerTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Height of the level of the tests, meters. */
    private static final double HEIGHT = 20.0;
    /** Animations of a flyer. */
    private static final String[] FLYER =
    {
        "move 2 2 loop", "move-2 2 2 loop", "jump 1 1 once"
    };

    /**
     * Put an actor created by a test in the world at once, as the end of a step does.
     * 
     * @param play The play.
     * @param id The actor.
     * @return The actor.
     */
    private static long flush(ActorFixture play, long id)
    {
        play.getSimulation().getWorld().flush();
        return id;
    }
    /**
     * Test the speeds of a line ("Type 23: straight flyer", initialisation): {@code -(((d * speed * 16) / n) << 8)}
     * with {@code n} the whole root of the length.
     */
    @Test
    void testLine()
    {
        assertEquals(5, Line.root(25));
        assertEquals(4, Line.root(24));
        assertEquals(0, Line.root(0));
        assertEquals(-(153 << 8), Line.getSpeed(3, 16, 5));
        assertEquals(204 << 8, Line.getSpeed(-4, 16, 5));
        assertEquals(-131_072, Line.getSpeed(128, 32, 128), "2 pixels per step to the right");
    }

    /**
     * Test the straight flyer going back and forth ("Type 23: straight flyer", point 3): towards its target, part 0 to
     * the right; once past it, both speeds negated, part 1; back past its start, it turns again.
     */
    @Test
    void testStraightFlyerBackAndForth()
    {
        final ActorKind kind = ActorFixture.kind(FlyerRegistry.STRAIGHT_FLYER, 32, 32, 0, null, FLYER);
        final ActorFixture play = new ActorFixture(kind);
        LevelHeight.get(play.getActors()).set(HEIGHT);
        final long id = flush(play, play.create(kind, 2.0, 10.0, 10, 10, 32, 0));
        final StraightFlyer flyer = play.behaviour(id, StraightFlyer.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(-131_072, flyer.getSpeedX());
        assertEquals(0, flyer.getSpeedY());
        assertTrue(actor.getAnimation().is(Chunks.MOVE));
        assertEquals(0, actor.getAnimation().getPart());

        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(10);
        assertEquals(2.0 + Scale.toMeters(20.0), transformable.getX(), EPSILON);
        play.step(55);
        assertEquals(-131_072, flyer.getSpeedX(), "at x 162, it turns in the next step");
        play.step(1);
        assertEquals(131_072, flyer.getSpeedX(), "past x 160");
        assertEquals(1, actor.getAnimation().getPart());
        assertEquals(10.0, transformable.getX(), EPSILON, "the new speed is used at once");
        play.step(70);
        assertEquals(-131_072, flyer.getSpeedX(), "back past its start");
        assertEquals(10.0, transformable.getY(), EPSILON);
    }

    /**
     * Test the straight flyer that waits for the hero ("Type 23: straight flyer", points 2 and 4): it bobs by
     * {@code w[wave >> 2]} while it waits, starts when half of the distances is within parameter 4, and flies on
     * without turning.
     */
    @Test
    void testStraightFlyerWaits()
    {
        final ActorKind kind = ActorFixture.kind(FlyerRegistry.STRAIGHT_FLYER, 32, 32, 0, null, FLYER);
        final ActorFixture play = new ActorFixture(kind);
        LevelHeight.get(play.getActors()).set(HEIGHT);
        final long id = flush(play, play.create(kind, 10.0, 10.0, 0, 10, 16, 64));
        final StraightFlyer flyer = play.behaviour(id, StraightFlyer.class);
        final Actor actor = play.getActors().get(id);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(1, actor.getAnimation().getPart(), "to the left");
        play.step(8);
        assertEquals(10.0, transformable.getX(), EPSILON);
        assertEquals(-Scale.toMeters(StraightFlyer.WAVE[2]), actor.getOffsetY(), EPSILON);
        assertFalse(flyer.isStarted());

        play.hero(0, 20.0, 10.0);
        play.step(1);
        assertFalse(flyer.isStarted(), "144 pixels: half is 72");
        play.hero(0, 19.0, 10.0);
        play.step(1);
        assertTrue(flyer.isStarted(), "128 pixels: half is 64");
        play.step(179);
        assertEquals(-Scale.toMeters(20.0), transformable.getX(), EPSILON, "past its target, it never turns");
    }

    /**
     * Test that any hit makes the straight flyer fall, then explode on the ground ("Type 23", point 1, mode -2).
     */
    @Test
    void testStraightFlyerFalls()
    {
        final ActorKind kind = ActorFixture.kind(FlyerRegistry.STRAIGHT_FLYER, 32, 32, 0, null, FLYER);
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        LevelHeight.get(play.getActors()).set(HEIGHT);
        final long id = flush(play, play.create(kind, 2.0, 6.0, 10, 14, 32, 0));
        final Actor actor = play.getActors().get(id);
        actor.setHitPoints(1);
        play.step(1);
        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(200);
        assertEquals(0, play.count(FlyerRegistry.STRAIGHT_FLYER));
    }

    /**
     * Test the flying shell ("Type 26: flying shell"): its shell is created in its first step and placed at its
     * position + 8, - 5 with the offsets; a hit stuns it: harmless, walkable, still, the shell on part 1; 40 steps
     * before the end it can be hit and the shell goes to part 2; at the end it hurts and flies again.
     */
    @Test
    void testShuttleFlyer()
    {
        final ActorKind kind = ActorFixture.kind(FlyerRegistry.SHUTTLE_FLYER, 32, 29, 0, "{\"shellEnemy\": 34}", FLYER);
        final ActorKind shellKind = ActorFixture.kind(PartRegistry.PASSIVE_PART,
                                                      16,
                                                      10,
                                                      0,
                                                      null,
                                                      "move 1 1 once",
                                                      "move-2 1 1 once",
                                                      "move-3 1 1 once");
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(26),
                                                                       kind,
                                                                       Integer.valueOf(34),
                                                                       shellKind),
                                                                Map.of()));
        LevelHeight.get(play.getActors()).set(HEIGHT);
        final long id = flush(play, play.create(kind, 2.0, 10.0, 20, 10, 16, 100));
        final ShuttleFlyer flyer = play.behaviour(id, ShuttleFlyer.class);
        final Actor actor = play.getActors().get(id);
        play.step(1);
        final long shell = flyer.getShell();
        assertNotEquals(World.NO_OBJECT, shell);
        assertEquals(shell, actor.getChainNext());
        assertEquals(Actor.CHAIN, play.getActors().get(shell).getBits(), "its bit in the step of its creation");
        assertEquals(0, play.getActors().get(shell).getAnimation().getPart());
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        final Transformable place = play.getSimulation().getTransformables().get(shell);
        play.step(3);
        assertEquals(transformable.getX() + actor.getOffsetX() + Scale.toMeters(8.0), place.getX(), EPSILON);
        assertEquals(transformable.getY() + actor.getOffsetY() + Scale.toMeters(5.0), place.getY(), EPSILON);

        assertTrue(actor.strike(1, Actor.RIGHT));
        play.step(1);
        assertEquals(99, flyer.getPause());
        assertEquals(Actor.CHECKING | Actor.WALKABLE, actor.getBits());
        assertEquals(1, play.getActors().get(shell).getAnimation().getPart());
        final double stopped = transformable.getX();
        play.step(60);
        assertEquals(stopped, transformable.getX(), EPSILON);
        assertEquals(Actor.CHECKING | Actor.WALKABLE | Actor.HITABLE, actor.getBits());
        assertEquals(2, play.getActors().get(shell).getAnimation().getPart());
        play.step(39);
        assertEquals(0, flyer.getPause());
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
        assertTrue(transformable.getX() > stopped, "it flies again");
    }
}
