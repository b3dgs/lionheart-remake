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
package com.b3dgs.lionheart.actor.ambush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the wave diver, type 107 (docs/remake/desert.md, "Wave diver").
 */
final class WaveDiverTest
{
    /** Error of a position. */
    private static final double EPSILON = 1.0E-9;
    /** Left of the picture, meters. */
    private static final double LEFT = 8.0;
    /** Top of the picture at its line, meters. */
    private static final double TOP = 11.0;
    /** Middle at the start, meters. */
    private static final double MIDDLE = LEFT + Scale.toMeters(48.0);
    /** Middle of the picture at its line, meters. */
    private static final double LINE = TOP - Scale.toMeters(40.0);
    /** The wave diver. */
    private static final ActorKind DIVER = ActorFixture.kind(AmbushRegistry.WAVE_DIVER,
                                                             96,
                                                             80,
                                                             40,
                                                             null,
                                                             "move 8 5 loop",
                                                             "move-2 8 5 loop");
    /** The explosion of its death. */
    private static final ActorKind EXPLOSION = ActorFixture.kind(10, 32, 32, 0, null, "star 12 4 once");

    /** The play. */
    private final ActorFixture play = new ActorFixture(DIVER, EXPLOSION);

    /**
     * Create the wave diver: 96 pixels each side, 1 pixel per step, dives 128 pixels deep, one hit point.
     * 
     * @return The object.
     */
    private long create()
    {
        final long id = play.create(DIVER, LEFT, TOP, 96, 16, 128, 1);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Without a hero under it, flies to and fro on its line in waves of 16 pixels, a turn in 128 steps.
     */
    @Test
    void testWaves()
    {
        final long id = create();
        final Transformable place = play.getSimulation().getTransformables().get(id);
        final WaveDiver diver = play.behaviour(id, WaveDiver.class);
        double low = TOP;
        double high = TOP;
        double left = MIDDLE;
        double right = MIDDLE;
        for (int i = 1; i <= 600; i++)
        {
            play.step(1);
            assertEquals(TOP + WaveDiver.getWave(i % WaveDiver.PERIOD), place.getY(), EPSILON, "step " + i);
            assertEquals(WaveDiver.FLYING, diver.getPhase());
            final double middle = place.getX() + Scale.toMeters(48.0);
            left = Math.min(left, middle);
            right = Math.max(right, middle);
            low = Math.min(low, place.getY());
            high = Math.max(high, place.getY());
        }
        assertEquals(Scale.toMeters(32.0), high - low, Scale.toMeters(0.1));
        assertEquals(MIDDLE - Scale.toMeters(96.0), left, Scale.toMeters(1.0));
        assertEquals(MIDDLE + Scale.toMeters(96.0), right, Scale.toMeters(1.0));
    }

    /**
     * Dives at the hero under it twice as fast, to his middle, then climbs back to its line and flies on.
     */
    @Test
    void testDive()
    {
        final long id = create();
        final Transformable place = play.getSimulation().getTransformables().get(id);
        final WaveDiver diver = play.behaviour(id, WaveDiver.class);
        final double feet = LINE - Scale.toMeters(100.0);
        play.hero(0, MIDDLE - Scale.toMeters(30.0), feet);
        play.step(1);
        assertEquals(WaveDiver.DIVING, diver.getPhase());
        final double x = place.getX();
        final double y = place.getY();
        play.step(1);
        final double moved = Math.hypot(place.getX() - x, place.getY() - y);
        assertEquals(Scale.toMeters(2.0), moved, EPSILON);
        int steps = 0;
        while (diver.getPhase() == WaveDiver.DIVING && steps < 200)
        {
            play.step(1);
            steps++;
        }
        assertEquals(WaveDiver.CLIMBING, diver.getPhase());
        assertEquals(feet + Scale.toMeters(24.0), place.getY() - Scale.toMeters(40.0), EPSILON);
        assertEquals(MIDDLE - Scale.toMeters(30.0), place.getX() + Scale.toMeters(48.0), EPSILON);
        play.hero(0, -100.0, -100.0);
        steps = 0;
        while (diver.getPhase() == WaveDiver.CLIMBING && steps < 200)
        {
            play.step(1);
            steps++;
        }
        assertEquals(WaveDiver.FLYING, diver.getPhase());
        assertTrue(steps > 40, "1 pixel per step up");
    }

    /**
     * Does not dive at the hero too deep, too far aside, or over it.
     */
    @Test
    void testNoDive()
    {
        final double[][] places =
        {
            {
                0.0, -200.0
            },
            {
                60.0, -60.0
            },
            {
                0.0, 10.0
            }
        };
        for (final double[] hero : places)
        {
            final ActorFixture other = new ActorFixture(DIVER, EXPLOSION);
            final long id = other.create(DIVER, LEFT, TOP, 96, 16, 128, 1);
            other.getSimulation().getWorld().flush();
            other.hero(0, MIDDLE + Scale.toMeters(hero[0]), LINE + Scale.toMeters(hero[1]));
            other.step(1);
            assertEquals(WaveDiver.FLYING, other.behaviour(id, WaveDiver.class).getPhase(), hero[0] + " " + hero[1]);
        }
    }

    /**
     * A stroke takes its only point: it falls, and explodes on the ground.
     */
    @Test
    void testFall()
    {
        final long id = create();
        play.solid(0.0, 0.0, 40.0, 2.0);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.DAMAGING | Actor.HITABLE));
        assertTrue(actor.strike(10, Actor.LEFT));
        final Transformable place = play.getSimulation().getTransformables().get(id);
        final double y = place.getY();
        play.step(1);
        assertTrue(actor.isDead());
        for (int i = 0; i < 300 && play.getActors().exists(id); i++)
        {
            play.step(1);
        }
        assertFalse(play.getActors().exists(id));
        assertTrue(play.count(10) + play.count(11) > 0 || y > 0.0);
    }
}
