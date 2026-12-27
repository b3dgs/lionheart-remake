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
package com.b3dgs.lionheart.actor.swimmer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test {@link TideSwimmer} (docs/remake/underworld.md, "Tide swimmer"), with the numbers of the turtle and of the fish.
 */
final class TideSwimmerTest
{
    /** Tolerance of the positions, meters. */
    private static final double EPSILON = 1.0E-9;
    /** Animations of a swimmer. */
    private static final String[] ANIMATIONS =
    {
        "move 9 4 loop", "move-2 9 4 loop", "turn 1 17 once", "turn-2 1 17 once", "jump 1 1 once", "jump-2 1 1 once",
        "jump-3 1 1 once", "jump-4 1 1 once"
    };
    /** The turtle: 12.8 pixels under the line, a hop every 150 steps. */
    private static final ActorKind HOPPER = ActorFixture.kind(SwimmerRegistry.TIDE_SWIMMER,
                                                              32,
                                                              16,
                                                              20,
                                                              "{\"immersion\": 128, \"hop\": 150}",
                                                              ANIMATIONS);
    /** The fish: 25.6 pixels under the line, no hop. */
    private static final ActorKind DIVER = ActorFixture.kind(SwimmerRegistry.TIDE_SWIMMER,
                                                             32,
                                                             44,
                                                             52,
                                                             "{\"immersion\": 256, \"hop\": 0}",
                                                             ANIMATIONS);

    /** The play. */
    private final ActorFixture play = new ActorFixture(HOPPER, DIVER);

