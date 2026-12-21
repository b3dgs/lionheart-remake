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
package com.b3dgs.lionheart.actor.climber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorOffsets;
import com.b3dgs.lionheart.actor.ActorSheet;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.part.PartRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the big spider (docs/reference/specs/objects-swamp-tower.md, "Type 28: big spider").
 */
final class HuntingClimberTest
{
    /** Animations of the big spider. */
    private static final String[] SPIDER =
    {
        "move 2 4 loop", "move-2 2 4 loop", "jump 71 1 once", "jump-2 4 1 once", "atck 1 1 once", "dead 1 1 once"
    };
    /** Animations of the head. */
    private static final String[] HEAD =
    {
        "move 1 1 once", "move-2 1 1 once", "atck 1 1 once"
    };
    /** Animations of the ball. */
    private static final String[] BALL =
    {
        "move 1 1 loop", "die 2 1 once"
    };
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Values of the tables of the head, pixels under the top of the body ("Type 28: big spider", Each step, 4). */
    private static final List<Integer> TABLE_VALUES = List.of(Integer.valueOf(12),
                                                              Integer.valueOf(22),
                                                              Integer.valueOf(43),
                                                              Integer.valueOf(17));
    /** Values of the type file. */
    private static final String VALUES = "{\"headEnemy\": 4, \"ballEnemy\": 5, \"spiderEnemy\": 0}";
    /** Top of the ground, meters. */
    private static final double GROUND = 2.0;

    /**
     * Make a play with a big spider on a ground, the hero to its left.
     * 
     * @param heroLeft The distance {@code d} of the spider to {@code heroX}, pixels.
     * @param hits The hit points.
     * @param steps The steps between two attacks.
     * @param area The area.
     * @return The play.
     */
    private static ActorFixture play(int heroLeft, int hits, int steps, int area)
    {
        return play(heroLeft, hits, steps, area, Map.of());
    }

