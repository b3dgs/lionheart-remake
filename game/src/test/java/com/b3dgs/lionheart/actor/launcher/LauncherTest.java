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
package com.b3dgs.lionheart.actor.launcher;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.shooter.Shot;
import com.b3dgs.lionheart.actor.shooter.ShooterRegistry;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.sound.SoundBank;

/**
 * Test of the launchers and what they launch (docs/reference/specs/objects-swamp-tower.md, "Type 29: ball launcher" to
 * "Type 33: wall cannon", "Type 43: window man", "Type 44: stone of the window man").
 */
final class LauncherTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the balls. */
    private static final int BALL_ENEMY = 1;
    /** Enemy index of the kettle shots. */
    private static final int ARC_ENEMY = 3;
    /** Enemy index of the cannon shots. */
    private static final int SHOT_ENEMY = 5;
    /** Enemy index of the stones. */
    private static final int STONE_ENEMY = 35;

    /**
     * Make a play with kinds by enemy index.
     *
     * @param kinds The enemy index then the kind, in turn.
     * @return The play.
     */
    private static ActorFixture play(Object... kinds)
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        for (int i = 0; i < kinds.length; i += 2)
        {
            enemies.put((Integer) kinds[i], (ActorKind) kinds[i + 1]);
        }
        return new ActorFixture(1, new ActorSet(enemies, Map.of()));
    }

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
        return flush(play, play.getActors().create(kind, placed, x, top, 0, false));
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
            if (play.getSimulation().getWorld().isAlive(id)
                && actors.get(id).getType() == type
                && !actors.get(id).isErased())
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Make the kind of a ball.
     *
     * @return The kind.
     */
    private static ActorKind ball()
    {
        return ActorFixture.kind(LauncherRegistry.BOUNCING_BALL, 16, 16, 15, "{\"bounceSound\": 30}", "move 1 1 once");
    }

    /**
     * Test the ball launcher ("Type 29"): walkable, its points from parameter 3, the first ball in the second step,
     * then one every parameter 1 + 1 steps, at (x + 8, y) with the speed of parameter 2 and 30 points, sound 28.
     */
    @Test
    void testBallLauncher()
    {
        final ActorKind launcher = ActorFixture.kind(LauncherRegistry.BALL_LAUNCHER,
                                                     32,
                                                     32,
                                                     60,
                                                     "{\"ballEnemy\": 1, \"ballSound\": 28}",
                                                     "star 1 1 once");
        final ActorFixture play = play(Integer.valueOf(29), launcher, Integer.valueOf(BALL_ENEMY), ball());
        final long id = place(play, launcher, 5.0, 8.0, 0, 35, -16, 40);
        final Actor actor = play.getActors().get(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE, actor.getBits());
        assertEquals(40, actor.getHitPoints());
        play.step(1);
        assertEquals(0, find(play, LauncherRegistry.BOUNCING_BALL).size());
        play.step(1);
        final List<Long> balls = find(play, LauncherRegistry.BOUNCING_BALL);
        assertEquals(1, balls.size(), "the first ball in the second step");
        final long ball = balls.get(0).longValue();
        final Transformable place = play.getActors().getTransformable(ball);
        assertEquals(5.0 + Scale.toMeters(8.0), place.getX(), EPSILON);
        assertEquals(8.0, place.getY(), EPSILON);
        assertEquals(-16 * 4096, play.behaviour(ball, BouncingBall.class).getSpeedX());
        assertEquals(30, play.getActors().get(ball).getHitPoints());
        assertEquals(35, play.behaviour(id, BallLauncher.class).getCounter());
        play.step(35);
        assertEquals(1, find(play, LauncherRegistry.BALL_LAUNCHER).size());
        assertEquals(1, find(play, LauncherRegistry.BOUNCING_BALL).size());
        play.step(1);
        assertEquals(2, find(play, LauncherRegistry.BOUNCING_BALL).size(), "one every parameter 1 + 1 steps");
        assertTrue(play.countEvents(EventKind.SOUND, 28) >= 1);
    }

    /**
     * Test the bounce table of the ball (objects-swamp-tower.md, "Type 30: ball"): {@code vx = a k1 + |c| k4}, {@code
     * vy = c k2 + a k3}, the second value of {@code k3} and {@code k4} for the odd slope.
     */
    @Test
    void testBounce()
    {
        assertArrayEquals(new int[]
        {
            65_536, -174_080
        }, BouncingBall.bounce(65_536, 262_144, 0), "flat");
        assertArrayEquals(new int[]
        {
            163_840, -155_648
        }, BouncingBall.bounce(65_536, 262_144, 2), "30 degrees");
        assertArrayEquals(new int[]
        {
            -40_960, -172_032
        }, BouncingBall.bounce(65_536, 262_144, 3), "30 degrees, odd");
        assertArrayEquals(new int[]
        {
            57_344 + 51_200, -152_576 + 16_384
        }, BouncingBall.bounce(65_536, 262_144, 4), "45 degrees");
        assertArrayEquals(new int[]
        {
            53_248 - 25_600, -141_312 - 24_576
        }, BouncingBall.bounce(65_536, 262_144, 7), "60 degrees, odd");
    }

    /**
     * Test the ball ("Type 30"): up 2 pixels per step at the start, a gravity of 8192 to 262,144; on the ground it
     * bounces back up and keeps its x speed on a flat ground; it flashes 15 steps without stopping and explodes
     * without points.
     */
    @Test
    void testBouncingBall()
    {
        final ActorKind kind = ball();
        final ActorFixture play = play(Integer.valueOf(BALL_ENEMY), kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        final long id = place(play, kind, 5.0, 4.0, 0, 16, 30);
        final BouncingBall ball = play.behaviour(id, BouncingBall.class);
        assertEquals(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE, play.getActors().get(id).getBits());
        assertEquals(65_536, ball.getSpeedX());
        assertEquals(-131_072, ball.getSpeedY());
        play.step(1);
        assertEquals(-131_072 + 8192, ball.getSpeedY());
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(5.0 + Scale.toMeters(1.0), place.getX(), EPSILON);
        assertEquals(4.0 + Scale.toMeters(2.0 - 0.125), place.getY(), EPSILON);
        boolean bounced = false;
        int previous = ball.getSpeedY();
        for (int i = 0; i < 100 && !bounced; i++)
        {
            play.step(1);
            bounced = previous > 0 && ball.getSpeedY() < 0;
            previous = ball.getSpeedY();
            assertTrue(ball.getSpeedY() <= 262_144);
        }
        assertTrue(bounced, "it bounces on the ground");
        assertEquals(65_536, ball.getSpeedX(), "a flat ground keeps its speed x");
        assertTrue(place.getY() - Scale.toMeters(15.0) >= 2.0 - EPSILON, "never under the ground");

        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(15, Actor.RIGHT));
        play.step(1);
        assertEquals(15, actor.getHitPoints());
        assertEquals(15, actor.getFlashSteps());
        final double x = place.getX();
        play.step(1);
        assertTrue(place.getX() > x, "it does not stop while it flashes");
        actor.strike(15, Actor.RIGHT);
        play.step(1);
        assertEquals(15, actor.getHitPoints(), "no hit while it flashes");
        play.step(13);
        actor.strike(15, Actor.RIGHT);
        play.step(1);
        assertEquals(0, find(play, LauncherRegistry.BOUNCING_BALL).size(), "explodes without points");

        final long unhitable = place(play, kind, 5.0, 8.0, 0, 16, -1);
        assertFalse(play.getActors().get(unhitable).has(Actor.HITABLE), "negative points: cannot be hit");
    }

    /**
     * Test the kettle ("Type 31"): 25 points, not hurting; the first shots in the second step, then every parameter 1
     * + 1 steps: one to the left from (x, y), one to the right from (x + 24, y), sound 29; the kettle shot ("Type 32")
     * has {@code vx = p1 * 4096}, {@code vy = -(p2 * 2048)}, the gravity 8192 without limit, and explodes on the ground.
     */
    @Test
    void testLidShooter()
    {
        final ActorKind kettle = ActorFixture.kind(LauncherRegistry.LID_SHOOTER,
                                                   32,
                                                   32,
                                                   60,
                                                   "{\"shotEnemy\": 3, \"shotSound\": 29}",
                                                   "atck 1 1 once",
                                                   "atck-2 2 1 loop");
        final ActorKind arc = ActorFixture.kind(LauncherRegistry.ARC_SHOT, 16, 8, 6, null, "move 2 3 loop");
        final ActorFixture play = play(Integer.valueOf(2), kettle, Integer.valueOf(ARC_ENEMY), arc);
        play.solid(0.0, 0.0, 40.0, 2.0);
        final long id = place(play, kettle, 5.0, 4.0, 0, 100, 20, 32);
        assertEquals(Actor.CHECKING | Actor.HITABLE, play.getActors().get(id).getBits());
        play.step(2);
        final List<Long> shots = find(play, LauncherRegistry.ARC_SHOT);
        assertEquals(2, shots.size(), "two shots in the second step");
        final ArcShot left = play.behaviour(shots.get(0).longValue(), ArcShot.class);
        final ArcShot right = play.behaviour(shots.get(1).longValue(), ArcShot.class);
        assertEquals(-20 * 4096, left.getSpeedX());
        assertEquals(20 * 4096, right.getSpeedX());
        assertEquals(-32 * 2048, left.getSpeedY());
        assertEquals(5.0, play.getActors().getTransformable(shots.get(0).longValue()).getX(), EPSILON);
        assertEquals(5.0 + Scale.toMeters(24.0),
                     play.getActors().getTransformable(shots.get(1).longValue()).getX(),
                     EPSILON);
        assertTrue(play.getActors().get(id).getAnimation().getPart() > 0, "the lid up");
        assertFalse(play.getActors().get(shots.get(0).longValue()).isHittable());
        play.step(1);
        assertEquals(-32 * 2048 + 8192, left.getSpeedY(), "its first step is one step later");
        play.step(60);
        assertEquals(0, find(play, LauncherRegistry.ARC_SHOT).size(), "they explode on the ground");
        play.step(39);
        assertEquals(0, find(play, LauncherRegistry.ARC_SHOT).size());
        play.step(1);
        assertEquals(2, find(play, LauncherRegistry.ARC_SHOT).size(), "the next shots 101 steps later");
    }

    /**
     * Test the aim of the wall cannon ("Type 33"): {@code -(((d * speed * 16) / n) << 8)}, {@code n} the whole root;
     * no shot when the distance is 0.
     */
    @Test
    void testWallCannonAim()
    {
        assertArrayEquals(new int[]
        {
            -78_592, -104_704
        }, WallCannon.aim(30, 40, 32));
        assertArrayEquals(new int[]
        {
            25_088, -60_416
        }, WallCannon.aim(-5, 12, 16), "-1280 / 13 = -98 and 3072 / 13 = 236, cut towards 0");
        assertEquals(0, WallCannon.aim(0, 0, 16).length);
        assertArrayEquals(new int[]
        {
            -2, 0xFFFF & -78_592, -2, 0xFFFF & -104_704, 0, 0
        }, WallCannon.shotParams(-78_592, -104_704));
    }

    /**
     * Test the wall cannon ("Type 33"): 25 points; a shot of type 19 from (x + 4, y + 4) aimed at the hero, in the
     * second step, then every parameter 1 + 1 steps; the shot cannot be hit.
     */
    @Test
    void testWallCannon()
    {
        final ActorKind cannon = ActorFixture.kind(LauncherRegistry.WALL_CANNON,
                                                   16,
                                                   16,
                                                   60,
                                                   "{\"shotEnemy\": 5, \"shotSound\": 36}",
                                                   "star 2 4 loop");
        final ActorKind shot = ActorFixture.kind(ShooterRegistry.SHOT, 16, 8, 6, null, "move 2 2 loop");
        final ActorFixture play = play(Integer.valueOf(4), cannon, Integer.valueOf(SHOT_ENEMY), shot);
        final long id = place(play, cannon, 5.0, 8.0, 0, 50, 32);
        play.hero(0, 5.0 + Scale.toMeters(4.0 + 30.0), 8.0 - Scale.toMeters(4.0 + 40.0 + 16.0));
        play.step(2);
        final List<Long> shots = find(play, ShooterRegistry.SHOT);
        assertEquals(1, shots.size());
        final Shot made = play.behaviour(shots.get(0).longValue(), Shot.class);
        assertEquals(-78_592, made.getSpeedX());
        assertEquals(-104_704, made.getSpeedY());
        final Transformable place = play.getActors().getTransformable(shots.get(0).longValue());
        assertEquals(5.0 + Scale.toMeters(4.0), place.getX(), EPSILON);
        assertEquals(8.0 - Scale.toMeters(4.0), place.getY(), EPSILON);
        assertFalse(play.getActors().get(shots.get(0).longValue()).has(Actor.HITABLE), "cannot be hit");
        assertEquals(50, play.behaviour(id, WallCannon.class).getCounter());
        play.step(50);
        assertFalse(find(play, ShooterRegistry.SHOT).stream().anyMatch(made2 -> !made2.equals(shots.get(0))));
        play.step(1);
        assertTrue(find(play, ShooterRegistry.SHOT).stream().anyMatch(made2 -> !made2.equals(shots.get(0))),
                   "the next shot 51 steps later");
    }

    /**
     * Test the window man ("Type 43"): hidden 32 pixels deep, he comes up in 16 steps, throws a stone from (x + 8, y +
     * 17) in the 21st step after, can be hit from the next step for 51 steps, then goes down in 16 steps and waits
     * parameter 1 steps.
     */
    @Test
    void testHidingThrower()
    {
        final ActorKind man = ActorFixture.kind(LauncherRegistry.HIDING_THROWER,
                                                32,
                                                32,
                                                32,
                                                "{\"stoneEnemy\": 35, \"riseSound\": 35}",
                                                "move 1 1 once",
                                                "move-2 1 1 once",
                                                "move-3 1 1 once");
        final ActorKind stone = ActorFixture.kind(LauncherRegistry.THROWN_STONE, 16, 16, 15, null, "move 1 1 once");
        final ActorFixture play = play(Integer.valueOf(34), man, Integer.valueOf(STONE_ENEMY), stone);
        final long id = place(play, man, 5.0, 8.0, 0, 50);
        final Actor actor = play.getActors().get(id);
        final HidingThrower thrower = play.behaviour(id, HidingThrower.class);
        assertEquals(0, actor.getBits(), "no flag at the start");
        assertEquals(8.0 - 2.0, actor.getClip(), EPSILON);
        assertEquals(-2.0, actor.getOffsetY(), EPSILON);
        play.step(1);
        assertEquals(HidingThrower.RISING, thrower.getState());
        play.step(15);
        assertEquals(2, thrower.getLow());
        play.step(1);
        assertEquals(0, thrower.getLow(), "up in 16 steps");
        assertEquals(HidingThrower.UP, thrower.getState());
        play.step(20);
        assertEquals(0, find(play, LauncherRegistry.THROWN_STONE).size());
        play.step(1);
        final List<Long> stones = find(play, LauncherRegistry.THROWN_STONE);
        assertEquals(1, stones.size(), "thrown in the 21st step after");
        final Transformable place = play.getActors().getTransformable(stones.get(0).longValue());
        assertEquals(5.0 + Scale.toMeters(8.0), place.getX(), EPSILON);
        assertEquals(8.0 - Scale.toMeters(17.0), place.getY(), EPSILON);
        assertFalse(actor.has(Actor.HITABLE));
        play.step(1);
        assertTrue(actor.has(Actor.HITABLE), "hit-able from the next step");
        play.step(50);
        assertTrue(actor.has(Actor.HITABLE));
        play.step(1);
        assertFalse(actor.has(Actor.HITABLE), "for 51 steps");
        assertEquals(HidingThrower.LOWERING, thrower.getState());
        play.step(16);
        assertEquals(32, thrower.getLow());
        assertEquals(HidingThrower.DOWN, thrower.getState());
        play.step(50);
        assertEquals(HidingThrower.DOWN, thrower.getState());
        play.step(1);
        assertEquals(HidingThrower.RISING, thrower.getState(), "after parameter 1 steps");
    }

    /**
     * Test the stone of the window man ("Type 44"): 15 points, up 2 pixels per step at the start, a gravity of 8192 to
     * 262,144, straight down; it explodes on the ground.
     */
    @Test
    void testThrownStone()
    {
        final ActorKind stone = ActorFixture.kind(LauncherRegistry.THROWN_STONE, 16, 16, 15, null, "move 1 1 once");
        final ActorFixture play = play(Integer.valueOf(STONE_ENEMY), stone);
        play.solid(0.0, 0.0, 40.0, 2.0);
        final long id = place(play, stone, 5.0, 6.0, 0);
        final Actor actor = play.getActors().get(id);
        final ThrownStone thrown = play.behaviour(id, ThrownStone.class);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, actor.getBits());
        play.step(1);
        assertEquals(-131_072 + 8192, thrown.getSpeedY());
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(5.0, place.getX(), EPSILON);
        for (int i = 0; i < 80; i++)
        {
            play.step(1);
            assertTrue(thrown.getSpeedY() <= 262_144);
        }
        assertEquals(0, find(play, LauncherRegistry.THROWN_STONE).size(), "it explodes on the ground");
    }

    /**
     * Test the effect of a bounce of the ball of each world (objects-swamp-tower.md, "Type 30: ball", point 4): 30 in
     * world 3, 41 in world 4, 72 in world 8, each in the sounds of its world.
     */
    @Test
    void testBounceSoundOfEachWorld()
    {
        final Resources resources = Game.createResources();
        final SoundBank bank = SoundBank.load(resources);
        final Map<String, Integer> sounds = Map.of("world-3/sprites/bouncing-ball", Integer.valueOf(30),
                                                   "world-4/sprites/bouncing-ball", Integer.valueOf(41),
                                                   "world-4/sprites/bouncing-ball-2", Integer.valueOf(41),
                                                   "world-4/sprites/bouncing-ball-3", Integer.valueOf(41),
                                                   "world-8/sprites/bouncing-ball", Integer.valueOf(72));
        for (final Map.Entry<String, Integer> entry : sounds.entrySet())
        {
            final ActorTypeFile file = ActorTypeFile.load(resources,
                                                          new ResourceKey("worlds/" + entry.getKey() + "-type.json"));
            final int sound = new Configuration(file.values().asObject()).getInt(BouncingBall.BOUNCE_SOUND);
            assertEquals(entry.getValue().intValue(), sound, entry.getKey());
            final String module = entry.getKey().substring("world-".length(), "world-".length() + 1) + "-x";
            assertTrue(bank.get(module, sound).isAudible(), () -> entry.getKey() + " heard in " + module);
        }
    }
}
