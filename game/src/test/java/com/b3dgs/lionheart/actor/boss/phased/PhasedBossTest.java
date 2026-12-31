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
package com.b3dgs.lionheart.actor.boss.phased;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.OriginalRandom;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test the last boss of 7_2 (docs/reference/specs/bosses.md, "Boss 7", "Boss 7: before the demon", "Boss 7: the demon",
 * "Death of boss 7", "Horizontal speeds of the 17 balls of boss 7", "Checked on the recording of boss 7"): each state
 * with its length at 50 steps, the lava counter, the statue in the map, the demon and its attacks, its hits, and the
 * boss beaten by scripted hits.
 */
final class PhasedBossTest
{
    /** Record of the boss, pixels. */
    private static final int BOSS_X = 216;
    /** Record of the boss, pixels from the top of the map. */
    private static final int BOSS_Y = 368;

    /**
     * Test the set up at each start: the 20 tiles of the statue written in the map at the cells 12 to 15, 17 to 21 from
     * the top (tiles 563 to 582), the water is lava, no state.
     */
    @Test
    void testSetUp()
    {
        final PhasedPlay play = new PhasedPlay();
        final Actors actors = play.getActors();
        assertEquals(563, actors.getCells().getTile(12, 32 - 17));
        assertEquals(566, actors.getCells().getTile(15, 32 - 17));
        assertEquals(582, actors.getCells().getTile(15, 32 - 21));
        assertTrue(WaterLine.get(actors).isLava());
        assertEquals(PhasedFight.NONE, play.getFight().getState());
    }

    /**
     * Test the states before the flyer: the figure sleeps 151 steps, changes its animation, waits 151 steps, then the
     * flyer appears at 208, 28; the boss stands 8 pixels left of its record.
     */
    @Test
    void testSleep()
    {
        final PhasedPlay play = new PhasedPlay();
        final long boss = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        play.step(1);
        assertEquals(PhasedBoss.SLEEP, play.getFight().getState());
        final PhasedBoss behaviour = play.getFixture().behaviour(boss, PhasedBoss.class);
        assertEquals(208.0, behaviour.getX(), 1.0E-9);
        assertEquals(302 - 1, play.until(PhasedBoss.RISE, 400), "151 + 151 steps");
        play.step(1);
        final long flyer = play.getFight().getFlyer();
        assertTrue(play.getActors().exists(flyer));
        final BossFlyer flying = play.getFixture().behaviour(flyer, BossFlyer.class);
        assertEquals(208.0, flying.getX(), 1.0E-9);
        assertEquals(1, play.getFixture().count(PhasedRegistry.BOSS_FLYER));
        assertEquals(0, actorsBits(play, boss), "the figure neither hurts nor can be hit");
    }

    /**
     * Get the bits of an object.
     *
     * @param play The play.
     * @param id The object.
     * @return Its bits.
     */
    private static int actorsBits(PhasedPlay play, long id)
    {
        return play.getActors().get(id).getBits();
    }

    /**
     * Test the lava counter: it rises 1 pixel each 2 steps to 116 (232 steps) and stays there, the rest line of the lava
     * at the bottom of the map less the counter; the flyer killed, it goes down 4 pixels per step, then the statue of the
     * map becomes an object at 200, 287, the map shows the empty place (199-202 to 303-306).
     */
    @Test
    void testLava()
    {
        final PhasedPlay play = new PhasedPlay();
        play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        play.until(PhasedBoss.RISE, 400);
        final WaterLine water = WaterLine.get(play.getActors());
        play.step(100);
        assertEquals(50, play.getFight().getLava(), "1 pixel each 2 steps");
        play.step(132);
        assertEquals(116, play.getFight().getLava());
        play.step(100);
        assertEquals(PhasedBoss.LAVA_TOP, play.getFight().getLava(), "116 at most");
        play.step(1);
        assertEquals(PhasedPlay.MAP_HEIGHT - 116, water.getRest());
        play.killFlyer(1000);
        play.step(1);
        assertEquals(PhasedBoss.SINK, play.getFight().getState());
        final int sink = play.until(PhasedBoss.WAITING, 100);
        assertTrue(sink >= 28 && sink <= 30, () -> "4 pixels per step: " + sink);
        assertEquals(0, play.getFight().getLava());
        assertEquals(199, play.getActors().getCells().getTile(12, 32 - 17));
        assertEquals(306, play.getActors().getCells().getTile(15, 32 - 21));
        play.step(1);
        final long statue = play.find(PhasedRegistry.WALL_LANDER);
        assertTrue(play.getActors().exists(statue));
        assertEquals(287.0, play.getFixture().behaviour(statue, WallLander.class).getY(), 1.0E-9);
    }