    /**
     * Create a swimmer.
     * 
     * @param kind Its kind.
     * @param line The line of the water, m.
     * @param top The top of its place, m.
     * @param params Its parameters.
     * @return The actor.
     */
    private long create(ActorKind kind, double line, double top, int... params)
    {
        WaterLine.get(play.getActors()).set(line);
        play.hero(0, -100.0, -100.0);
        final long id = play.create(kind, 10.0, top, params);
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Get the place of an actor.
     * 
     * @param id The actor.
     * @return The place.
     */
    private Transformable getPlace(long id)
    {
        return play.getSimulation().getTransformables().get(id);
    }

    /**
     * Get the feet of an actor under the line of the water.
     * 
     * @param id The actor.
     * @param kind Its kind.
     * @return The depth, pixels.
     */
    private double getDepth(long id, ActorKind kind)
    {
        return Scale.toPixels(WaterLine.get(play.getActors()).getLine() - getPlace(id).getY()
                              + kind.getFile().baseLine());
    }

    /**
     * Test the float: at its depth from the first step for a place under the water, and at each step with the tide.
     */
    @Test
    void testTide()
    {
        final long id = create(DIVER, 5.0, 4.0, 80, 80, 20);
        play.step(1);
        assertEquals(25.6, getDepth(id, DIVER), 1.0E-6);
        final WaterLine water = WaterLine.get(play.getActors());
        water.setWater(256, 176, 0, 0);
        water.setTide(48, 0.013, 0, 0.0);
        for (int i = 0; i < 1000; i++)
        {
            water.step();
            play.step(1);
            assertEquals(25.6, getDepth(id, DIVER), 1.0E-6, "step " + i);
            assertFalse(play.behaviour(id, TideSwimmer.class).isOut());
        }
    }

    /**
     * Test the way: 80 pixels to the right at 0.8 pixel per step, a turn of 17 steps in place, then back to its start.
     */
    @Test
    void testWay()
    {
        final long id = create(DIVER, 5.0, 4.0, 80, 80, 20);
        final TideSwimmer swimmer = play.behaviour(id, TideSwimmer.class);
        final Transformable place = getPlace(id);
        play.step(100);
        assertEquals(10.0 + Scale.toMeters(80.0), place.getX(), EPSILON);
        assertFalse(swimmer.isLeft());
        for (int i = 0; i < 17; i++)
        {
            play.step(1);
            assertTrue(swimmer.isTurning(), "step " + i);
            assertEquals(15.0, place.getX(), EPSILON);
        }
        play.step(1);
        assertTrue(swimmer.isLeft());
        assertFalse(swimmer.isTurning());
        play.step(99);
        assertEquals(10.0, place.getX(), EPSILON);
        play.step(1);
        assertTrue(swimmer.isTurning());
    }

    /**
     * Test a way to the left first.
     */
    @Test
    void testLeft()
    {
        final long id = create(DIVER, 5.0, 4.0, 48, -80, 20);
        assertTrue(play.behaviour(id, TideSwimmer.class).isLeft());
        play.step(60);
        assertEquals(10.0 - 3.0, getPlace(id).getX(), EPSILON);
        play.step(1);
        assertTrue(play.behaviour(id, TideSwimmer.class).isTurning());
        play.step(17 + 60);
        assertEquals(10.0, getPlace(id).getX(), EPSILON);
    }

    /**
     * Test the hop: every 150 steps, 19 steps up to 38 pixels, on in its direction, then back in the water.
     */
    @Test
    void testHop()
    {
        final long id = create(HOPPER, 5.0, 4.0, 1600, 40, 20);
        final TideSwimmer swimmer = play.behaviour(id, TideSwimmer.class);
        play.step(149);
        assertFalse(swimmer.isOut());
        final double x = getPlace(id).getX();
        final double y = getPlace(id).getY();
        play.step(1);
        assertTrue(swimmer.isOut());
        assertEquals(y + Scale.toMeters(4.2 - 0.22), getPlace(id).getY(), EPSILON);
        play.step(18);
        assertEquals(y + Scale.toMeters(38.0), getPlace(id).getY(), EPSILON);
        assertEquals(x + Scale.toMeters(19 * 0.4), getPlace(id).getX(), EPSILON);
        play.step(1);
        assertEquals(y + Scale.toMeters(37.9), getPlace(id).getY(), EPSILON);
        int steps = 1;
        while (swimmer.isOut())
        {
            play.step(1);
            steps++;
        }
        assertEquals(28, steps, "sum of 0.1 by step up to 38 pixels");
        assertEquals(y, getPlace(id).getY(), EPSILON);
        play.step(150 - 18 - steps - 1);
        assertFalse(swimmer.isOut());
        play.step(1);
        assertTrue(swimmer.isOut(), "the next hop, 150 steps after the last one");
    }

    /**
     * Test a swimmer put over the water: it falls at 3 pixels per step at most, then floats.
     */
    @Test
    void testFall()
    {
        final long id = create(HOPPER, 5.0, 16.0, 48, -80, 20);
        final TideSwimmer swimmer = play.behaviour(id, TideSwimmer.class);
        double before = getPlace(id).getY();
        play.step(1);
        assertEquals(before - Scale.toMeters(0.1), getPlace(id).getY(), EPSILON);
        for (int i = 0; i < 200 && swimmer.isOut(); i++)
        {
            before = getPlace(id).getY();
            play.step(1);
            assertTrue(before - getPlace(id).getY() <= Scale.toMeters(3.0) + EPSILON);
        }
        assertFalse(swimmer.isOut());
        assertEquals(12.8, getDepth(id, HOPPER), 1.0E-6);
    }

    /**
     * Test the strokes: it hurts, a first stroke of 10 pushes it 1 pixel per step at first and less and less, the
     * second one ends it, and it goes down with the water while it flashes.
     */
    @Test
    void testStrokes()
    {
        final long id = create(DIVER, 5.0, 4.0, 80, 80, 20);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.DAMAGING));
        assertFalse(actor.has(Actor.WALKABLE));
        assertTrue(actor.strike(10, Actor.LEFT));
        final double x = getPlace(id).getX();
        play.step(1);
        assertEquals(10, actor.getHitPoints());
        assertEquals(x - Scale.toMeters(1.0), getPlace(id).getX(), EPSILON);
        play.step(1);
        assertEquals(x - Scale.toMeters(1.9), getPlace(id).getX(), EPSILON);
        play.step(9);
        assertEquals(0, actor.getFlashSteps());
        assertEquals(x - Scale.toMeters(5.5), getPlace(id).getX(), Scale.toMeters(1.0));
        assertTrue(actor.strike(10, Actor.LEFT));
        play.step(1);
        assertTrue(actor.isDead());
        play.step(10);
        assertFalse(play.getActors().exists(id));
    }

    /**
     * Test a stroke in a hop: it falls back.
     */
    @Test
    void testStrokeInHop()
    {
        final long id = create(HOPPER, 5.0, 4.0, 1600, 80, 20);
        play.step(155);
        assertTrue(play.behaviour(id, TideSwimmer.class).isOut());
        assertTrue(play.getActors().get(id).strike(10, Actor.RIGHT));
        final double y = getPlace(id).getY();
        final ActorAnimation animation = play.getActors().get(id).getAnimation();
        assertEquals(0, animation.getPart(), "the hop to the right");
        play.step(1);
        assertEquals(y - Scale.toMeters(0.1), getPlace(id).getY(), EPSILON);
        assertTrue(animation.is(Chunks.JUMP));
        assertEquals(2, animation.getPart(), "the fall to the right");
    }

    /**
     * Test a swimmer without water: it stays at its height.
     */
    @Test
    void testDry()
    {
        final long id = create(DIVER, Double.NaN, 4.0, 80, 80, 20);
        play.step(20);
        assertEquals(4.0, getPlace(id).getY(), EPSILON);
        assertEquals(10.0 + Scale.toMeters(16.0), getPlace(id).getX(), EPSILON);
    }
}
