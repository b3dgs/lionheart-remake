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
package com.b3dgs.lionheart.actor.drifter;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the drifters (docs/reference/specs/objects-swamp-tower.md, "Type 55: burning stone";
 * objects-castle-flight.md, "59 MovingStone", "61 SecretGhost").
 */
final class DrifterTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Make a play of one kind, its enemy index its type.
     *
     * @param kind The kind.
     * @return The play.
     */
    private static ActorFixture play(ActorKind kind)
    {
        return new ActorFixture(1, new ActorSet(Map.of(Integer.valueOf(kind.getType()), kind), Map.of()));
    }

    /**
     * Create a placed actor, alive at once.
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
     * Make the kind of a burning stone: a picture, then 16 of 2 steps.
     *
     * @return The kind.
     */
    private static ActorKind burning()
    {
        return ActorFixture.kind(DrifterRegistry.BURNING_PLATFORM,
                                 16,
                                 16,
                                 17,
                                 "{\"burnSound\": 40}",
                                 "move 1 1 once",
                                 "move-2 16 2 once");
    }

    /**
     * Burn a stone stood on once, the hero kept on it until it lets him fall.
     *
     * @param play The play.
     * @param id The stone.
     * @return The steps from the touch to the end of the burn.
     */
    private static int burn(ActorFixture play, long id)
    {
        final BurningPlatform platform = play.behaviour(id, BurningPlatform.class);
        int steps = 0;
        while (!platform.isTouched() && steps < 10)
        {
            play.hero(0, 5.5, play.getActors().getTop(id));
            play.step(1);
            steps++;
        }
        assertTrue(platform.isTouched());
        play.hero(0, 30.0, 2.0);
        steps = 0;
        while (!platform.isBurnt() && steps < 100)
        {
            play.step(1);
            steps++;
        }
        return steps;
    }

    /**
     * Test the burning stone ("Type 55"): touched once, it waits parameter 1 steps, plays sound 40, then burns its
     * animation of 32 steps, a quarter of a pixel lower each step; at -20 the hero falls through it.
     */
    @Test
    void testBurningPlatform()
    {
        final ActorKind kind = burning();
        final ActorFixture play = play(kind);
        final long id = place(play, kind, 5.0, 8.0, 5);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.WALKABLE, actor.getBits());
        play.step(20);
        assertFalse(play.behaviour(id, BurningPlatform.class).isTouched(), "nobody on it");
        assertEquals(8.0, play.getActors().getTransformable(id).getY(), EPSILON);
        assertEquals(5 + 32, burn(play, id), "the delay, then the 16 pictures of 2 steps");
        assertFalse(actor.has(Actor.WALKABLE), "the hero fell through it");
        assertEquals(8.0 - Scale.toMeters(32 / 4.0), play.getActors().getTransformable(id).getY(), EPSILON);
        assertEquals(1, play.countEvents(EventKind.SOUND, 40));
        play.step(10);
        assertEquals(8.0 - Scale.toMeters(32 / 4.0), play.getActors().getTransformable(id).getY(), EPSILON);
    }

    /**
     * Test the sink of the burning stone by whole pixels ("Type 55": a quarter of a pixel each step; its box and its
     * picture are at the whole pixel of its position, objects.md, "Objects on the ground"): after {@code n} steps of
     * the burn it is {@code n / 4} whole pixels lower, so the next stone of a row stays at the line of the hero who
     * runs from a stone that burns (regression of the owner play of 4-1: he fell through the next stone).
     */
    @Test
    void testBurningPlatformSinksByWholePixels()
    {
        final ActorKind kind = burning();
        final ActorFixture play = play(kind);
        final long id = place(play, kind, 5.0, 8.0, 5);
        final BurningPlatform platform = play.behaviour(id, BurningPlatform.class);
        while (!platform.isTouched())
        {
            play.hero(0, 5.5, play.getActors().getTop(id));
            play.step(1);
        }
        play.hero(0, 30.0, 2.0);
        while (platform.getTimer() >= 0)
        {
            play.step(1);
        }
        while (!platform.isBurnt())
        {
            final int steps = -platform.getTimer();
            assertEquals(8.0 - Scale.toMeters(steps / 4), play.getActors().getTransformable(id).getY(), EPSILON);
            play.step(1);
        }
    }

    /**
     * Test the burning stone in the boss part: silent ({@code moon} cleared).
     */
    @Test
    void testBurningPlatformSilentInBossPart()
    {
        final ActorKind kind = burning();
        final ActorFixture play = play(kind);
        BossPart.get(play.getActors()).start(play.getActors().getSet(), 320);
        final long id = place(play, kind, 5.0, 8.0, 5);
        burn(play, id);
        assertEquals(0, play.countEvents(EventKind.SOUND, 40));
    }

    /**
     * Test the moving stone on the ground ("59"): a stroke pushes it away from the hero by 4 pixels per step, braked
     * by an eighth each step: 3.5 pixels the first step, about 28 in all; hits are ignored for 15 steps.
     */
    @Test
    void testFloatingStoneOnGround()
    {
        final ActorKind kind = ActorFixture.kind(DrifterRegistry.FLOATING_STONE, 32, 32, 32, null, "move 1 1 once");
        final ActorFixture play = play(kind);
        play.solid(0.0, 0.0, 60.0, 5.0);
        final long id = place(play, kind, 10.0, 7.0, 0);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE, actor.getBits());
        play.hero(0, 3.0, 5.0);
        play.step(2);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(7.0, place.getY(), EPSILON, "on the ground");
        assertTrue(actor.strike(10, Actor.RIGHT));
        play.step(1);
        assertEquals(10.0 + Scale.toMeters(3.5), place.getX(), EPSILON, "away from the hero, already braked");
        actor.strike(10, Actor.LEFT);
        play.step(120);
        assertEquals(28.0, Scale.toPixels(place.getX() - 10.0), 0.5, "about 28 pixels");
        assertEquals(0, play.behaviour(id, FloatingStone.class).getSpeedX());
        assertEquals(7.0, place.getY(), EPSILON);
    }

    /**
     * Test the moving stone on the lava: put 8 pixels over the line, it sinks by 6 pixels in 24 steps under the hero
     * (seen from the step after he lands on it) and rises in 12.
     */
    @Test
    void testFloatingStoneOnLava()
    {
        final ActorKind kind = ActorFixture.kind(DrifterRegistry.FLOATING_STONE, 32, 32, 32, null, "move 1 1 once");
        final ActorFixture play = play(kind);
        WaterLine.get(play.getActors()).set(4.0);
        final long id = place(play, kind, 10.0, 6.0, 0);
        final FloatingStone stone = play.behaviour(id, FloatingStone.class);
        play.step(60);
        assertTrue(stone.isFloating());
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(-64 - 8, (int) Math.floor(-Scale.toPixels(place.getY())), "its whole line 8 pixels over the lava");
        for (int i = 0; i < 1 + 24; i++)
        {
            play.hero(0, 11.0, play.getActors().getTop(id));
            play.step(1);
        }
        assertEquals(-Scale.toMeters(6.0), play.getActors().get(id).getOffsetY(), EPSILON, "6 pixels lower");
        play.hero(0, 30.0, 2.0);
        play.step(1 + 11);
        assertEquals(8, stone.getBob());
        play.step(1);
        assertEquals(0, stone.getBob(), "up again in 12 steps");
    }

    /**
     * Test the aim of the ghost (objects-castle-flight.md, "Aimed speed"): components {@code (delta x speed x 16) / d} in 1/256 pixel.
     */
    @Test
    void testAim()
    {
        assertArrayEquals(new int[]
        {
            307, 409, 50
        }, Charger.aim(30, 40, 32));
        assertArrayEquals(new int[]
        {
            0, 0, 0
        }, Charger.aim(0, 0, 32));
    }

    /**
     * Test the ghost ("61"): it waits parameter 1 + 1 steps wobbling, aims 40 pixels over the hero and flies
     * {@code ((d + p3) x 16) / p2} + 1 steps, then waits again; a hit throws it 8 pixels per step away from the hero for
     * 41 steps; its 50 hit points.
     */
    @Test
    void testCharger()
    {
        final ActorKind kind = ActorFixture.kind(DrifterRegistry.CHARGER, 32, 29, 60, null, "move 13 1 loop");
        final ActorFixture play = play(kind);
        final long id = place(play, kind, 10.0, 10.0, 50, 32, 20);
        final Actor actor = play.getActors().get(id);
        final Charger charger = play.behaviour(id, Charger.class);
        assertEquals(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE, actor.getBits());
        assertEquals(50, actor.getHitPoints());
        play.hero(0, 4.0, 6.0);
        play.step(5);
        assertEquals(-Scale.toMeters(Charger.WOBBLE[5 / 4]), actor.getOffsetY(), EPSILON, "the wobble");
        play.step(45);
        assertEquals(Charger.WAITING, charger.getMode());
        play.step(1);
        assertEquals(Charger.FLY, charger.getMode(), "after parameter 1 + 1 steps");
        final int dx = (64 - 16) - 160;
        final int dy = -96 - 40 + 160;
        final int[] aimed = Charger.aim(dx, dy, 32);
        assertEquals(aimed[0], charger.getSpeedX());
        assertEquals(aimed[1], charger.getSpeedY());
        final int flight = (aimed[2] + 20) * 16 / 32;
        assertEquals(flight, charger.getCounter());
        final Transformable place = play.getActors().getTransformable(id);
        play.step(flight + 1);
        assertEquals(Charger.WAITING, charger.getMode(), "it flies counter + 1 steps");
        assertEquals(10.0 + Scale.toMeters(aimed[0] * (flight + 1) / 256.0), place.getX(), 1.0E-3);

        play.hero(0, 1.0, 6.0);
        assertTrue(actor.strike(10, Actor.RIGHT));
        final double x = place.getX();
        play.step(1);
        assertEquals(Charger.HURT, charger.getMode());
        assertEquals(40, actor.getHitPoints());
        assertEquals(x + Scale.toMeters(8.0), place.getX(), EPSILON, "away from the hero");
        play.step(40);
        assertEquals(Charger.WAITING, charger.getMode(), "after 41 steps");
        for (int i = 0; i < 4; i++)
        {
            actor.strike(10, Actor.RIGHT);
            play.step(16);
        }
        assertFalse(play.getActors().exists(id), "it explodes without hit points");
    }
}
