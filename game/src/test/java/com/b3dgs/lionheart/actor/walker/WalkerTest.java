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
package com.b3dgs.lionheart.actor.walker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.MarkQuery;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Meals;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the creatures of the ground (objects-common.md, "Type 3: Jabberwalky", "Type 4: moon bug", "Type 7:
 * Godzilla", "Type 8: Mampfer").
 */
final class WalkerTest
{
    /** Animations of a walker. */
    private static final String[] WALKER =
    {
        "move 2 4 loop", "move-2 2 4 loop", "turn 2 2 once", "turn-2 2 2 once", "jump 1 1 once", "jump-2 1 1 once",
        "jump-3 1 1 once", "jump-4 1 1 once", "jump-5 1 1 once", "slid 1 1 loop", "slid-2 1 1 loop"
    };
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-9;

    /**
     * Make a walker kind of 16 by 16 pixels standing on its bottom.
     * 
     * @param type The type.
     * @return The kind.
     */
    private static ActorKind walker(int type)
    {
        return ActorFixture.kind(type, 16, 16, 16, null, WALKER);
    }

    /**
     * Test the rise of the jump of the hole jumper: height over time in 16.16, plus 4096 per step of time; a negative
     * height keeps only its whole part, as the original divides.
     */
    @Test
    void testRise()
    {
        assertEquals(409_600, HoleJumper.getRise(0, 100));
        assertEquals(163_840, HoleJumper.getRise(16, 32));
        assertEquals(229_376, HoleJumper.getRise(48, 32));
        assertEquals(131_072, HoleJumper.getRise(-16, 32));
        assertEquals(-65_536 + 131_072, HoleJumper.getRise(-48, 32));
    }

    /**
     * Test the hole jumper: it walks at its speed times 656 to its column, turns, walks back to its start.
     */
    @Test
    void testHoleJumperWalks()
    {
        final ActorKind kind = walker(WalkerRegistry.HOLE_JUMPER);
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        final long id = play.getActors().create(kind, ActorFixture.placed(1, 3, 5.0, 3.0, 0, 0, 100, 8), 5.0, 3.0, 0,
                                                false);
        play.step(2);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(3.0, transformable.getY(), EPSILON);
        final double start = transformable.getX();
        play.step(10);
        assertEquals(Scale.toMeters(10 * 100 * 656 / 65536.0), transformable.getX() - start, EPSILON);
        final HoleJumper jumper = play.behaviour(id, HoleJumper.class);
        assertTrue(jumper.isRight());

        int steps = 0;
        while (jumper.isRight() && steps < 1000)
        {
            play.step(1);
            steps++;
        }
        assertTrue(transformable.getX() >= 8.0 && transformable.getX() < 8.0 + Scale.toMeters(2.0));
        assertTrue(play.getActors().get(id).getAnimation().is(Chunks.TURN));
        play.step(1000);
        assertTrue(transformable.getX() <= 8.0);
        assertEquals(HoleJumper.WALKS, jumper.getPhase());
    }

    /**
     * Test the hole jumper at a hole: it crouches 30 steps, rises, floats, lands on the other side and walks on.
     */
    @Test
    void testHoleJumperJumps()
    {
        final ActorKind kind = walker(WalkerRegistry.HOLE_JUMPER);
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 0.0, 8.0, 2.0);
        play.solid(10.0, 0.0, 30.0, 2.0);
        final long id = play.getActors().create(kind, ActorFixture.placed(1, 3, 5.0, 3.0, 0, 0, 100, 16), 5.0, 3.0, 0,
                                                false);
        play.step(1);
        final HoleJumper jumper = play.behaviour(id, HoleJumper.class);
        final Set<Integer> phases = new HashSet<>();
        int crouched = 0;
        for (int step = 0; step < 600 && jumper.isRight(); step++)
        {
            play.step(1);
            phases.add(Integer.valueOf(jumper.getPhase()));
            if (jumper.getPhase() == HoleJumper.CROUCHES)
            {
                crouched++;
            }
        }
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(5, phases.size(), phases::toString);
        assertTrue(crouched >= HoleJumper.CROUCH - 5, "crouched " + crouched);
        assertTrue(transformable.getX() > 10.0, () -> "x " + transformable.getX());
        assertEquals(3.0, transformable.getY(), EPSILON);
    }

    /**
     * Test the slope walker: it walks, turns at a wall with a step back of 2 pixels; on a ground that hurts it dies
     * with the sound 7.
     */
    @Test
    void testSlopeWalker()
    {
        final ActorKind kind = walker(WalkerRegistry.SLOPE_WALKER);
        final ActorFixture play = new ActorFixture(kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        play.solid(12.0, 2.0, 1.0, 2.0);
        final long id = play.getActors().create(kind, ActorFixture.placed(1, 7, 5.0, 3.0, 0, 0, 100, 1, 2), 5.0, 3.0, 0,
                                                false);
        play.step(1);
        final SlopeWalker walker = play.behaviour(id, SlopeWalker.class);
        assertTrue(walker.isRight());
        assertEquals(2, play.getActors().get(id).getHitPoints());
        int steps = 0;
        while (walker.isRight() && steps < 1000)
        {
            play.step(1);
            steps++;
        }
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertTrue(transformable.getX() + 0.5 < 12.0, () -> "x " + transformable.getX());
        assertTrue(transformable.getX() + 0.5 >= 10.0, () -> "x " + transformable.getX());
        play.step(100);
        assertTrue(transformable.getX() < 10.0);
        assertFalse(walker.isRight());

        play.getSimulation().getCollision().setMarkQuery(new Hurting());
        play.takeEvents();
        play.step(2);
        assertEquals(1, play.countEvents(EventKind.SOUND, 7));
        assertEquals(0, play.getActors().get(id).getHitPoints());
    }

    /**
     * Test the block crawler: a leg of its steps at its speed, a quarter turn, the next leg down; the sound of the turn
     * of world 3; a hit freezes it 150 steps; at the end of its path it starts again from its record.
     */
    @Test
    void testBlockCrawler()
    {
        final ActorKind kind = ActorFixture.kind(WalkerRegistry.BLOCK_CRAWLER,
                                                 16,
                                                 16,
                                                 0,
                                                 "{\"turnSound\": 31}",
                                                 "move 1 1 loop",
                                                 "move-2 1 1 loop",
                                                 "move-3 1 1 loop",
                                                 "move-4 1 1 loop",
                                                 "turn 2 1 once",
                                                 "turn-2 2 1 once",
                                                 "turn-3 2 1 once",
                                                 "turn-4 2 1 once");
        final ActorFixture play = new ActorFixture(kind);
        final long id = play.getActors()
                            .create(kind,
                                    ActorFixture.placed(1, 4, 5.0, 8.0, BlockCrawler.FLAG_HITABLE, 0, 100, 0, 10, 1, 5, 1),
                                    5.0,
                                    8.0,
                                    0,
                                    false);
        play.step(1);
        final BlockCrawler crawler = play.behaviour(id, BlockCrawler.class);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(12);
        assertEquals(5.0 + Scale.toMeters(10 * 100 * 656 / 65536.0), transformable.getX(), EPSILON);
        assertEquals(1, crawler.getDirection());
        assertEquals(1, play.countEvents(EventKind.SOUND, 31));
        play.step(2);
        assertEquals(1, crawler.getCurrent());
        play.step(3);
        assertTrue(transformable.getY() < 8.0);

        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(1, Actor.RIGHT));
        final double y = transformable.getY();
        play.step(BlockCrawler.FROZEN_STEPS);
        assertEquals(y, transformable.getY(), EPSILON);
        play.step(4);
        assertEquals(0, crawler.getCurrent(), "a last turn, then back to its record");
        assertEquals(8.0, transformable.getY(), EPSILON);
        assertEquals(5.0 + Scale.toMeters(2 * 100 * 656 / 65536.0), transformable.getX(), EPSILON, "and 2 steps on");
    }

    /**
     * Test the eater: it bites the hero standing on it with the sound 13, for the player of the hero; it snaps alone
     * after 50 to 305 steps.
     */
    @Test
    void testEater()
    {
        final ActorKind kind = ActorFixture.kind(WalkerRegistry.EATER, null, "star 1 1 loop", "move 4 2 once");
        final ActorFixture play = new ActorFixture(2, ActorFixture.set(kind));
        final long id = play.create(kind, 5.0, 8.0);
        play.step(1);
        final Actor actor = play.getActors().get(id);
        int snapped = 0;
        for (int step = 0; step < Eater.DELAY_MIN + Eater.DELAY_RANGE && snapped == 0; step++)
        {
            play.step(1);
            if (actor.getAnimation().is(Chunks.MOVE))
            {
                snapped = step + 1;
            }
        }
        assertTrue(snapped >= Eater.DELAY_MIN, "snapped at " + snapped);
        play.step(20);
        assertTrue(actor.getAnimation().is(Chunks.STAR));
        play.takeEvents();

        play.hero(1, 5.5, 8.0);
        play.step(2);
        final List<String> events = play.takeEvents();
        assertEquals(1, events.stream().filter(event -> event.startsWith("SOUND " + Eater.SOUND_BITE + " ")).count());
        assertEquals(1, events.stream().filter("EATEN 0 1"::equals).count());
        assertEquals(id, Meals.get(play.getActors()).getPlant(1));
        assertEquals(0L, Meals.get(play.getActors()).getPlant(0));
        play.step(40);
        assertTrue(actor.getAnimation().is(Chunks.MOVE), "it keeps the hero");
        Meals.get(play.getActors()).release(1);
        assertEquals(0L, Meals.get(play.getActors()).getPlant(1));
    }

    /**
     * The ground hurts everywhere.
     */
    private static final class Hurting implements MarkQuery
    {
        /**
         * Create the marks.
         */
        Hurting()
        {
            super();
        }

        @Override
        public int getMarks(double x, double y)
        {
            return Marks.DAMAGING;
        }

        @Override
        public int query(Box area, int mask, Box[] results)
        {
            return 0;
        }
    }
}
