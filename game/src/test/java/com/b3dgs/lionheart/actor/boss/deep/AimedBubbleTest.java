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
package com.b3dgs.lionheart.actor.boss.deep;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test {@link AimedBubble} (docs/remake/underworld.md, "Bubbles"), with its type file: its circle, its flight to the
 * hero, what bursts it.
 */
final class AimedBubbleTest
{
    /** Tolerance of the places, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** Steps of its circle: the radius grows by half a pixel up to 50. */
    private static final int CIRCLE = 101;
    /** Middle of its start, pixels. */
    private static final double X = 224.0;
    /** Feet of its start, pixels. */
    private static final double FEET = 100.0;

    /** The play. */
    private final ActorFixture play = PitPlay.create();
    /** The bubble. */
    private final long id = PitPlay.create(play, 14, X - 8.0, FEET + 16.0);
    /** Its behaviour. */
    private final AimedBubble bubble = play.behaviour(id, AimedBubble.class);

    /**
     * Create the test.
     */
    AimedBubbleTest()
    {
        super();
    }

    /**
     * Check the end by a small explosion with its shake.
     */
    private void assertBurst()
    {
        assertFalse(play.getActors().exists(id));
        assertEquals(1, play.count(11), "a small explosion");
        assertTrue(BossPart.get(play.getActors()).takeEarthquake(), "a shake");
    }

    /**
     * Test the growth: 12 pictures of 4 steps, then the last three to and fro.
     */
    @Test
    void testGrowth()
    {
        for (int i = 0; i < 48; i++)
        {
            assertEquals(i / 4, play.getActors().get(id).getAnimation().getFrame(), "step " + i);
            play.step(1);
        }
        assertEquals(Chunks.MOVE, play.getActors().get(id).getAnimation().getName());
        assertEquals(9, play.getActors().get(id).getAnimation().getFrame());
    }

    /**
     * Test the circle: 2 degrees by step, the radius half a pixel larger by step, 50 pixels at the step 101, where it
     * leaves with its sound and a shake.
     */
    @Test
    void testCircle()
    {
        for (int i = 1; i <= CIRCLE; i++)
        {
            assertFalse(bubble.isAimed(), "step " + i);
            play.step(1);
            final double radius = Math.min(50.0, i * 0.5);
            assertEquals(X + Math.cos(Math.toRadians(2.0 * i)) * radius, PitPlay.getMiddle(play, id), EPSILON);
            assertEquals(FEET + Math.sin(Math.toRadians(2.0 * i)) * radius, PitPlay.getFeet(play, id), EPSILON);
        }
        assertTrue(bubble.isAimed());
        assertTrue(BossPart.get(play.getActors()).takeEarthquake());
        assertEquals(1, play.countEvents(EventKind.SOUND, 10));
    }

    /**
     * Test the flight: straight to the feet of the hero at the step it leaves, the longest axis at 2.5 pixels by step,
     * without following him.
     * 
     * @param side The place of the hero from the bubble, pixels.
     * @param over His feet over those of the bubble.
     * @param moveX The move to the right by step.
     * @param moveY The move upwards by step.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "160, -40, 2.5, -0.625", "-160, 0, -2.5, 0", "80, 80, 2.5, 2.5", "20, -80, 0.625, -2.5"
    })
    void testFlight(double side, double over, double moveX, double moveY)
    {
        final double x = X + Math.cos(Math.toRadians(202.0)) * 50.0;
        final double feet = FEET + Math.sin(Math.toRadians(202.0)) * 50.0;
        play.step(CIRCLE - 1);
        play.hero(0, Scale.toMeters(x + side), Scale.toMeters(feet + over));
        play.step(1);
        play.hero(0, -50.0, 40.0);
        for (int i = 1; i <= 30; i++)
        {
            play.step(1);
            assertEquals(x + i * moveX, PitPlay.getMiddle(play, id), EPSILON);
            assertEquals(feet + i * moveY, PitPlay.getFeet(play, id), EPSILON);
        }
    }

    /**
     * Test that it bursts on the hero, whom it hurts without throwing him, and by a stroke, from its start on.
     */
    @Test
    void testBursts()
    {
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.DAMAGING) && actor.has(Actor.DAMAGING_ONLY) && actor.has(Actor.CHECKING));
        play.step(5);
        assertTrue(actor.strike(5, Actor.RIGHT));
        play.step(1);
        assertBurst();
        final long other = PitPlay.create(play, 14, X - 8.0, FEET + 16.0);
        play.step(1);
        play.hero(0, Scale.toMeters(X), Scale.toMeters(FEET - 10.0));
        play.step(2);
        assertFalse(play.getActors().exists(other), "burst on the hero");
    }

    /**
     * Test the ground: nothing in its circle, a burst in its flight once its middle is in a floor.
     */
    @Test
    void testGround()
    {
        play.solid(0.0, 0.0, 30.0, 6.0);
        play.step(CIRCLE);
        assertTrue(play.getActors().exists(id), "its circle goes through the floor");
        play.step(20);
        assertTrue(play.getActors().exists(id), "it left from inside the ground");
    }

    /**
     * Test the floor on its way: it flies down from 81 pixels, its middle 8 pixels over its feet, to a floor of 48.
     */
    @Test
    void testFloor()
    {
        play.solid(0.0, 0.0, 30.0, 3.0);
        final double feet = FEET + Math.sin(Math.toRadians(202.0)) * 50.0;
        play.step(CIRCLE - 1);
        play.hero(0, Scale.toMeters(X + Math.cos(Math.toRadians(202.0)) * 50.0), Scale.toMeters(feet - 200.0));
        play.step(1);
        BossPart.get(play.getActors()).takeEarthquake();
        play.hero(0, -50.0, 40.0);
        final int steps = (int) Math.ceil((feet + 9.0 - 48.0) / 2.5);
        play.step(steps);
        assertTrue(play.getActors().exists(id));
        play.step(1);
        assertBurst();
    }
}
