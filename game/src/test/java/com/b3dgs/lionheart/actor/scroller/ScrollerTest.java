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
package com.b3dgs.lionheart.actor.scroller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.shooter.ShotField;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the flyers of the ride (docs/reference/specs/objects-castle-flight.md, "83 ReitFlugi1", "84 ReitFlugi2", "85
 * DragonBall"): their speeds are relative to the screen, the forced scrolling of 3 pixels per step added.
 */
final class ScrollerTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Forced scrolling of the ride, 16.16: 3 pixels per step. */
    private static final int FORCE = 3 << 16;
    /** Enemy index of the balls of type 85. */
    private static final int BALL_ENEMY = 33;
    /** Enemy index of the shots of type 19. */
    private static final int SHOT_ENEMY = 29;
    /** Enemy index of the blasts of type 70. */
    private static final int BLAST_ENEMY = 19;

    /**
     * Make a play with kinds by enemy index, the ride scrolling.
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
        final ActorFixture play = new ActorFixture(1, new ActorSet(enemies, Map.of()));
        ShotField.get(play.getActors()).setForceX(FORCE);
        return play;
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
     * Make the kind of a ball of type 85.
     *
     * @return The kind.
     */
    private static ActorKind ball()
    {
        return ActorFixture.kind(ScrollerRegistry.DROPPED_BALL,
                                 16,
                                 16,
                                 0,
                                 "{\"blastEnemy\": 19, \"blastSound\": 12}",
                                 "move 1 1 loop");
    }

    /**
     * Make the kind of a blast of type 70.
     *
     * @return The kind.
     */
    private static ActorKind blast()
    {
        return ActorFixture.kind(70, 32, 32, 0, null, "move 32 1 once");
    }

    /**
     * Get the move of a step, pixels.
     *
     * @param play The play.
     * @param place The place.
     * @return The move x and y, pixels, to the right and up.
     */
    private static double[] move(ActorFixture play, Transformable place)
    {
        final double x = place.getX();
        final double y = place.getY();
        play.step(1);
        return new double[]
        {
            Scale.toPixels(place.getX() - x), Scale.toPixels(place.getY() - y)
        };
    }

    /**
     * Test the aiming flyer ("83 ReitFlugi1"): it flies to (x + p3, y + p4) at 4 pixels per step for {@code dist >> 2}
     * + 1 steps, then 1 pixel to the left drops a ball at once and one every p2 + 1 steps, p1 balls, then leaves 2 to the
     * left and 2 up; removed once x + 50 is left of the screen.
     */
    @Test
    void testAimingFlyer()
    {
        final ActorKind flyer = ActorFixture.kind(ScrollerRegistry.AIMING_FLYER,
                                                  32,
                                                  32,
                                                  0,
                                                  "{\"ballEnemy\": 33, \"ballSound\": 49}",
                                                  "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.AIMING_FLYER),
                                       flyer,
                                       Integer.valueOf(BALL_ENEMY),
                                       ball(),
                                       Integer.valueOf(BLAST_ENEMY),
                                       blast());
        final long id = place(play, flyer, 5.0, 10.0, 2, 10, 40, 0);
        final AimingFlyer behaviour = play.behaviour(id, AimingFlyer.class);
        final Transformable place = play.getActors().getTransformable(id);
        assertEquals(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING, play.getActors().get(id).getBits());

        assertArrayEquals(new double[]
        {
            7.0, 0.0
        }, move(play, place), EPSILON, "4 pixels aimed, 3 of the scrolling");
        play.step(9);
        assertEquals(AimingFlyer.ARRIVE, behaviour.getPhase());
        play.takeEvents();
        assertArrayEquals(new double[]
        {
            7.0, 0.0
        }, move(play, place), EPSILON);
        assertEquals(AimingFlyer.ATTACK, behaviour.getPhase(), "40 pixels: 11 steps");
        assertEquals(0, behaviour.getShots());

        assertArrayEquals(new double[]
        {
            2.0, 0.0
        }, move(play, place), EPSILON, "1 to the left of the screen");
        assertEquals(1, behaviour.getShots(), "a ball at once");
        assertEquals(1, play.countEvents(EventKind.SOUND, 49));
        assertEquals(1, play.count(ScrollerRegistry.DROPPED_BALL));
        play.step(10);
        assertEquals(1, behaviour.getShots());
        play.step(1);
        assertEquals(2, behaviour.getShots(), "the next one p2 + 1 steps later");
        assertEquals(AimingFlyer.LEAVE, behaviour.getPhase(), "p1 balls");
        assertArrayEquals(new double[]
        {
            1.0, 2.0
        }, move(play, place), EPSILON, "2 to the left, 2 up");

        play.getActors().getGround().setScreenX(place.getX() + Scale.toMeters(51.0));
        play.step(1);
        assertEquals(0, play.count(ScrollerRegistry.AIMING_FLYER), "x + 50 left of the screen: removed");
    }

    /**
     * Test the circling shooter ("84 ReitFlugi2"): to the right if its record is left of the hero, 2 pixels forward
     * while p1 - 2 per step is not below 0, then p6 shots, one at once and one every p5 + 1 steps, the angle turned by
     * p3 each time, then 2 pixels forward again.
     */
    @Test
    void testCirclingShooter()
    {
        final ActorKind shooter = ActorFixture.kind(ScrollerRegistry.CIRCLING_SHOOTER,
                                                    16,
                                                    16,
                                                    0,
                                                    "{\"shotEnemy\": 29, \"shotSound\": 48}",
                                                    "move 1 1 loop",
                                                    "move-2 1 1 loop");
        final ActorKind shot = ActorFixture.kind(19, null, "move 1 1 loop");
        final ActorFixture play = play(Integer.valueOf(ScrollerRegistry.CIRCLING_SHOOTER),
                                       shooter,
                                       Integer.valueOf(SHOT_ENEMY),
                                       shot);
        play.hero(0, 15.0, 2.0);
        final long id = place(play, shooter, 5.0, 10.0, 10, 0, 2048, 32, 4, 3);
        final CirclingShooter behaviour = play.behaviour(id, CirclingShooter.class);
        final Transformable place = play.getActors().getTransformable(id);

        assertArrayEquals(new double[]
        {
            5.0, 0.0
        }, move(play, place), EPSILON, "2 forward to the right, 3 of the scrolling");
        assertEquals(0, play.getActors().get(id).getAnimation().getPart());
        play.step(4);
        assertEquals(CirclingShooter.FLY, behaviour.getPhase());
        play.takeEvents();
        assertArrayEquals(new double[]
        {
            3.0, 0.0
        }, move(play, place), EPSILON, "the distance below 0: still on the screen");
        assertEquals(CirclingShooter.ATTACK, behaviour.getPhase());
        assertEquals(2, behaviour.getShots(), "the first shot at once");
        assertEquals(2048, behaviour.getAngle());
        assertEquals(1, play.countEvents(EventKind.SOUND, 48));
        play.step(4);
        assertEquals(2, behaviour.getShots());
        play.step(1);
        assertEquals(1, behaviour.getShots(), "p5 + 1 steps later");
        play.step(5);
        assertEquals(0, behaviour.getShots());
        assertEquals(CirclingShooter.LEAVE, behaviour.getPhase());
        assertEquals(6144, behaviour.getAngle());
        assertEquals(3, play.count(19));
        assertArrayEquals(new double[]
        {
            5.0, 0.0
        }, move(play, place), EPSILON, "forward again");

        final long left = place(play, shooter, 18.0, 10.0, 10, 0, 0, 32, 4, 1);
        play.step(1);
        assertEquals(1, play.getActors().get(left).getAnimation().getPart(), "left of the hero: second animation");
    }

    /**
     * Test the speeds of the shots of type 84: {@code (table x p4) >> 2}, the sign of the sine changed, so the stored
     * speeds are to the left and up: 0 is up, 128 right, 256 down, 384 left.
     */
    @Test
    void testShotSpeed()
    {
        assertArrayEquals(new int[]
        {
            0, 131_072
        }, CirclingShooter.shotSpeed(0, 32), "up");
        assertArrayEquals(new int[]
        {
            -131_072, 0
        }, CirclingShooter.shotSpeed(128, 32), "right");
        assertArrayEquals(new int[]
        {
            0, -131_072
        }, CirclingShooter.shotSpeed(256, 32), "down");
        assertArrayEquals(new int[]
        {
            131_072, 0
        }, CirclingShooter.shotSpeed(384, 32), "left");
    }

    /**
     * Test the dropped ball ("85 DragonBall"): 2 pixels to the left of the screen, a fall of 0.125 more per step up to
     * 4; a blast of type 70 at (x - 8, y - 16) on the ground of the ride, sound 12; a hit makes it explode; its contact
     * does not hurt.
     */
    @Test
    void testDroppedBall()
    {
        final ActorKind ball = ball();
        final ActorFixture play = play(Integer.valueOf(BALL_ENEMY),
                                       ball,
                                       Integer.valueOf(BLAST_ENEMY),
                                       blast());
        play.getActors().getGround().setRide(2.0);
        final long id = place(play, ball, 5.0, 8.0);
        assertEquals(Actor.CHECKING | Actor.HITABLE, play.getActors().get(id).getBits(), "contact does not hurt");
        final DroppedBall behaviour = play.behaviour(id, DroppedBall.class);
        final Transformable place = play.getActors().getTransformable(id);

        assertArrayEquals(new double[]
        {
            1.0, -0.125
        }, move(play, place), EPSILON);
        play.step(40);
        assertEquals(4 << 16, behaviour.getSpeedY(), "at most 4");
        int steps = 0;
        while (play.count(ScrollerRegistry.DROPPED_BALL) > 0 && steps < 100)
        {
            play.step(1);
            steps++;
        }
        assertEquals(0, play.count(ScrollerRegistry.DROPPED_BALL));
        assertEquals(1, play.count(70), "a blast on the ground");
        assertEquals(1, play.countEvents(EventKind.SOUND, 12));

        final long hit = place(play, ball, 5.0, 8.0);
        play.getActors().get(hit).setHitPoints(1);
        play.getActors().get(hit).strike(1, Actor.RIGHT);
        play.step(1);
        assertEquals(0, play.count(ScrollerRegistry.DROPPED_BALL), "a hit: explosion");
        assertEquals(1, play.count(70), "no blast");
    }
}