    private static ActorFixture play(int heroLeft, int hits, int steps, int area, Map<String, ActorOffsets> offsets)
    {
        final ActorKind plain = ActorFixture.kind(ClimberRegistry.HUNTING_CLIMBER, 80, 74, 47, VALUES, SPIDER);
        final ActorSheet sheet = plain.getSheet();
        final ActorKind kind = new ActorKind(plain.getKey(),
                                             plain.getFile(),
                                             new ActorSheet(sheet.key(),
                                                            sheet.cellWidth(),
                                                            sheet.cellHeight(),
                                                            sheet.animations(),
                                                            offsets),
                                             plain.getFactory());
        final ActorKind head = ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 16, 0, null, HEAD);
        final ActorKind ball = ActorFixture.kind(PartRegistry.PASSIVE_PART, 16, 16, 0, null, BALL);
        final ActorKind small = ActorFixture.kind(ClimberRegistry.DROPPING_CLIMBER, 16, 16, 14, null, "move 1 1 loop");
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(0),
                                                                       small,
                                                                       Integer.valueOf(3),
                                                                       kind,
                                                                       Integer.valueOf(4),
                                                                       head,
                                                                       Integer.valueOf(5),
                                                                       ball),
                                                                Map.of()));
        play.solid(0.0, -5.0, 100.0, 5.0 + GROUND);
        play.view(0, 30.0, 0.0);
        play.hero(0, 40.0 + Scale.toMeters(16.0 - heroLeft), GROUND);
        play.getSimulation().getWorld().flush();
        final double top = GROUND + Scale.toMeters(47.0);
        play.getActors()
            .create(kind,
                    ActorFixture.placed(1, ClimberRegistry.HUNTING_CLIMBER, 40.0, top, 0, 0, steps, hits, area),
                    40.0,
                    top,
                    0,
                    false);
        play.getSimulation().getWorld().flush();
        return play;
    }

    /**
     * Find the spider of a play.
     * 
     * @param play The play.
     * @return The object.
     */
    private static long spider(ActorFixture play)
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getActors().get(id).getType() == ClimberRegistry.HUNTING_CLIMBER)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Test the tables of the head.
     */
    @Test
    void testTables()
    {
        assertEquals(71, HuntingClimber.JUMP_TABLE.length);
        assertEquals(12, HuntingClimber.JUMP_TABLE[9]);
        assertEquals(43, HuntingClimber.JUMP_TABLE[10]);
        assertEquals(43, HuntingClimber.JUMP_TABLE[14]);
        assertEquals(12, HuntingClimber.JUMP_TABLE[15]);
        assertEquals(12, HuntingClimber.JUMP_TABLE[19]);
        assertEquals(22, HuntingClimber.JUMP_TABLE[20]);
        assertEquals(22, HuntingClimber.JUMP_TABLE[69]);
        assertEquals(17, HuntingClimber.JUMP_TABLE[70]);
        assertEquals(12, HuntingClimber.WALK_TABLE[0]);
        assertEquals(22, HuntingClimber.POISON_TABLE[0]);
        assertEquals(43, HuntingClimber.LANDING_TABLE[0]);
    }

    /**
     * Test the first step: the head is made, closed, 20 pixels left of the body and 12 pixels under its top; it does
     * not hurt and cannot be hit while it is closed; the body blocks and does not hurt.
     */
    @Test
    void testHead()
    {
        final ActorFixture play = play(100, 30, 150, 200);
        final long id = spider(play);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.BLOCKING, actor.getBits());
        assertEquals(30, actor.getHitPoints());
        play.step(2);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        assertNotEquals(World.NO_OBJECT, spider.getHeadId());
        assertEquals(HuntingClimber.CLOSED, spider.getHead());
        final Actor head = play.getActors().get(spider.getHeadId());
        assertEquals(Actor.CHAIN | Actor.CHECKING, head.getBits());
        assertFalse(head.strike(1, Actor.RIGHT));
        final Transformable body = play.getSimulation().getTransformables().get(id);
        final Transformable place = play.getSimulation().getTransformables().get(spider.getHeadId());
        assertEquals(body.getX() - Scale.toMeters(20.0), place.getX() + head.getOffsetX(), EPSILON);
        assertEquals(body.getY() - Scale.toMeters(12.0), place.getY() + head.getOffsetY(), EPSILON);
    }

    /**
     * Test the walk: half a pixel per step towards the hero when it is 40 pixels or less from {@code heroX}; it turns
     * back as soon as it is right of its start (a forced walk of half the area).
     */
    @Test
    void testWalk()
    {
        final ActorFixture play = play(30, 30, 150, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final Transformable body = play.getSimulation().getTransformables().get(id);
        final double start = body.getX();
        play.step(1);
        assertEquals(1, spider.getDir());
        assertEquals(start + Scale.toMeters(0.5), body.getX(), EPSILON, "half a pixel per step");
        assertTrue(play.getActors().get(id).getAnimation().is(Chunks.MOVE));
        assertEquals(1, play.getActors().get(id).getAnimation().getPart());
        play.step(1);
        assertEquals(start + Scale.toMeters(1.0), body.getX(), EPSILON);
        play.step(1);
        assertEquals(-1, spider.getDir(), "right of its start: left");
        assertEquals(0, play.getActors().get(id).getAnimation().getPart());
        play.step(100);
        assertTrue(body.getX() < start - Scale.toMeters(40.0));
    }

    /**
     * Test the small spider: the timer counts the steps between two attacks, at 30 the small spider comes, hunting at
     * once with 10 hit points.
     */
    @Test
    void testSmallSpider()
    {
        final ActorFixture play = play(100, 30, 150, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        play.step(119);
        assertFalse(spider.isSpiderCreated());
        assertEquals(31, spider.getTimer());
        play.step(1);
        assertEquals(30, spider.getTimer());
        assertTrue(spider.isSpiderCreated());
        play.step(2);
        assertEquals(1, play.count(ClimberRegistry.DROPPING_CLIMBER));
    }

    /**
     * Test the choice of the attacks by the distance: 100 pixels, poison with the head open then biting; the
     * attacks come in a row of 3 poisons then a jump.
     */
    @Test
    void testPoisonsThenJump()
    {
        final ActorFixture play = play(100, 30, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final List<Integer> modes = new ArrayList<>();
        int last = HuntingClimber.WALK;
        for (int step = 0; step < 2000 && modes.size() < 4; step++)
        {
            play.hero(0, play.getSimulation().getTransformables().get(id).getX() + Scale.toMeters(16.0 - 100.0), GROUND);
            play.step(1);
            if (spider.getMode() != last)
            {
                last = spider.getMode();
                if (last != HuntingClimber.WALK)
                {
                    modes.add(Integer.valueOf(last));
                }
            }
        }
        assertEquals(List.of(Integer.valueOf(HuntingClimber.POISON),
                             Integer.valueOf(HuntingClimber.POISON),
                             Integer.valueOf(HuntingClimber.POISON),
                             Integer.valueOf(HuntingClimber.JUMP)),
                     modes);
    }

    /**
     * Test one poison: 50 steps, then the head bites and the ball comes, it flies to the left and bursts, then the
     * walk goes on to the right with the head closed.
     */
    @Test
    void testPoison()
    {
        final ActorFixture play = play(100, 30, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        int steps = 0;
        while (spider.getMode() != HuntingClimber.POISON && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(HuntingClimber.POISON, spider.getMode());
        assertEquals(HuntingClimber.OPEN, spider.getHead());
        assertEquals(22, spider.getTableValue());
        final Actor head = play.getActors().get(spider.getHeadId());
        assertEquals(Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE, head.getBits());
        play.step(HuntingClimber.POISON_STEPS - 1);
        assertEquals(World.NO_OBJECT, spider.getBall());
        play.step(1);
        assertEquals(HuntingClimber.BITING, spider.getHead());
        assertNotEquals(World.NO_OBJECT, spider.getBall());
        final Transformable body = play.getSimulation().getTransformables().get(id);
        final Transformable ball = play.getSimulation().getTransformables().get(spider.getBall());
        play.step(3);
        assertTrue(ball.getX() < body.getX(), "the ball goes left");
        assertTrue(ball.getY() > body.getY() - Scale.toMeters(23.0), "and up");
        int flight = 0;
        while (spider.getMode() == HuntingClimber.POISON && flight < 2000)
        {
            play.step(1);
            flight++;
        }
        assertEquals(HuntingClimber.WALK, spider.getMode());
        assertEquals(HuntingClimber.CLOSED, spider.getHead());
        assertEquals(1, spider.getDir());
        assertEquals(World.NO_OBJECT, spider.getBall());
        assertEquals(10, spider.getTimer());
    }

    /**
     * Test the jump: 71 steps of animation, then rises to 69 pixels, falls, bounces, and rests after 84 steps, 84
     * pixels to the left.
     */
    @Test
    void testJump()
    {
        final ActorFixture play = play(60, 30, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final Transformable body = play.getSimulation().getTransformables().get(id);
        int steps = 0;
        while (spider.getMode() != HuntingClimber.JUMP && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(HuntingClimber.JUMP, spider.getMode());
        assertEquals(HuntingClimber.OPEN, spider.getHead());
        assertEquals(12, spider.getTableValue());
        int rise = 0;
        while (spider.getVy() < 90 && rise < 200)
        {
            play.step(1);
            rise++;
        }
        assertTrue(rise >= 70 && rise <= 73, "jump animation " + rise);
        final double x = body.getX();
        int top = 0;
        int flight = 0;
        while (spider.getMode() == HuntingClimber.JUMP && spider.getTimer() < 1 && flight < 300)
        {
            play.step(1);
            flight++;
            top = Math.max(top, spider.getHeight());
        }
        assertEquals(69.0F, (float) (top >> 4), 1.0F);
        assertTrue(flight >= 83 && flight <= 87, "flight " + flight);
        assertEquals(84.0, Scale.toPixels(x - body.getX()), 3.0);
        assertEquals(43, spider.getTableValue());
        int landing = 0;
        while (spider.getMode() == HuntingClimber.JUMP && landing < 100)
        {
            play.step(1);
            landing++;
        }
        assertEquals(HuntingClimber.WALK, spider.getMode());
        assertEquals(HuntingClimber.CLOSED, spider.getHead());
        assertEquals(1, spider.getDir());
        assertEquals(10, spider.getTimer());
    }

    /**
     * Test that the head follows the body in the same step ("Type 28: big spider", Each step, 4: x = the whole pixel of
     * the new x + offset x - 20, y = new y + offset y + the value of the table), its place moving only with the whole
     * place of the body and the rest in its offset, so the drawing between two steps keeps it on the body in the walk
     * and in the jump (owner's playtest of 2026-12-21: the head was late by one step).
     */
    @Test
    void testHeadWithBody()
    {
        final Map<String, ActorOffsets> offsets = Map.of("atck",
                                                         new ActorOffsets(0, 0, new int[] { -1 }, new int[] { -25 }));
        final boolean[] jumpedShifted = new boolean[2];
        followHead(play(60, 30, 10, 200, offsets), jumpedShifted);
        followHead(play(100, 30, 10, 200, offsets), jumpedShifted);
        assertTrue(jumpedShifted[0], "the jump is tested");
        assertTrue(jumpedShifted[1], "an offset x is tested");
    }

    /**
     * Check the head against the body in each of 300 steps.
     * 
     * @param play The play.
     * @param jumpedShifted Set: [0] if the body jumped, [1] if it had an offset x.
     */
    private static void followHead(ActorFixture play, boolean[] jumpedShifted)
    {
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final Actor actor = play.getActors().get(id);
        final Transformable body = play.getSimulation().getTransformables().get(id);
        for (int step = 0; step < 300; step++)
        {
            play.step(1);
            final Transformable head = play.getSimulation().getTransformables().get(spider.getHeadId());
            final Actor part = play.getActors().get(spider.getHeadId());
            assertEquals(Math.floor(Scale.toPixels(body.getX() + actor.getOffsetX()) + EPSILON) - 20.0,
                         Scale.toPixels(head.getX() + part.getOffsetX()),
                         EPSILON,
                         "x of the head at " + step);
            final double below = Scale.toPixels(body.getY() + actor.getOffsetY() - head.getY() - part.getOffsetY());
            assertTrue(TABLE_VALUES.contains(Integer.valueOf((int) Math.round(below))), "y of the head at " + step);
            assertEquals((double) Math.round(below), below, EPSILON, "whole pixels at " + step);
            assertEquals(Math.floor(Scale.toPixels(body.getX()) + EPSILON)
                         - Math.floor(Scale.toPixels(body.getPreviousX()) + EPSILON),
                         Scale.toPixels(head.getX() - head.getPreviousX()),
                         EPSILON,
                         "the place of the head moves with the place of the body at " + step);
            assertEquals(Scale.toPixels(body.getY() - body.getPreviousY()),
                         Scale.toPixels(head.getY() - head.getPreviousY()),
                         EPSILON,
                         "no vertical move of the place of the head at " + step);
            jumpedShifted[0] |= spider.getHeight() > 0;
            jumpedShifted[1] |= actor.getOffsetX() != 0.0;
        }
    }

    /**
     * Test the hit: only the open head can be hit, the points go by the strength, it flashes 15 steps and ignores
     * the strokes meanwhile; at 0 the head explodes and the body, harmless, falls dead.
     */
    @Test
    void testHits()
    {
        final ActorFixture play = play(100, 5, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final Actor actor = play.getActors().get(id);
        int steps = 0;
        while (spider.getMode() != HuntingClimber.POISON && steps < 100)
        {
            play.step(1);
            steps++;
        }
        final Actor head = play.getActors().get(spider.getHeadId());
        assertTrue(head.strike(2, Actor.RIGHT));
        play.step(2);
        assertEquals(3, actor.getHitPoints());
        assertTrue(head.getFlashSteps() > 0 && head.getFlashSteps() <= HuntingClimber.FLASH);
        assertTrue(head.strike(2, Actor.RIGHT));
        play.step(2);
        assertEquals(3, actor.getHitPoints(), "no hit while it flashes");
        play.step(HuntingClimber.FLASH);
        assertTrue(head.strike(3, Actor.RIGHT));
        play.step(2);
        assertEquals(0, actor.getHitPoints());
        assertEquals(HuntingClimber.DYING, spider.getMode());
        assertEquals(0, actor.getBits());
        assertFalse(play.getActors().exists(spider.getHeadId()));
        assertEquals(World.NO_OBJECT, spider.getBall());
        play.step(300);
        assertEquals(HuntingClimber.DEAD, spider.getMode());
        assertTrue(actor.getAnimation().is("dead"));
        assertEquals(0.0F, (float) (spider.getHeight() >> 4), 1.0F);
    }

    /**
     * Test the offsets of the frames ({@code GetOffset}, objects.md): the taller pictures of the poison (-1, -25) and of
     * the death (-2, -25) are drawn 25 pixels higher, the head with the body (owner's playtest of 2026-12-20: too low).
     */
    @Test
    void testFrameOffsets()
    {
        final Map<String, ActorOffsets> offsets = Map.of("atck",
                                                         new ActorOffsets(0, 0, new int[] { -1 }, new int[] { -25 }),
                                                         "dead",
                                                         new ActorOffsets(0, 0, new int[] { -2 }, new int[] { -25 }));
        final ActorFixture play = play(100, 5, 10, 200, offsets);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(0.0, actor.getOffsetY(), EPSILON, "walking: no offset");
        int steps = 0;
        while (spider.getMode() != HuntingClimber.POISON && steps < 100)
        {
            play.step(1);
            steps++;
        }
        play.step(1);
        assertEquals(Scale.toMeters(25.0), actor.getOffsetY(), EPSILON, "poison: 25 pixels higher");
        assertEquals(-Scale.toMeters(1.0), actor.getOffsetX(), EPSILON);
        final Transformable body = play.getSimulation().getTransformables().get(id);
        final Transformable head = play.getSimulation().getTransformables().get(spider.getHeadId());
        final Actor part = play.getActors().get(spider.getHeadId());
        assertEquals(Scale.toPixels(body.getY() + actor.getOffsetY()) - spider.getTableValue(),
                     Scale.toPixels(head.getY() + part.getOffsetY()),
                     1.0,
                     "the head with the body");
        assertTrue(part.strike(5, Actor.RIGHT));
        play.step(300);
        assertEquals(HuntingClimber.DEAD, spider.getMode());
        assertEquals(Scale.toMeters(25.0), actor.getOffsetY(), EPSILON, "dead: 25 pixels higher");
        assertEquals(-Scale.toMeters(2.0), actor.getOffsetX(), EPSILON);
    }

    /**
     * Test that the body blocks the hero while it lives ("Type 28: big spider", State: BLOCKING; collisions.md,
     * "Contacts with the objects", second pass): the fight puts him at its sides, its box is a trigger with no top to
     * stand on; not once dead.
     */
    @Test
    void testBlocking()
    {
        final ActorFixture play = play(100, 5, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        play.step(2);
        assertTrue(play.getActors().get(id).has(Actor.BLOCKING));
        assertEquals(CollisionRole.NONE, play.getSimulation().getCollidables().get(id).getRole());
        int steps = 0;
        while (spider.getMode() != HuntingClimber.POISON && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertTrue(play.getActors().get(spider.getHeadId()).strike(5, Actor.RIGHT));
        play.step(2);
        assertEquals(HuntingClimber.DYING, spider.getMode());
        assertFalse(play.getActors().get(id).has(Actor.BLOCKING));
    }

    /**
     * Test the sounds, actor and sound: effect 27 at the start of a poison, 7 at a hit on the head, 12 when the ball
     * bursts.
     */
    @Test
    void testSounds()
    {
        final ActorFixture play = play(100, 30, 10, 200);
        final long id = spider(play);
        final HuntingClimber spider = play.behaviour(id, HuntingClimber.class);
        int steps = 0;
        while (spider.getMode() != HuntingClimber.POISON && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(1, play.countEvents(EventKind.SOUND, HuntingClimber.SOUND_ATTACK));
        assertTrue(play.getActors().get(spider.getHeadId()).strike(1, Actor.RIGHT));
        play.step(2);
        assertEquals(1, play.countEvents(EventKind.SOUND, HuntingClimber.SOUND_HIT));
        int flight = 0;
        while (spider.getMode() == HuntingClimber.POISON && flight < 2000)
        {
            play.step(1);
            flight++;
        }
        assertEquals(1, play.countEvents(EventKind.SOUND, HuntingClimber.SOUND_BURST));
    }
}