    /**
     * Test a post: 5 pixels high, waits 20 steps, rises 0.5 pixel per step to 95 (180 steps), waits 20, goes down: a
     * cycle of 400 steps; it can be stood on and never hurts; it goes down 2 pixels per step and is erased while the lava
     * goes down.
     */
    @Test
    void testPost()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.POST, 96, 441);
        final Post post = play.getFixture().behaviour(id, Post.class);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.WALKABLE));
        assertFalse(actor.has(Actor.DAMAGING));
        assertEquals(5.0, post.getHeight(), 1.0E-9);
        play.step(20);
        assertEquals(5.0, post.getHeight(), 1.0E-9);
        play.step(180);
        assertEquals(95.0, post.getHeight(), 1.0E-9);
        play.step(20);
        assertEquals(95.0, post.getHeight(), 1.0E-9);
        play.step(180);
        assertEquals(5.0, post.getHeight(), 1.0E-9);
        play.step(20);
        play.step(1);
        assertEquals(5.5, post.getHeight(), 1.0E-9, "a cycle of 400 steps");
        play.getFight().setState(PhasedBoss.SINK);
        play.step(3);
        assertFalse(play.getActors().exists(id), "erased under its line");
    }

    /**
     * Test a post at its top when the flyer dies: the lava goes down in 29 steps, the post needs 48 at 2 pixels per
     * step; it goes on down in the states after it and is erased, never rising again (owner's playtest of 2026-12-21:
     * the posts still moved after the first boss).
     */
    @Test
    void testPostAfterFlyer()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.POST, 96, 441);
        final Post post = play.getFixture().behaviour(id, Post.class);
        play.step(20 + 180);
        assertEquals(95.0, post.getHeight(), 1.0E-9);
        play.getFight().setState(PhasedBoss.SINK);
        play.step(29);
        assertEquals(95.0 - 2.0 * 29, post.getHeight(), 1.0E-9, "2 pixels per step");
        play.getFight().setState(PhasedBoss.WAITING);
        double last = post.getHeight();
        int steps = 0;
        while (play.getActors().exists(id) && steps < 100)
        {
            play.step(1);
            if (play.getActors().exists(id))
            {
                assertTrue(post.getHeight() < last, "it never rises again");
                last = post.getHeight();
            }
            steps++;
        }
        assertFalse(play.getActors().exists(id), "erased under its line after the lava");
        assertEquals(19, steps, "48 steps in all");
        assertTrue(Post.isSinking(PhasedBoss.WALK));
        assertFalse(Post.isSinking(PhasedBoss.RISE));
        assertFalse(Post.isSinking(PhasedBoss.SLEEP));
    }

    /**
     * Test the flyer: down 4 pixels per step to 278, 76 steps in the back, the slides to 118 then 208, the come of 20
     * steps, the stand of 71 steps with the scream (effect 64) at the step 30, the attack, the way back; it hurts and
     * can be hit only in the front, its damage throws upwards only; a hit of 20: effect 7, flash 9, the hurt of 50
     * steps; 120 points.
     */
    @Test
    void testFlyer()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.FLYER, 208, 28);
        final BossFlyer flyer = play.getFixture().behaviour(id, BossFlyer.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(120, flyer.getHitPoints());
        assertEquals(Chunks.MOVE, actor.getAnimation().getChunk(), "little in the back");
        play.step(62);
        assertEquals(BossFlyer.ARRIVE, flyer.getMode());
        play.step(1);
        assertEquals(BossFlyer.WAIT, flyer.getMode());
        assertEquals(Chunks.MOVE, actor.getAnimation().getChunk(), "little while it waits in the back");
        assertEquals(278.0, flyer.getY(), 1.0E-9);
        play.step(76);
        assertEquals(BossFlyer.SLIDE, flyer.getMode(), "the first place of the list read is -1: 118");
        play.step(15);
        assertEquals(118.0, flyer.getX(), 1.0E-9, "208 - 90 at 6 pixels per step");
        assertEquals(BossFlyer.WAIT, flyer.getMode());
        assertEquals(Chunks.MOVE, actor.getAnimation().getChunk(), "little again after the slide");
        play.step(76);
        assertEquals(BossFlyer.SLIDE, flyer.getMode(), "the second place is 0: 208");
        play.step(15);
        assertEquals(208.0, flyer.getX(), 1.0E-9);
        assertFalse(actor.has(Actor.HITABLE));
        play.until(PhasedFight.NONE, 1);
        int steps = 0;
        while (flyer.getMode() != BossFlyer.COME && steps < 200)
        {
            play.step(1);
            steps++;
        }
        play.step(20);
        assertEquals(BossFlyer.STAND, flyer.getMode());
        assertEquals(Chunks.STAR, actor.getAnimation().getChunk(), "big in the front");
        assertTrue(actor.has(Actor.HITABLE));
        assertTrue(actor.has(Actor.DAMAGING_ONLY), "throws upwards only");
        play.getFixture().takeEvents();
        play.step(30);
        assertEquals(1, play.getFixture().countEvents(EventKind.SOUND, BossFlyer.SOUND_SCREAM));
        play.step(41);
        assertEquals(BossFlyer.ATTACK, flyer.getMode());
        actor.strike(20, Actor.RIGHT);
        play.step(1);
        assertEquals(100, flyer.getHitPoints());
        assertEquals(BossFlyer.HURT, flyer.getMode());
        assertEquals(BossFlyer.FLASH, actor.getFlashSteps());
        assertFalse(actor.has(Actor.DAMAGING));
        play.step(50);
        assertEquals(BossFlyer.BACK, flyer.getMode());
    }

    /**
     * Test the order of the places of the flyer, read in a circle from the first entry of -1, 0, -1, 0, 1, 0, 1, -1, 1
     * as in the owner's recording of 7_2: 118 and 208 after the arrival, then 118, 208, 298 and 208, 298, 118 after
     * the ways back, never a slide to the place where it already is at the start.
     */
    @Test
    void testFlyerPlaces()
    {
        final PhasedPlay play = new PhasedPlay();
        play.hero(208, 447);
        final long id = play.place(PhasedPlay.FLYER, 208, 28);
        final BossFlyer flyer = play.getFixture().behaviour(id, BossFlyer.class);
        final List<Integer> places = new ArrayList<>();
        int before = flyer.getMode();
        for (int step = 0; step < 3000 && places.size() < 8; step++)
        {
            play.step(1);
            final int mode = flyer.getMode();
            if (before == BossFlyer.SLIDE && mode == BossFlyer.WAIT)
            {
                places.add(Integer.valueOf((int) flyer.getX()));
            }
            before = mode;
        }
        assertEquals(List.of(118, 208, 118, 208, 298, 208, 298, 118), places);
    }

    /**
     * Test the side the flyer faces while it waits in the back (recording of 7_2 of the owner, 7 to 33 s): to the
     * middle at both sides, as it came in the middle, to the hero after a way back.
     */
    @Test
    void testFlyerSides()
    {
        final PhasedPlay play = new PhasedPlay();
        play.hero(208, 447);
        final long id = play.place(PhasedPlay.FLYER, 208, 28);
        final BossFlyer flyer = play.getFixture().behaviour(id, BossFlyer.class);
        final Actor actor = play.getActors().get(id);
        assertEquals(0, actor.getAnimation().getPart(), "comes facing right");
        play.step(63);
        assertEquals(BossFlyer.WAIT, flyer.getMode());
        assertEquals(1, actor.getAnimation().getPart(), "waits facing left");
        final List<Integer> parts = new ArrayList<>();
        int before = flyer.getMode();
        for (int step = 0; step < 3000 && parts.size() < 8; step++)
        {
            play.step(1);
            final int mode = flyer.getMode();
            if (before == BossFlyer.SLIDE && mode == BossFlyer.WAIT)
            {
                parts.add(Integer.valueOf(actor.getAnimation().getPart()));
            }
            before = mode;
        }
        // Places 118, 208, 118, 208, 298, 208 from an attack to the left of it, 298, 118; 0 is right
        assertEquals(List.of(0, 0, 0, 0, 1, 0, 1, 0), parts);
    }

    /**
     * Test the sway of the flyer: 0, 1, 2, 1, 0, -1, -2, -1 pixels added to its drawn y, one value for 4 steps, 32 steps
     * in all, in every mode; its picture and its box move with it, its place does not.
     */
    @Test
    void testFlyerSway()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.FLYER, 208, 28);
        final BossFlyer flyer = play.getFixture().behaviour(id, BossFlyer.class);
        final Actor actor = play.getActors().get(id);
        play.step(63 + 4);
        assertEquals(BossFlyer.WAIT, flyer.getMode());
        final int[] table =
        {
            0, 1, 2, 1, 0, -1, -2, -1
        };
        final int first = 67;
        for (int step = 0; step < 64; step++)
        {
            final int expected = table[(first + step) % 32 / 4];
            assertEquals(expected, flyer.getSway(), "step " + step);
            assertEquals(-Scale.toMeters(expected), actor.getOffsetY(), 1.0E-9, "drawn lower by the sway");
            assertEquals(278.0, flyer.getY(), 1.0E-9, "its place does not move");
            play.step(1);
        }
    }

    /**
     * Test the statue: it wakes 38 steps, falls 96 pixels in 40 steps by the gravity of 1/8, lands with effect 65 and
     * the earthquake (requirement B17), turns 16 steps; each shot sent back takes a point with effect 66 and a flash of
     * 19 steps without hurting; its 7 points taken, it dies.
     */
    @Test
    void testStatue()
    {
        final PhasedPlay play = new PhasedPlay();
        play.hero(300, 447);
        final long id = play.place(PhasedPlay.STATUE, 200, 287);
        final WallLander statue = play.getFixture().behaviour(id, WallLander.class);
        final Actor actor = play.getActors().get(id);
        assertTrue(actor.has(Actor.DAMAGING), "it hurts from its creation");
        assertFalse(actor.has(Actor.HITABLE), "the sword does nothing to it");
        assertEquals(7, statue.getHitPoints());
        assertEquals(Chunks.MOVE, actor.getAnimation().getChunk(), "the front picture of the statue of the map");
        play.step(38);
        assertEquals(WallLander.FALL, statue.getMode());
        assertEquals(Chunks.MOVE, actor.getAnimation().getChunk(), "the front picture in the fall");
        play.takeEarthquake();
        play.getFixture().takeEvents();
        play.step(39);
        assertEquals(WallLander.FALL, statue.getMode());
        play.step(1);
        assertEquals(WallLander.TURN, statue.getMode(), "40 steps of fall");
        assertEquals(383.0, statue.getY(), 1.0E-9);
        assertTrue(play.takeEarthquake(), "B17: an earthquake at the first landing");
        assertEquals(1, play.getFixture().countEvents(EventKind.SOUND, WallLander.SOUND_LANDING));
        assertEquals(Chunks.TURN, actor.getAnimation().getChunk());
        assertEquals(1, actor.getAnimation().getPart(), "to the right, the hero is right");
        assertEquals(3, actor.getAnimation().getIndex(), "the first turn starts from the front picture");
        play.step(15);
        assertEquals(WallLander.TURN, statue.getMode());
        assertEquals(6, actor.getAnimation().getIndex(), "the side picture: a quarter turn");
        play.step(1);
        assertNotEquals(WallLander.TURN, statue.getMode(), "16 steps the first time");
        play.getFight().hitStatue();
        play.step(1);
        assertEquals(6, statue.getHitPoints());
        assertEquals(WallLander.FLASH, actor.getFlashSteps());
        assertFalse(actor.has(Actor.DAMAGING), "no hurt during the flash");
        play.step(19);
        assertTrue(actor.has(Actor.DAMAGING));
        play.killStatue();
        assertFalse(play.getActors().exists(id));
    }

    /**
     * Test the side of a jump after a shot: the hero in range (92 pixels), the first choice is a shot to the right, the
     * next a jump the way it faces, 64 pixels to the right, even with the hero gone to its left during the shot; never
     * a jump straight up.
     */
    @Test
    void testJumpAfterShot()
    {
        final PhasedPlay play = new PhasedPlay();
        play.hero(300, 447);
        final long id = play.place(PhasedPlay.STATUE, 200, 287);
        final WallLander statue = play.getFixture().behaviour(id, WallLander.class);
        final Actor actor = play.getActors().get(id);
        play.step(38 + 40 + 16);
        assertEquals(WallLander.SHOOT, statue.getMode(), "in range: a shot first");
        play.hero(140, 447);
        play.step(WallLander.SHOOT_STEPS);
        assertEquals(WallLander.JUMP, statue.getMode(), "then a jump");
        assertEquals(Chunks.STAR, actor.getAnimation().getChunk(), "the side picture, no turn from the front");
        assertEquals(0, actor.getAnimation().getPart(), "facing right, the way of the jump");
        int steps = 0;
        while (statue.getMode() == WallLander.JUMP && steps < 200)
        {
            play.step(1);
            steps++;
        }
        assertEquals(200.0 + 64.0, statue.getX(), 1.0, "64 pixels the way of the shot");
    }

    /**
     * Test the jump of the statue: 64 pixels aside at 1 pixel per step, 66 pixels high, the earthquake on landing, 21
     * steps on the ground; and its shot: 2.5 pixels per step towards the hero, sent back by the sword (effect 7, x
     * reversed, y 0), it explodes on the statue, which takes a point.
     */
    @Test
    void testJumpAndShot()
    {
        final PhasedPlay play = new PhasedPlay();
        play.hero(30, 447);
        final long id = play.place(PhasedPlay.STATUE, 200, 287);
        final WallLander statue = play.getFixture().behaviour(id, WallLander.class);
        play.step(38 + 40 + 16);
        assertEquals(WallLander.JUMP, statue.getMode(), "the hero is far: a jump");
        double top = statue.getY();
        int steps = 0;
        play.takeEarthquake();
        while (statue.getMode() == WallLander.JUMP && statue.getY() < 383.0 + 1.0 || steps < 2)
        {
            play.step(1);
            top = Math.min(top, statue.getY());
            steps++;
            if (steps > 100)
            {
                break;
            }
        }
        assertEquals(383.0 - 66.0, top, 0.5, "66 pixels high");
        assertTrue(play.takeEarthquake());
        final long shotStatue = play.place(PhasedPlay.STATUE, 300, 287);
        final long shot = play.place(PhasedPlay.LANDER_SHOT, 360, 300, 2 * ActorUnits.ONE, ActorUnits.ONE);
        play.step(1);
        play.getActors().get(shot).strike(10, Actor.LEFT);
        play.step(1);
        final LanderShot sent = play.getFixture().behaviour(shot, LanderShot.class);
        assertTrue(sent.isSentBack());
        assertEquals(-2 * ActorUnits.ONE, sent.getSpeedX(), "x reversed");
        assertEquals(0, sent.getSpeedY(), "y 0");
        assertTrue(play.getActors().get(shot).has(Actor.DAMAGING), "it still hurts");
        assertFalse(play.getActors().get(shot).has(Actor.HITABLE), "it cannot be hit again");
        final WallLander second = play.getFixture().behaviour(shotStatue, WallLander.class);
        int flight = 0;
        while (play.getActors().exists(shot) && flight < 100)
        {
            play.step(1);
            flight++;
        }
        assertFalse(play.getActors().exists(shot), "exploded on the statue");
        play.step(1);
        assertEquals(6, second.getHitPoints());
    }

    /**
     * Test the 17 speeds of the balls from the seed 37: -145, 398, 524, 179, -579, 309, 0, 263, -259, -522, 0, -434,
     * 345, -525, -340, 322, -468.
     */
    @Test
    void testBallSpeeds()
    {
        final OriginalRandom random = BossRandom.create();
        random.reseed(PhasedBoss.BALL_SEED);
        final List<Integer> speeds = new ArrayList<>();
        for (int i = 0; i < PhasedAttacks.BALL_COUNT; i++)
        {
            speeds.add(Integer.valueOf(PhasedBalls.getSpeed(random.next())));
        }
        assertEquals(List.of(-145, 398, 524, 179, -579, 309, 0, 263, -259, -522, 0, -434, 345, -525, -340, 322, -468),
                     speeds);
    }

    /**
     * Test a ball: the gravity of 5/64 pixel, the bounce at 432 at minus half its speed with effect 2, once; a hit while
     * it rises does nothing; a hit while it falls reverses it and sends it 3 pixels per step the way of the stroke.
     */
    @Test
    void testBall()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BALL, 200, 300, 100);
        final ScatterBall ball = play.getFixture().behaviour(id, ScatterBall.class);
        play.step(10);
        assertEquals(200, ball.getSpeedY());
        play.getActors().get(id).strike(10, Actor.LEFT);
        play.step(1);
        assertEquals(-200 + ScatterBall.GRAVITY, ball.getSpeedY(), "reversed while it falls");
        assertEquals(-ScatterBall.SENT_BACK, ball.getSpeedX());
        play.getActors().get(id).strike(10, Actor.RIGHT);
        play.step(1);
        assertEquals(-200 + 2 * ScatterBall.GRAVITY, ball.getSpeedY(), "nothing while it rises");
        int steps = 0;
        play.getFixture().takeEvents();
        while (!ball.isBounced() && steps < 500)
        {
            play.step(1);
            steps++;
        }
        assertTrue(ball.isBounced());
        assertTrue(ball.getSpeedY() < 0);
        assertEquals(1, play.getFixture().countEvents(EventKind.SOUND, ScatterBall.SOUND_BOUNCE));
        assertTrue(play.getActors().get(id).has(Actor.DAMAGING));
    }

    /**
     * Test a platform: from its place towards its goal (-50, 80) at the aimed speed of 4 pixels per step for distance
     * / 4 = 23 steps, then it stops; it explodes once the demon is no longer in the attack of the platforms.
     */
    @Test
    void testPlatform()
    {
        final PhasedPlay play = new PhasedPlay();
        play.getFight().setState(PhasedBoss.PLATFORMS);
        final long id = play.place(PhasedPlay.PLATFORM, 200, 309, -50, 80);
        final ThrownPlatform platform = play.getFixture().behaviour(id, ThrownPlatform.class);
        assertTrue(play.getActors().get(id).has(Actor.WALKABLE));
        play.step(23);
        assertFalse(platform.isFlying());
        assertEquals(200.0 - 23 * 544 * 256 / 65536.0, platform.getX(), 1.0E-9, "(-50 x 1024 / 94) x 256");
        assertEquals(309.0 + 23 * 871 * 256 / 65536.0, platform.getY(), 1.0E-9, "(80 x 1024 / 94) x 256");
        play.step(10);
        assertEquals(200.0 - 23 * 544 * 256 / 65536.0, platform.getX(), 1.0E-9);
        play.getFight().setState(PhasedBoss.FALL);
        play.step(1);
        assertFalse(play.getActors().exists(id));
    }

    /**
     * Test the whole fight, beaten by scripted hits, with the length of each state at 50 steps: the flyer killed, the
     * statue killed by 7 points, then 204 + 116 + 276 steps to the demon (at x 197, 11 left, 72 up), which stands up
     * with its 8 parts (48 steps), walks 96 pixels right (to 293), jumps (54 steps, 107.5 pixels up), throws 3
     * platforms and 3 homing shots (637 steps), falls (42 steps) with the earthquake, waits 71 steps, walks left to 197,
     * throws 17 balls (248 steps); 5 downward strokes of 60 from 269 points beat it, its palettes 2 to 5 after the
     * first four; other strokes do nothing; then state 12, the pose of 400 steps and the parts exploded.
     */
    @Test
    void testBeaten()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        final Actor actor = play.getActors().get(id);
        play.until(PhasedBoss.RISE, 400);
        assertFalse(boss.hasColours(), "the colours of the stage, the line palette of the lava on the objects");
        play.step(2);
        play.killFlyer(2000);
        play.until(PhasedBoss.WAITING, 100);
        assertTrue(boss.hasColours(), "the palette 0 from the statue on");
        play.killStatue();
        assertEquals(1, play.until(PhasedBoss.STAND, 10));
        assertEquals(0, boss.getPalette(), "the blue statue");
        assertEquals(204, play.until(PhasedBoss.FRONT, 300));
        assertEquals(Chunks.ATCK, actor.getAnimation().getChunk(), "the man walks to the front");
        assertEquals(116, play.until(PhasedBoss.SHAPE, 300));
        assertEquals(1, boss.getPalette());
        assertEquals("gelo", actor.getAnimation().getChunk());
        assertEquals(276, play.until(PhasedBoss.UP, 400));
        assertEquals(197.0, boss.getX(), 1.0E-9);
        assertEquals(368.0 + 29.0 - 72.0, boss.getY(), 1.0E-9);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(place.getX(), place.getPreviousX(), 1.0E-9, "at once, as its picture");
        assertEquals(place.getY(), place.getPreviousY(), 1.0E-9, "at once, as its picture");
        assertTrue(actor.has(Actor.HITABLE) && actor.has(Actor.DAMAGING));
        assertEquals(8, boss.getParts());
    }

    /**
     * Test the attacks of the demon once up: walk, jump, platforms and homing shots, fall, walk back, balls; the walk to
     * the left plays its animation backwards, as the owner's recording of 7_2 shows.
     */
    @Test
    void testBeatenAttacks()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        standUp(play);
        assertEquals(48, play.until(PhasedBoss.WALK, 100));
        assertEquals(Chunks.MOVE, play.getActors().get(id).getAnimation().getChunk());
        assertFalse(play.getActors().get(id).getAnimation().isBackward(), "the walk to the right plays move forwards");
        assertEquals(96, play.until(PhasedBoss.LEAP, 200));
        assertEquals(293.0, boss.getX(), 1.0E-9);
        assertEquals(54, play.until(PhasedBoss.PLATFORMS, 100));
        assertEquals(-107.5, boss.getOffset(), 1.0E-9);
        assertEquals(0, boss.getParts(), "erased at the step 48 of the jump");
        assertEquals(Chunks.STAR,
                     play.getActors().get(id).getAnimation().getChunk(),
                     "the upper body of the demon, its head, not the man");
        assertEquals(637, play.until(PhasedBoss.FALL, 700));
        assertEquals(3, boss.getPlatforms());
        assertEquals(3, boss.getShots());
        play.takeEarthquake();
        int fall = 0;
        while (boss.getOffset() < 0.0)
        {
            play.step(1);
            fall++;
        }
        assertEquals(42 - 1, fall, "42 steps with the step of the end of the attack");
        assertTrue(play.takeEarthquake());
        assertEquals(71, play.until(PhasedBoss.UP, 100));
        play.until(PhasedBoss.WALK, 100);
        assertEquals(Chunks.MOVE, play.getActors().get(id).getAnimation().getChunk());
        assertTrue(play.getActors().get(id).getAnimation().isBackward(), "the walk to the left plays move backwards");
        play.until(PhasedBoss.LEAP, 200);
        assertEquals(197.0, boss.getX(), 1.0E-9, "then to the left");
        assertEquals(248, play.until(PhasedBoss.FALL, 400) - 54);
        assertEquals(17, boss.getBalls());
    }

    /**
     * Test the palette by hit points ("Colours of boss 7": (269 - hit points) / 53 + 1): 1 from 217 to 268 points, 2
     * from 164, 3 from 111, 4 from 58, 5 from 5; 6, a palette the original has not, from 4 to 1.
     */
    @Test
    void testPaletteOfHitPoints()
    {
        final int[] lowest =
        {
            217, 164, 111, 58, 5, 1
        };
        int highest = PhasedBoss.HIT_POINTS - 1;
        for (int i = 0; i < lowest.length; i++)
        {
            assertEquals(i + 1, PhasedColours.getPalette(highest), highest + " points");
            assertEquals(i + 1, PhasedColours.getPalette(lowest[i]), lowest[i] + " points");
            highest = lowest[i] - 1;
        }
    }

    /**
     * Test the colours of boss 7: 0 to 6 always 000 DDC 8A9 665 543 433 222; 7 to 15 those of the stage of 7_2 before
     * the statue, then the palettes 0 to 5 of "Colours of boss 7"; the palette 6 of the 1 to 4 last points keeps the
     * palette 5. The type file maps the colours 1 to 15 of the sheets.
     */
    @Test
    void testColours()
    {
        final int[] colours = new int[BossBody.COLOURS];
        PhasedColours.get(-1, colours);
        assertArrayEquals(new int[]
        {
            0x000, 0xDDC, 0x8A9, 0x665, 0x543, 0x433, 0x222, 0x967, 0x745, 0x534, 0x323, 0x300, 0x572, 0x252, 0xA53, 0x000
        }, colours, "the stage");
        PhasedColours.get(0, colours);
        assertEquals(0x669, colours[7], "the blue statue");
        assertEquals(0x447, colours[8]);
        assertEquals(0x335, colours[9]);
        assertEquals(0xE42, colours[10]);
        PhasedColours.get(1, colours);
        assertArrayEquals(new int[]
        {
            0x880, 0x861, 0x640, 0x420, 0x300, 0x572, 0x252, 0x821, 0x000
        }, Arrays.copyOfRange(colours, 7, 16), "the demon at the front");
        PhasedColours.get(5, colours);
        assertArrayEquals(new int[]
        {
            0xF80, 0xF30, 0xC00, 0x900, 0x400, 0x572, 0x252, 0x811, 0x000
        }, Arrays.copyOfRange(colours, 7, 16), "5 to 57 points");
        final int[] last = new int[BossBody.COLOURS];
        PhasedColours.get(6, last);
        assertArrayEquals(colours, last, "1 to 4 points");
        assertEquals(0x222, last[6]);
    }

    /**
     * Test the sway of the demon: 0 before the demon, then the table of 32 steps, added to the drawn y of the demon.
     */
    @Test
    void testDemonSway()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        play.until(PhasedBoss.RISE, 400);
        assertEquals(0, boss.getSway(), "the figure does not sway");
        standUp(play);
        final Set<Integer> sways = new HashSet<>();
        for (int step = 0; step < 32; step++)
        {
            play.step(1);
            sways.add(Integer.valueOf(boss.getSway()));
            assertEquals(-Scale.toMeters(boss.getSway()), play.getActors().get(id).getOffsetY(), 1.0E-9);
        }
        assertEquals(Set.of(Integer.valueOf(-2),
                            Integer.valueOf(-1),
                            Integer.valueOf(0),
                            Integer.valueOf(1),
                            Integer.valueOf(2)),
                     sways);
    }

    /**
     * Test the death of the demon beaten by 5 downward strokes, then the pose of the end.
     */
    @Test
    void testBeatenHits()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        final Actor actor = play.getActors().get(id);
        standUp(play);
        play.until(PhasedBoss.WALK, 100);
        play.until(PhasedBoss.LEAP, 200);
        play.until(PhasedBoss.PLATFORMS, 100);
        play.until(PhasedBoss.FALL, 700);
        play.takeEarthquake();
        while (boss.getOffset() < 0.0)
        {
            play.step(1);
        }
        play.takeEarthquake();
        play.until(PhasedBoss.UP, 100);
        play.until(PhasedBoss.LEAP, 200);
        play.until(PhasedBoss.FALL, 400);
        play.until(PhasedBoss.WALK, 200);
        play.setFightType(0);
        actor.strike(60, Actor.RIGHT);
        play.step(1);
        assertEquals(269, boss.getHitPoints(), "only the downward stroke of a jump counts");
        play.setFightType(PhasedBoss.DOWNWARD);
        final int[] palettes =
        {
            2, 3, 4, 5
        };
        for (int hit = 0; hit < 5; hit++)
        {
            actor.strike(60, Actor.RIGHT);
            play.step(1);
            if (hit < 4)
            {
                assertEquals(269 - 60 * (hit + 1), boss.getHitPoints());
                assertEquals(palettes[hit], boss.getPalette());
                assertEquals(PhasedBoss.FLASH, actor.getFlashSteps());
                assertFalse(actor.has(Actor.HITABLE), "no hit during the flash");
                play.step(PhasedBoss.FLASH);
                assertTrue(actor.has(Actor.HITABLE));
            }
        }
        assertEquals(PhasedBoss.DEAD, play.getFight().getState());
        assertEquals(5, boss.getHits());
        final BossPart part = BossPart.get(play.getActors());
        assertTrue(part.isVictory());
        assertEquals(PhasedBoss.HAPPY_STEPS, part.getHappy());
        assertTrue(part.takeDefeatSong());
        assertFalse(play.getActors().exists(id));
        assertEquals(0, play.getFixture().count(PhasedPlay.PART));
    }

    /**
     * Play the fight up to the demon standing up, without checking.
     *
     * @param play The play.
     */
    private static void standUp(PhasedPlay play)
    {
        play.until(PhasedBoss.RISE, 400);
        play.step(2);
        play.killFlyer(2000);
        play.until(PhasedBoss.WAITING, 100);
        play.killStatue();
        play.until(PhasedBoss.STAND, 10);
        play.until(PhasedBoss.FRONT, 300);
        play.until(PhasedBoss.SHAPE, 300);
        play.until(PhasedBoss.UP, 400);
    }

    /**
     * Test that the fight type and the strength are those of the hero who strikes, not of the nearest one.
     */
    @Test
    void testStrikerRead()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        final Actor actor = play.getActors().get(id);
        standUp(play);
        play.until(PhasedBoss.WALK, 100);
        play.setFightType(PhasedBoss.DOWNWARD);
        final long nearest = play.getActors().findHero(id);
        final long other = nearest + 1;
        play.setFighter(other);
        actor.strike(60, Actor.RIGHT, nearest);
        play.step(1);
        assertEquals(269, boss.getHitPoints(), "the nearest one gives no downward stroke");
        actor.strike(60, Actor.RIGHT, other);
        play.step(1);
        assertEquals(269 - 60, boss.getHitPoints());
    }

    /**
     * Test that the strength of a hit is read with the fight type, one step after the hit test (bosses.md, "Boss 7: the
     * demon", "When the fight type is read"): a jump stroke of 10 turned into the downward stroke in the step of the hit
     * takes the strength of the downward stroke, 15 with the first sword.
     */
    @Test
    void testStrengthReadAfterHit()
    {
        final PhasedPlay play = new PhasedPlay();
        final long id = play.place(PhasedPlay.BOSS, BOSS_X, BOSS_Y);
        final PhasedBoss boss = play.getFixture().behaviour(id, PhasedBoss.class);
        final Actor actor = play.getActors().get(id);
        standUp(play);
        play.until(PhasedBoss.WALK, 100);
        play.setFightType(PhasedBoss.DOWNWARD);
        play.setStrength(15);
        actor.strike(10, Actor.RIGHT);
        play.step(1);
        assertEquals(269 - 15, boss.getHitPoints(), "15 x sword, not the 10 of the jump stroke");
        assertEquals(1, boss.getHits());
    }
}
