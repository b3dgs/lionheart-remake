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
package com.b3dgs.lionheart.actor.chain;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the chains (docs/reference/specs/objects-swamp-tower.md, "Root and sine", "Type 34: rotating fire chain",
 * "Placing a chain", "Types 35 and 37: links of a turning chain", "Type 36: swinging platform or ball").
 */
final class ChainTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the fire balls. */
    private static final int BALL_ENEMY = 23;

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
     * Make the kind of a link of type 37.
     *
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @return The kind.
     */
    private static ActorKind link(int width, int height)
    {
        return ActorFixture.kind(ChainRegistry.CHAIN_END, width, height, 0, null, "move 1 1 once");
    }

    /**
     * Make a play of a swinging platform, with the roles of its links.
     *
     * @param swing The kind of the swinging platform.
     * @return The play.
     */
    private static ActorFixture swingPlay(ActorKind swing)
    {
        final Map<String, ActorKind> roles = new HashMap<>();
        roles.put(SwingingPlatform.ROLE_CHAIN, link(16, 16));
        roles.put(SwingingPlatform.ROLE_BALL, link(32, 32));
        roles.put(SwingingPlatform.ROLE_END, link(32, 16));
        roles.put(SwingingPlatform.ROLE_PLATFORM, link(32, 16));
        return new ActorFixture(1, new ActorSet(Map.of(Integer.valueOf(24), swing), roles));
    }

    /**
     * Make the kind of a swinging platform.
     *
     * @return The kind.
     */
    private static ActorKind swing()
    {
        return ActorFixture.kind(ChainRegistry.SWINGING_PLATFORM, 16, 16, 0, "{\"limitSound\": 34}", "star 1 1 once");
    }

    /**
     * Test the placing of a chain ("Placing a chain"): angle 0 above the centre, 128 on the right, 256 below, 384 on
     * the left; the products round down.
     */
    @Test
    void testPlace()
    {
        assertArrayEquals(new int[]
        {
            100, 88
        }, Chains.place(100, 100, 12, 0));
        assertArrayEquals(new int[]
        {
            112, 100
        }, Chains.place(100, 100, 12, 128));
        assertArrayEquals(new int[]
        {
            100, 112
        }, Chains.place(100, 100, 12, 256));
        assertArrayEquals(new int[]
        {
            88, 100
        }, Chains.place(100, 100, 12, 384));
        assertArrayEquals(new int[]
        {
            108, 91
        }, Chains.place(100, 100, 12, 64), "139,020 >> 14 = 8, -139,020 >> 14 = -9");
    }

    /**
     * Test the reach of the chains beyond their record: the rotating chain 12 + (n - 1) x distance + the size of a
     * ball, the swinging platform 8 + links x distance + the size of its end piece; the factories of the registry give
     * them to the spawn.
     */
    @Test
    void testReach()
    {
        final ActorKind chain = ActorFixture.kind(ChainRegistry.ROTATING_CHAIN,
                                                  16,
                                                  16,
                                                  15,
                                                  "{\"ballEnemy\": 23}",
                                                  "star 1 1 once");
        final ActorKind ball = ActorFixture.kind(ChainRegistry.CHAIN_BALL, 16, 16, 0, null, "move 3 5 loop");
        final ActorSet chains = new ActorSet(Map.of(Integer.valueOf(22), chain, Integer.valueOf(BALL_ENEMY), ball),
                                             Map.of());
        final PlacedArea area = new PlacedArea(10.0, 7.0, 1.0, 1.0);
        assertEquals(Scale.toMeters(12 + 14 + 16),
                     RotatingChain.getReach(new Placed(1, 22, 34, area, 0, 0, 0, new int[] { 128, 14, 2 }), chains),
                     EPSILON);
        assertEquals(0.0, RotatingChain.getReach(new Placed(1, 22, 34, area, 0, 0, 0, new int[] { 128, 14, 0 }), chains), EPSILON);

        final ActorSet swings = swingPlay(swing()).getActors().getSet();
        assertEquals(Scale.toMeters(8 + 5 * 10 + 32),
                     SwingingPlatform.getReach(new Placed(1, 24, 36, area, 0, 0, 0, new int[] { 0, 0, 16, 10, 0, 5 }), swings),
                     EPSILON);
        assertEquals(Scale.toMeters(8 + 3 * 12 + 32),
                     SwingingPlatform.getReach(new Placed(1,
                                                          24,
                                                          36,
                                                          area,
                                                          0,
                                                          0,
                                                          SwingingPlatform.BALL,
                                                          new int[] { 0, 0, 16, 12, 0, 3 }),
                                               swings),
                     EPSILON);

        final ChainRegistry registry = new ChainRegistry();
        final Placed swingRecord = new Placed(1, 24, 36, area, 0, 0, 0, new int[] { 0, 0, 16, 10, 2, 5 });
        assertEquals(SwingingPlatform.getReach(swingRecord, swings),
                     registry.getFactories()
                             .get(Integer.valueOf(ChainRegistry.SWINGING_PLATFORM))
                             .getReach()
                             .applyAsDouble(swingRecord, swings),
                     EPSILON);
    }

    /**
     * Test the rotating fire chain ("Type 34"): in its first step it creates parameter 3 fire balls at the centre (x, y
     * - 4), radius 12 + i x parameter 2, a chain never removed for its distance; the angle moves by parameter 1 x 16
     * per step, 4 bits of fraction, masked with 8191; the balls go to their targets in their own step and hurt.
     */
    @Test
    void testRotatingChain()
    {
        final ActorKind chain = ActorFixture.kind(ChainRegistry.ROTATING_CHAIN,
                                                  16,
                                                  16,
                                                  15,
                                                  "{\"ballEnemy\": 23}",
                                                  "star 1 1 once");
        final ActorKind ball = ActorFixture.kind(ChainRegistry.CHAIN_BALL, 16, 16, 0, null, "move 3 5 loop");
        final ActorFixture play = new ActorFixture(1,
                                                   new ActorSet(Map.of(Integer.valueOf(22),
                                                                       chain,
                                                                       Integer.valueOf(BALL_ENEMY),
                                                                       ball),
                                                                Map.of()));
        final long id = place(play, chain, 10.0, 8.0, 0, 128, 14, 2);
        assertFalse(play.getActors().get(id).isHittable(), "it cannot be destroyed");
        play.step(1);
        final RotatingChain rotating = play.behaviour(id, RotatingChain.class);
        assertEquals(128 * 16 & 8191, rotating.getAngle(), "the first angle used is already parameter 1");
        final long[] balls = rotating.getBalls();
        assertEquals(2, balls.length);
        assertEquals(balls[0], play.getActors().get(id).getChainNext());
        assertEquals(balls[1], play.getActors().get(balls[0]).getChainNext());
        assertEquals(World.NO_OBJECT, play.getActors().get(balls[1]).getChainNext());
        final ChainLink second = play.behaviour(balls[1], ChainLink.class);
        assertEquals(12 + 14, second.getRadius());
        assertEquals(160, second.getCentreX());
        assertEquals(-128 - 4, second.getCentreY());
        assertEquals(160 + 26, second.getTargetX(), "angle 128: on the right");
        assertEquals(-132, second.getTargetY());
        final Actor first = play.getActors().get(balls[0]);
        assertTrue(first.has(Actor.CHAIN));
        assertTrue(first.has(Actor.DAMAGING));
        play.step(3);
        assertEquals(0, rotating.getAngle(), "128 units a step: a quarter of a turn");
        final Transformable place = play.getActors().getTransformable(balls[1]);
        assertEquals(Scale.toMeters(160.0), place.getX(), EPSILON, "angle 0: above");
        assertEquals(-Scale.toMeters(-132.0 - 26.0), place.getY(), EPSILON);

        final long back = place(play, chain, 10.0, 8.0, 0, -6, 14, 1);
        play.step(1);
        assertEquals(8192 - 96, play.behaviour(back, RotatingChain.class).getAngle(), "a negative speed wraps");
    }

    /**
     * Test the speed of a swinging platform (points 3 to 7): gravity 6144 towards 256; mode 2 with its friction of 512
     * above 131,072 and the pumping of a kneeling hero (10,240 for a descent, 9472 for a climb, with the rounding of
     * the whole part); the limit of 524,288.
     */
    @Test
    void testAccelerate()
    {
        assertEquals(131_072, SwingingPlatform.accelerate(131_072, 100, SwingingPlatform.CONSTANT, false));
        assertEquals(524_288, SwingingPlatform.accelerate(600_000, 100, SwingingPlatform.CONSTANT, false));
        assertEquals(6144, SwingingPlatform.accelerate(0, 200, SwingingPlatform.GRAVITY, false));
        assertEquals(-6144, SwingingPlatform.accelerate(0, 300, SwingingPlatform.GRAVITY, false));
        assertEquals(100, SwingingPlatform.accelerate(100, 256, SwingingPlatform.GRAVITY, false));
        assertEquals(199_488, SwingingPlatform.accelerate(200_000, 256, SwingingPlatform.PUMP, false), "friction");
        assertEquals(65_536 + 10_240, SwingingPlatform.accelerate(65_536, 200, SwingingPlatform.PUMP, true));
        assertEquals(65_536 - 9472, SwingingPlatform.accelerate(65_536, 300, SwingingPlatform.PUMP, true));
        assertEquals(32_768 + 9472,
                     SwingingPlatform.accelerate(32_768, 200, SwingingPlatform.PUMP, true),
                     "a slow descent counts as a climb");
        assertEquals(-32_768 - 10_240, SwingingPlatform.accelerate(-32_768, 300, SwingingPlatform.PUMP, true));
        assertEquals(-524_288, SwingingPlatform.accelerate(-524_000, 300, SwingingPlatform.PUMP, false));
    }

    /**
     * Test a swinging platform ("Type 36"): parameter 6 links at the centre (x, y), radius 8 + i x parameter 4; the
     * platform at (x - 8, y), radius 8 + parameter 6 x parameter 4, walkable; the angle moves by the speed, parameter 3
     * x 4096; at a limit the speed is negated and the angle set to the limit, sound 34 even out of the screen.
     */
    @Test
    void testSwingingPlatform()
    {
        final ActorKind kind = swing();
        final ActorFixture play = swingPlay(kind);
        final long id = place(play, kind, 10.0, 8.0, 0, 100, 110, 64, 16, SwingingPlatform.CONSTANT, 2);
        final SwingingPlatform swing = play.behaviour(id, SwingingPlatform.class);
        assertEquals(100 << 16, swing.getAngle());
        assertEquals(64 * 4096, swing.getSpeed());
        play.step(1);
        assertEquals(104 << 16, swing.getAngle());
        final long[] parts = swing.getParts();
        assertEquals(3, parts.length);
        final ChainLink end = play.behaviour(parts[2], ChainLink.class);
        assertEquals(8 + 2 * 16, end.getRadius());
        assertEquals(160 - 8, end.getCentreX());
        assertEquals(-128, end.getCentreY());
        assertEquals(Actor.CHECKING | Actor.WALKABLE | Actor.CHAIN, play.getActors().get(parts[2]).getBits());
        assertEquals(0, play.getActors().get(parts[0]).getBits() & ~Actor.CHAIN, "a link has no bit of its own");
        assertEquals(8 + 16, play.behaviour(parts[1], ChainLink.class).getRadius());
        assertEquals(Chains.place(152, -128, 40, 104)[0], end.getTargetX());
        play.takeEvents();
        play.step(2);
        assertEquals(110 << 16, swing.getAngle(), "the angle at the limit");
        assertEquals(-64 * 4096, swing.getSpeed(), "the speed negated");
        assertEquals(1, play.countEvents(EventKind.SOUND, 34));
        play.step(3);
        assertEquals(100 << 16, swing.getAngle());
        assertEquals(64 * 4096, swing.getSpeed());

        final long ball = place(play, kind, 10.0, 8.0, SwingingPlatform.BALL, 0, 0, 32, 16, 0, 1);
        play.step(1);
        final long[] ballParts = play.behaviour(ball, SwingingPlatform.class).getParts();
        final ChainLink piece = play.behaviour(ballParts[1], ChainLink.class);
        assertEquals(8 + 16 + 4, piece.getRadius(), "R + 4");
        assertEquals(160 - 8, piece.getCentreX());
        assertEquals(-128 - 8, piece.getCentreY());
        assertEquals(Actor.CHECKING | Actor.DAMAGING | Actor.CHAIN, play.getActors().get(ballParts[1]).getBits());
    }

    /**
     * Test the gravity and the pumping of a swinging platform: it swings back towards 256; in mode 2 a hero who kneels
     * on the end piece changes the gravity (the play gives the test of the kneeling).
     */
    @Test
    void testSwingGravity()
    {
        final ActorKind kind = swing();
        final ActorFixture play = swingPlay(kind);
        final long id = place(play, kind, 10.0, 8.0, 0, 200, 200, 0, 16, SwingingPlatform.GRAVITY, 3);
        final SwingingPlatform swing = play.behaviour(id, SwingingPlatform.class);
        play.step(1);
        assertEquals(6144, swing.getSpeed());
        int highest = 0;
        for (int i = 0; i < 400; i++)
        {
            play.step(1);
            highest = Math.max(highest, swing.getAngle() >> 16);
        }
        assertTrue(highest > 256, "it swings past the bottom");
        assertTrue(highest <= 320, "about as high as its start on the other side");
    }

    /**
     * Test the hero on the end piece of a platform of mode 2 (point 5), across the hero and the object: standing on it
     * he is seen by the platform; kneeling, he changes its gravity (9472 for a climb instead of 6144), the play giving
     * the test of the kneeling.
     */
    @Test
    void testPumpWithHero()
    {
        final ActorKind kind = swing();
        final ActorFixture play = swingPlay(kind);
        final long id = place(play, kind, 10.0, 8.0, 0, 200, 200, 0, 16, SwingingPlatform.PUMP, 1);
        final SwingingPlatform swing = play.behaviour(id, SwingingPlatform.class);
        play.step(1);
        assertEquals(6144, swing.getSpeed(), "nobody on it");
        final long end = swing.getParts()[1];
        HeroSight.get(play.getActors()).setLook(new Kneeling());
        for (int i = 0; i < 3; i++)
        {
            play.hero(0, play.getActors().getCenterX(end), play.getActors().getTop(end));
            play.step(1);
        }
        assertTrue(play.getActors().get(end).getContacts().isStoodOn(), "the hero stands on the end piece");
        final int before = swing.getSpeed();
        play.hero(0, play.getActors().getCenterX(end), play.getActors().getTop(end));
        play.step(1);
        final int whole = swing.getAngle() >> 16;
        assertEquals(SwingingPlatform.fall(before, whole, SwingingPlatform.pump(before, whole)),
                     swing.getSpeed(),
                     "his kneeling pumps");
    }

    /**
     * The look of a hero who kneels.
     */
    private static final class Kneeling implements HeroLook
    {
        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return 0;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }

        @Override
        public boolean isKneeling(long hero)
        {
            return true;
        }
    }
}
