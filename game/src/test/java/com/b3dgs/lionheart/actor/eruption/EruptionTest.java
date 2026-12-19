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
package com.b3dgs.lionheart.actor.eruption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the eruptions (docs/reference/specs/objects-swamp-tower.md, "Type 48: fountain" to "Type 57: fire ball of
 * the arc"; requirement P9).
 */
final class EruptionTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Make a play with kinds by enemy index.
     *
     * @param kinds The kinds, their enemy index their type.
     * @return The play.
     */
    private static ActorFixture play(ActorKind... kinds)
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        for (final ActorKind kind : kinds)
        {
            enemies.put(Integer.valueOf(kind.getType()), kind);
        }
        return new ActorFixture(1, new ActorSet(enemies, Map.of()));
    }

    /**
     * Create a placed actor, alive at once.
     *
     * @param play The play.
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param flags The flags of its record.
     * @param params The parameters.
     * @return The object.
     */
    private static long place(ActorFixture play, ActorKind kind, double x, double top, int flags, int... params)
    {
        final Placed placed = new Placed(3,
                                         kind.getType(),
                                         kind.getType(),
                                         new PlacedArea(x, top - 1.0, 1.0, 1.0),
                                         0,
                                         0,
                                         flags,
                                         params);
        final long id = play.getActors().create(kind, placed, x, top, 0, false);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Find the actors alive of a type.
     *
     * @param play The play.
     * @param type The type.
     * @return The actors.
     */
    private static List<Long> find(ActorFixture play, int type)
    {
        final List<Long> found = new ArrayList<>();
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Make the kinds of a fountain, its piece and its stone.
     *
     * @return The kinds: fountain, piece, stone.
     */
    private static ActorKind[] fountainKinds()
    {
        return new ActorKind[]
        {
            ActorFixture.kind(EruptionRegistry.FOUNTAIN,
                              48,
                              32,
                              32,
                              "{\"pieceEnemy\": 49, \"stoneEnemy\": 50, \"riseSound\": 43, \"topSound\": 45}",
                              "move 8 1 loop"),
            ActorFixture.kind(EruptionRegistry.FOUNTAIN_PIECE, 32, 32, 60, null, "move 8 1 loop"),
            ActorFixture.kind(EruptionRegistry.FOUNTAIN_STONE, 32, 16, 16, null, "move 1 1 loop")
        };
    }

    /**
     * Test the fountain ("Type 48"): it hurts and is drawn above 20 pixels under it; it waits parameter 1 + 1 steps,
     * rises by parameter 4 with a piece at each 32 pixels, its top brought back to 32 x parameter 3; it waits parameter
     * 2 + 1 steps, falls and removes its pieces; the stone rests on the column once it fell back on it.
     */
    @Test
    void testFountain()
    {
        final ActorKind[] kinds = fountainKinds();
        final ActorFixture play = play(kinds);
        final long id = place(play, kinds[0], 5.0, 8.0, Fountain.BIT_STONE, 3, 120, 2, 4);
        final Actor actor = play.getActors().get(id);
        final Fountain fountain = play.behaviour(id, Fountain.class);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, actor.getBits());
        assertEquals(8.0 - Scale.toMeters(20.0), actor.getClip(), EPSILON);
        play.step(1);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(5.0 - Scale.toMeters(8.0), place.getX(), EPSILON, "x - 8 at its first step");
        final long stone = fountain.getStone();
        assertTrue(play.getActors().exists(stone));
        assertEquals(8.0 + 1.0, play.getActors().getTransformable(stone).getY(), EPSILON, "the stone at y - 16");
        play.step(3);
        assertEquals(Fountain.RISING, fountain.getMode(), "down parameter 1 + 1 steps");
        int steps = 0;
        while (fountain.getMode() == Fountain.RISING && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(18, steps, "4 pixels per step to 72, then brought back to 64");
        assertEquals(Fountain.UP, fountain.getMode());
        assertEquals(64, fountain.getHigh());
        assertEquals(Scale.toMeters(64.0), actor.getOffsetY(), EPSILON);
        final long[] pieces = fountain.getPieces();
        assertEquals(2, pieces.length);
        assertEquals(8.0 + Scale.toMeters(16.0 - 8.0), play.getActors().getTransformable(pieces[0]).getY(), EPSILON);
        assertEquals(8.0 + Scale.toMeters(48.0 - 8.0), play.getActors().getTransformable(pieces[1]).getY(), EPSILON);
        assertTrue(play.getActors().get(pieces[0]).has(Actor.DAMAGING));
        assertEquals(actor.getClip(), play.getActors().get(pieces[1]).getClip(), EPSILON);
        play.step(120);
        final FountainStone carried = play.behaviour(stone, FountainStone.class);
        assertFalse(carried.isFalling(), "back on the column");
        assertEquals(8.0 + Scale.toMeters(64.0 + 16.0), play.getActors().getTransformable(stone).getY(), EPSILON);
        steps = 0;
        while (fountain.getMode() != Fountain.DOWN && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(0, fountain.getHigh());
        assertEquals(0, fountain.getPieces().length, "the pieces removed");
        assertEquals(0, find(play, EruptionRegistry.FOUNTAIN_PIECE).size());
    }

    /**
     * Test the fountain that waits for the hero on its stone (bit 1): it rises only once he stands on it.
     */
    @Test
    void testFountainWaits()
    {
        final ActorKind[] kinds = fountainKinds();
        final ActorFixture play = play(kinds);
        final long id = place(play, kinds[0], 5.0, 8.0, Fountain.BIT_STONE | Fountain.BIT_WAIT, 1, 50, 2, 4);
        final Fountain fountain = play.behaviour(id, Fountain.class);
        play.step(30);
        assertEquals(Fountain.DOWN, fountain.getMode(), "waits for the hero");
        final long stone = fountain.getStone();
        int steps = 0;
        while (fountain.getMode() == Fountain.DOWN && steps < 10)
        {
            play.hero(0, 6.0, play.getActors().getTop(stone));
            play.step(1);
            steps++;
        }
        assertEquals(Fountain.RISING, fountain.getMode());
        assertTrue(steps <= 4, () -> "the hero on the stone, then the pause of parameter 1: " + fountain.getMode());
    }

    /**
     * Test the stone ("Type 50"): under the line it is put on it at once with the speed kept; above it it falls by a
     * gravity of 6144.
     */
    @Test
    void testFountainStone()
    {
        final ActorKind stoneKind = fountainKinds()[2];
        final ActorFixture play = play(stoneKind);
        final long id = place(play, stoneKind, 5.0, 8.0, 0);
        final FountainStone stone = play.behaviour(id, FountainStone.class);
        assertEquals(Actor.CHECKING | Actor.WALKABLE, play.getActors().get(id).getBits());
        final int top = -128;
        stone.setLine(top + FountainStone.HEIGHT - 4);
        play.step(1);
        assertEquals(4 * 65_536, stone.getSpeed(), "up 4 pixels, the speed kept");
        assertEquals(8.0 + Scale.toMeters(4.0), play.getActors().getTransformable(id).getY(), EPSILON);
        play.step(1);
        assertTrue(stone.isFalling());
        assertEquals(4 * 65_536 - FountainStone.GRAVITY, stone.getSpeed(), "it flies on when the column stops");
    }

    /**
     * Test the fire arc ("Type 56", P9): it waits for the hero within parameter 1 of its centre, then throws twice
     * parameter 3 balls, parameter 4 / 2 + 1 steps apart, then waits parameter 2 + 1 steps; sound 39 at each series.
     */
    @Test
    void testFireArc()
    {
        final ActorKind arc = ActorFixture.kind(EruptionRegistry.FIRE_ARC,
                                                16,
                                                16,
                                                15,
                                                "{\"ballEnemy\": 57, \"throwSound\": 39}",
                                                "move 1 1 once",
                                                "move-2 1 1 once");
        final ActorKind ball = ActorFixture.kind(EruptionRegistry.ARC_BALL,
                                                 16,
                                                 16,
                                                 14,
                                                 null,
                                                 "move 3 1 loop",
                                                 "move-2 6 1 once");
        final ActorFixture play = play(arc, ball);
        final long id = place(play, arc, 5.0, 8.0, 0, 80, 60, 3, 10, 0, 0, 0);
        assertEquals(0, play.getActors().get(id).getBits(), "no flag");
        play.hero(0, 20.0, 6.0);
        play.step(10);
        assertFalse(play.behaviour(id, FireArc.class).isThrowing(), "the hero is too far");
        play.hero(0, 5.0 + Scale.toMeters(8.0 + 16.0 + 80.0), 6.0);
        final Set<Long> balls = new HashSet<>();
        final List<Integer> created = new ArrayList<>();
        for (int step = 1; step <= 120; step++)
        {
            play.step(1);
            for (final Long found : find(play, EruptionRegistry.ARC_BALL))
            {
                if (balls.add(found))
                {
                    created.add(Integer.valueOf(step));
                }
            }
        }
        assertEquals(List.of(2, 8, 14, 20, 26, 32, 94, 100),
                     created.subList(0, 8),
                     "no ball in the step that sees the hero; 6 balls 6 steps apart, then 60 steps and the next series");
        assertTrue(play.countEvents(EventKind.SOUND, 39) >= 2);
    }

    /**
     * Test the fire ball ("Type 57"): speeds of parameters 5 and 6 x 4096, a gravity of 16,384, a life of parameter 7
     * before it dissolves, then gone at the end of its animation.
     */
    @Test
    void testArcBall()
    {
        final ActorKind ball = ActorFixture.kind(EruptionRegistry.ARC_BALL,
                                                 16,
                                                 16,
                                                 14,
                                                 null,
                                                 "move 3 1 loop",
                                                 "move-2 6 1 once");
        final ActorFixture play = play(ball);
        final long id = place(play, ball, 5.0, 8.0, 0, 0, 0, 0, 0, 16, 32, 2);
        final ArcBall behaviour = play.behaviour(id, ArcBall.class);
        assertEquals(Actor.CHECKING | Actor.DAMAGING, play.getActors().get(id).getBits());
        play.step(1);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(5.0 + Scale.toMeters(1.0), place.getX(), EPSILON);
        assertEquals(8.0 + Scale.toMeters(2.0 - 0.25), place.getY(), EPSILON);
        assertFalse(behaviour.isDissolving());
        play.step(1);
        assertTrue(behaviour.isDissolving(), "a life of 2 steps");
        play.step(5);
        assertTrue(play.getActors().exists(id));
        play.step(2);
        assertFalse(play.getActors().exists(id), "gone at the end of its animation");
    }

    /**
     * Test the fire ball on the ground: it disappears without an explosion when falling, unless the bit 0 of its
     * record lets it through.
     */
    @Test
    void testArcBallGround()
    {
        final ActorKind ball = ActorFixture.kind(EruptionRegistry.ARC_BALL,
                                                 16,
                                                 16,
                                                 14,
                                                 null,
                                                 "move 3 1 loop",
                                                 "move-2 6 1 once");
        final ActorFixture play = play(ball);
        play.solid(0.0, 0.0, 40.0, 5.0);
        final long id = place(play, ball, 5.0, 5.0 + Scale.toMeters(14.0 + 4.0), 0, 0, 0, 0, 0, 0, 0, 0);
        final long through = place(play, ball, 10.0, 5.0 + Scale.toMeters(14.0 + 4.0), 1, 0, 0, 0, 0, 0, 0, 0);
        play.step(10);
        assertFalse(play.getActors().exists(id), "gone on the ground");
        assertTrue(play.getActors().exists(through), "through the ground");
        assertEquals(0, play.countEvents(EventKind.SOUND, Actors.SOUND_EXPLOSION));
    }
}
