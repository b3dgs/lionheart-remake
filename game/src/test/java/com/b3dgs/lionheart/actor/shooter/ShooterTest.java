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
package com.b3dgs.lionheart.actor.shooter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test of the shooters and their shots (docs/reference/specs/objects-swamp-tower.md, "Type 18: shooting pod and
 * cannon", "Type 19: shot", "Type 20: wasp nest", "Type 21: jumping shooter").
 */
final class ShooterTest
{
    /** Tolerance of the positions. */
    private static final double EPSILON = 1.0E-6;
    /** Enemy index of the shots of the tests. */
    private static final int SHOT_ENEMY = 22;
    /** Values of the pod of world 1. */
    private static final String POD = "{\"shotEnemy\": 22, \"shotSound\": 16,"
                                      + " \"shotX\": [-1, 2, 6, 10, 15, 20, 24, 25],"
                                      + " \"shotY\": [13, 14, 15, 16, 16, 15, 14, 13]}";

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
     * Make a shot kind.
     * 
     * @return The kind.
     */
    private static ActorKind shot()
    {
        return ActorFixture.kind(ShooterRegistry.SHOT, 16, 16, 0, null, "move 2 2 loop");
    }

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
     * Find the shots alive.
     * 
     * @param play The play.
     * @return The shots.
     */
    private static List<Long> shots(ActorFixture play)
    {
        final List<Long> found = new ArrayList<>();
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id)
                && actors.get(id).getType() == ShooterRegistry.SHOT
                && !actors.get(id).isErased())
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Test the phase of the pod ("Type 18", points 3 to 5): {@code r = dx * 100 / dy} against 19, 41, 67, 100, with
     * the side; the low word of the product when the quotient exceeds a word.
     */
    @Test
    void testTimedShooterPhase()
    {
        assertEquals(4, TimedShooter.getPhase(0, 0, 4, 100), "nearly under, right");
        assertEquals(7, TimedShooter.getPhase(0, 0, 1000, 40), "far right");
        assertEquals(3, TimedShooter.getPhase(0, 0, 3, 100), "nearly under, left");
        assertEquals(0, TimedShooter.getPhase(0, 0, -1000, 40), "far left");
        assertEquals(5, TimedShooter.getPhase(0, 0, 4 + 30, 130), "r = 30");
        assertEquals(4_464, TimedShooter.getRatio(700, 1), "70,000 does not hold in a word");
        assertEquals(67, TimedShooter.getRatio(67, 100));
    }

    /**
     * Test the pod shooting ("Type 18"): the first shot in the first step, then one every parameter 1 steps, at the
     * place of its phase, with the speeds {@code (h * v / 100) * 656} and {@code (-100 * v / 100) * 656}, sound 16.
     */
    @Test
    void testTimedShooterShoots()
    {
        final ActorKind pod = ActorFixture.kind(ShooterRegistry.TIMED_SHOOTER,
                                                32,
                                                32,
                                                0,
                                                POD,
                                                "move 1 1 once",
                                                "move-2 1 1 once",
                                                "move-3 1 1 once",
                                                "move-4 1 1 once",
                                                "move-5 1 1 once",
                                                "move-6 1 1 once",
                                                "move-7 1 1 once",
                                                "move-8 1 1 once",
                                                "dead 1 1 once");
        final ActorFixture play = play(Integer.valueOf(18), pod, Integer.valueOf(SHOT_ENEMY), shot());
        play.hero(0, 5.0 + Scale.toMeters(20.0), -50.0);
        final Placed placed = new Placed(7, 18, 18, new PlacedArea(5.0, 10.0, 2.0, 2.0), 0, 0, 0, new int[]
        {
            150, 100, 15
        });
        final long id = flush(play, play.getActors().create(pod, placed, 5.0, 12.0, 0, false));
        final Actor actor = play.getActors().get(id);
        assertEquals(15, actor.getHitPoints());
        play.step(1);
        assertEquals(4, play.behaviour(id, TimedShooter.class).getPhase());
        final List<Long> first = shots(play);
        assertEquals(1, first.size(), "the first shot in the first step");
        final Shot shot = play.behaviour(first.get(0).longValue(), Shot.class);
        assertEquals(-15 * 656, shot.getSpeedX());
        assertEquals(-100 * 656, shot.getSpeedY());
        final Transformable place = play.getSimulation().getTransformables().get(first.get(0).longValue());
        assertEquals(5.0 + Scale.toMeters(15.0), place.getX(), EPSILON);
        assertEquals(12.0 - Scale.toMeters(16.0), place.getY(), EPSILON);
        assertEquals(0, play.countEvents(EventKind.SOUND, 16), "not visible before its first step");
        play.step(149);
        assertEquals(1, shots(play).size());
        play.step(1);
        assertEquals(2, shots(play).size(), "the next one 150 steps later");
        assertEquals(1, play.countEvents(EventKind.SOUND, 16));

        assertTrue(actor.strike(15, Actor.RIGHT));
        play.step(7);
        final TimedShooter shooter = play.behaviour(id, TimedShooter.class);
        assertTrue(shooter.isStump());
        assertEquals(0, actor.getBits());
        assertTrue(actor.getAnimation().is(TimedShooter.DEAD));

        final long again = flush(play, play.getActors().create(pod, placed, 5.0, 12.0, 0, false));
        assertTrue(play.behaviour(again, TimedShooter.class).isStump(), "its record stays dead");
        TimedShooter.revive(play.getActors());
        final long revived = flush(play, play.getActors().create(pod, placed, 5.0, 12.0, 0, false));
        assertFalse(play.behaviour(revived, TimedShooter.class).isStump(), "until the stage starts again");
    }

    /**
     * Test a shot ("Type 19"): {@code DAMAGING_ONLY}; it moves at its stored speed, the parameters are longs in two
     * words; it explodes at the
     * contact of the hero; it stops at walls from its 11th step only.
     */
    @Test
    void testShot()
    {
        final ActorKind kind = shot();
        final ActorFixture play = play(Integer.valueOf(19), kind);
        final long id = flush(play, play.create(kind, 5.0, 8.0, ShotParams.of(-65_536, 32_768, 0, 0)));
        final Shot shot = play.behaviour(id, Shot.class);
        assertEquals(-65_536, shot.getSpeedX());
        assertEquals(32_768, shot.getSpeedY());
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        play.step(4);
        assertEquals(5.0 + Scale.toMeters(4.0), transformable.getX(), EPSILON);
        assertEquals(8.0 + Scale.toMeters(2.0), transformable.getY(), EPSILON);
        assertEquals(Actor.CHECKING | Actor.DAMAGING | Actor.DAMAGING_ONLY,
                     play.getActors().get(id).getBits(),
                     "not destructible, hurts without throwing back");

        play.hero(0, transformable.getX() + 0.5, transformable.getY() - 1.0);
        play.step(2);
        assertEquals(0, play.count(ShooterRegistry.SHOT));

        play.hero(0, -100.0, -100.0);
        play.solid(0.0, 0.0, 40.0, 2.0);
        final long walled = flush(play, play.create(kind, 5.0, 1.5, ShotParams.of(0, 0, 0, 0)));
        play.step(10);
        assertTrue(play.getSimulation().getWorld().isAlive(walled), "the walls from the 11th step");
        play.step(1);
        assertEquals(0, play.count(ShooterRegistry.SHOT));

        final long through = flush(play, play.getActors()
                                 .create(kind,
                                         new Placed(0,
                                                    19,
                                                    19,
                                                    new PlacedArea(5.0, 1.5, 0.0, 0.0),
                                                    0,
                                                    0,
                                                    Shot.THROUGH_WALLS | ShotParams.DESTRUCTIBLE,
                                                    ShotParams.of(0, 0, 0, 0)),
                                         5.0,
                                         1.5,
                                         0,
                                         false));
        play.step(20);
        assertTrue(play.getSimulation().getWorld().isAlive(through), "through walls");
        assertTrue(play.getActors().get(through).strike(1, Actor.RIGHT), "destructible");
        play.step(2);
        assertEquals(0, play.count(ShooterRegistry.SHOT));
    }

    /**
     * Test the homing of a shot ("Type 19", "Homing"): towards the hero, the speeds within the limit of parameter 6.
     */
    @Test
    void testShotHoming()
    {
        final ActorKind kind = shot();
        final ActorFixture play = play(Integer.valueOf(19), kind);
        play.hero(0, 15.0, 4.0);
        final long id = flush(play, play.create(kind, 5.0, 8.0, ShotParams.of(0, 0, 5, 100)));
        final Shot shot = play.behaviour(id, Shot.class);
        for (int i = 0; i < 20; i++)
        {
            play.step(1);
            assertTrue(Math.abs(shot.getSpeedX()) <= 65_600 && Math.abs(shot.getSpeedY()) <= 65_600);
        }
        assertEquals(-65_600, shot.getSpeedX(), "towards the right, at its limit");
        assertTrue(shot.getSpeedY() < 0, "towards the hero below");
    }

    /**
     * Test the wasp nest ("Type 20"): a wasp at (x + 8, y + 30) every parameter 1 steps while fewer than parameter 2
     * live, sound 18; each nest counts its own wasps (B15).
     */
    @Test
    void testNest()
    {
        final ActorKind nest = ActorFixture.kind(ShooterRegistry.NEST,
                                                 32,
                                                 48,
                                                 0,
                                                 "{\"waspEnemy\": 23, \"waspSound\": 18}",
                                                 "star 1 1 once");
        final ActorKind wasp = ActorFixture.kind(ShooterRegistry.SHOT, 16, 16, 0, null, "move 2 2 loop");
        final ActorFixture play = play(Integer.valueOf(20), nest, Integer.valueOf(23), wasp);
        final long first = flush(play, play.create(nest, 5.0, 10.0, 10, 2, 3, 100));
        final long second = flush(play, play.create(nest, 12.0, 10.0, 10, 2, 3, 100));
        final Nest nestA = play.behaviour(first, Nest.class);
        final Nest nestB = play.behaviour(second, Nest.class);
        play.step(1);
        assertEquals(1, nestA.getLiving());
        assertEquals(1, nestB.getLiving());
        final List<Long> made = shots(play);
        final Transformable place = play.getSimulation().getTransformables().get(made.get(0).longValue());
        assertEquals(5.0 + Scale.toMeters(8.0), place.getX(), EPSILON);
        assertEquals(10.0 - Scale.toMeters(30.0), place.getY(), EPSILON);
        play.takeEvents();
        play.step(10);
        assertEquals(2, play.countEvents(EventKind.SOUND, 18), "a wasp of each nest");

        play.step(20);
        assertEquals(2, nestA.getLiving());
        assertEquals(4, shots(play).size(), "two at most for each");

        play.getActors().get(made.get(0).longValue()).strike(1, Actor.RIGHT);
        play.step(2);
        assertEquals(1, nestA.getLiving(), "its own wasp ended");
        assertEquals(2, nestB.getLiving(), "B15: the other nest keeps its count");
    }

    /**
     * Test the rise of a jump of the jumping shooter ("Type 21", "Crouched" point 4): {@code n = crouch * 1600 / 150},
     * {@code q * 65536 + f + n * 4096}, no fraction for a negative remainder.
     */
    @Test
    void testJumpingShooterRise()
    {
        assertEquals(32 * 65_536 / 53 + 53 * 4096, JumpingShooter.getRise(32, 5));
        assertEquals(53 * 4096, JumpingShooter.getRise(-16, 5));
        assertEquals(-65_536 + 53 * 4096, JumpingShooter.getRise(-60, 5));
        assertEquals(2 * 65_536 + 10 * 4096, JumpingShooter.getRise(20, 1));
    }

    /**
     * Test the jumping shooter on the ground ("Type 21", "On the ground"): it walks to a far hero at parameter 1 x 656,
     * stops at parameter 3 and shoots at once, then after parameter 6 steps twice, with the speeds and the lines of the
     * table, then waits parameter 5 + 1 steps.
     */
    @Test
    void testJumpingShooterShoots()
    {
        final ActorKind kind = ActorFixture.kind(ShooterRegistry.JUMPING_SHOOTER,
                                                 32,
                                                 48,
                                                 47,
                                                 "{\"shotEnemy\": 23, \"shotSound\": 18}",
                                                 "move 2 2 loop",
                                                 "move-2 2 2 loop",
                                                 "turn 2 2 once",
                                                 "turn-2 2 2 once",
                                                 "jump 1 1 once",
                                                 "jump-2 1 1 once",
                                                 "jump-3 1 1 once",
                                                 "jump-4 1 1 once",
                                                 "jump-5 1 1 once",
                                                 "jump-6 1 1 once",
                                                 "jump-7 1 1 once",
                                                 "jump-8 1 1 once");
        final ActorFixture play = play(Integer.valueOf(21), kind, Integer.valueOf(23), shot());
        play.solid(0.0, 0.0, 40.0, 2.0);
        final double top = 2.0 + Scale.toMeters(47.0);
        play.hero(0, 18.0, 2.0);
        final long id = flush(play, play.create(kind, 4.0, top, 175, 15, 96, 200, 150, 33));
        final JumpingShooter shooter = play.behaviour(id, JumpingShooter.class);
        final Transformable transformable = play.getSimulation().getTransformables().get(id);
        assertEquals(15, play.getActors().get(id).getHitPoints());
        play.step(10);
        assertEquals(4.0 + Scale.toMeters(10 * 175 * 656 / 65_536.0), transformable.getX(), EPSILON);
        assertEquals(JumpingShooter.GROUND, shooter.getPhase());
        assertTrue(shooter.isRight());
        assertEquals(0, shots(play).size());

        play.hero(0, transformable.getX() + 1.0 + 5.0, 2.0);
        play.takeEvents();
        play.step(1);
        final List<Long> fired = shots(play);
        assertEquals(1, fired.size(), "the first shot in the step where it stops");
        assertEquals(1, play.countEvents(EventKind.SOUND, 18));
        final Shot first = play.behaviour(fired.get(0).longValue(), Shot.class);
        assertEquals(-200 * 656, first.getSpeedX());
        assertEquals(JumpingShooter.SHOT_RISE[0], first.getSpeedY());
        assertEquals(-33, shooter.getShoot());
        play.step(32);
        assertEquals(0, play.countEvents(EventKind.SOUND, 18));
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 18), "after parameter 6 steps");
        play.step(33);
        assertEquals(1, play.countEvents(EventKind.SOUND, 18), "the third");
        assertEquals(150, shooter.getShoot(), "the pause after three shots");
        play.step(150);
        assertEquals(0, play.countEvents(EventKind.SOUND, 18), "no salvo during the pause");
        play.step(1);
        assertEquals(1, play.countEvents(EventKind.SOUND, 18), "the next salvo parameter 5 + 1 steps after");
        assertEquals(-33, shooter.getShoot());
    }

    /**
     * Test the jump of the jumping shooter ("Type 21", "Start a jump", "Crouched", "In the air"): without ground it
     * crouches 30 steps, rises at 2.5 pixels, hovers, falls and lands on the ground.
     */
    @Test
    void testJumpingShooterJumps()
    {
        final ActorKind kind = ActorFixture.kind(ShooterRegistry.JUMPING_SHOOTER,
                                                 32,
                                                 48,
                                                 47,
                                                 null,
                                                 "move 2 2 loop",
                                                 "move-2 2 2 loop",
                                                 "turn 2 2 once",
                                                 "turn-2 2 2 once",
                                                 "jump 1 1 once",
                                                 "jump-2 1 1 once",
                                                 "jump-3 1 1 once",
                                                 "jump-4 1 1 once");
        final ActorFixture play = play(Integer.valueOf(21), kind);
        play.solid(0.0, 0.0, 40.0, 2.0);
        play.hero(0, 30.0, 2.0);
        final double air = 2.0 + Scale.toMeters(47.0) + 4.0;
        final long id = flush(play, play.create(kind, 4.0, air, 175, 15, 96, 200, 150, 33));
        final JumpingShooter shooter = play.behaviour(id, JumpingShooter.class);
        play.step(1);
        assertEquals(JumpingShooter.CROUCHED, shooter.getPhase());
        play.step(29);
        assertEquals(JumpingShooter.CROUCHED, shooter.getPhase());
        play.step(1);
        assertEquals(JumpingShooter.RISING, shooter.getPhase());
        int steps = 0;
        boolean hovered = false;
        boolean fell = false;
        while (shooter.getPhase() != JumpingShooter.GROUND && steps < 300)
        {
            play.step(1);
            hovered |= shooter.getPhase() == JumpingShooter.HOVERING;
            fell |= shooter.getPhase() == JumpingShooter.FALLING;
            steps++;
        }
        assertTrue(hovered && fell);
        assertEquals(2.0 + Scale.toMeters(47.0), play.getSimulation().getTransformables().get(id).getY(), EPSILON);
    }

    /**
     * Test the pod aiming 30 pixels over the feet of the hero ("Type 18", points 3 to 5): at {@code dx} 41 and
     * {@code dy} 100 the ratio is 41, the part 5; at the middle of his box it would be 53, the part 6.
     */
    @Test
    void testTimedShooterAimsAtTheFeet()
    {
        final ActorKind pod = ActorFixture.kind(ShooterRegistry.TIMED_SHOOTER,
                                                32,
                                                32,
                                                0,
                                                POD,
                                                "move 1 1 once",
                                                "move-2 1 1 once",
                                                "move-3 1 1 once",
                                                "move-4 1 1 once",
                                                "move-5 1 1 once",
                                                "move-6 1 1 once",
                                                "move-7 1 1 once",
                                                "move-8 1 1 once",
                                                "dead 1 1 once");
        final ActorFixture play = play(Integer.valueOf(18), pod, Integer.valueOf(SHOT_ENEMY), shot());
        play.hero(0, 5.0 + Scale.toMeters(20.0 + 41.0), 12.0 - Scale.toMeters(100.0 + 30.0));
        final long id = flush(play, play.create(pod, 5.0, 12.0, 150, 100, 15));
        play.step(1);
        assertEquals(5, play.behaviour(id, TimedShooter.class).getPhase());
    }

    /**
     * Test the homing of a shot ("Homing", point 1: {@code ty = heroY + (random & 127) - 64 - 30 - y}): with the feet
     * of the hero 95 pixels under it, the aim is 1 to 128 pixels under it, so its first step always takes it down.
     */
    @Test
    void testShotHomesOnTheFeet()
    {
        final ActorKind kind = shot();
        final ActorFixture play = play(Integer.valueOf(19), kind);
        play.hero(0, 25.0, 10.0 - Scale.toMeters(95.0));
        for (int i = 0; i < 64; i++)
        {
            final long id = flush(play, play.create(kind, 5.0, 10.0, ShotParams.of(0, 0, 4, 131_072)));
            play.step(1);
            assertTrue(play.behaviour(id, Shot.class).getSpeedY() < 0, "shot " + i + " goes down");
            play.getActors().erase(id);
        }
    }

    /**
     * Test the height of the hero that makes the jumping shooter jump ("Type 21", rule 3: {@code heroY + 30 < y}): his
     * feet 30 pixels over its top do not, 31 pixels do.
     */
    @Test
    void testJumpingShooterJumpsAtTheFeet()
    {
        for (final int over : new int[] { 30, 31 })
        {
            final ActorKind kind = ActorFixture.kind(ShooterRegistry.JUMPING_SHOOTER,
                                                     32,
                                                     48,
                                                     47,
                                                     null,
                                                     "move 2 2 loop",
                                                     "move-2 2 2 loop",
                                                     "turn 2 2 once",
                                                     "turn-2 2 2 once",
                                                     "jump 1 1 once",
                                                     "jump-2 1 1 once",
                                                     "jump-3 1 1 once",
                                                     "jump-4 1 1 once");
            final ActorFixture play = play(Integer.valueOf(21), kind);
            play.solid(0.0, 0.0, 40.0, 2.0);
            final double top = 2.0 + Scale.toMeters(47.0);
            play.hero(0, 8.0, top + Scale.toMeters(over));
            final long id = flush(play, play.create(kind, 4.0, top, 175, 15, 96, 200, 150, 33));
            play.step(1);
            assertEquals(over == 30 ? JumpingShooter.GROUND : JumpingShooter.CROUCHED,
                         play.behaviour(id, JumpingShooter.class).getPhase(),
                         over + " pixels");
        }
    }

    /**
     * Test the shot that leaves the screen ("Type 19", point 2) by the window of the logic (docs/remake/views.md,
     * "Decisions", 1): a counted shot out of the view by more than 64 pixels but inside the window lives, once more
     * than 64 pixels out of the window it ends.
     */
    @Test
    void testShotLeavesTheWindow()
    {
        final ActorKind kind = shot();
        final ActorFixture play = play(Integer.valueOf(19), kind);
        play.view(0, 0.0, 0.0);
        play.window(0, 0.0, 0.0, 640, 240);
        final long id = flush(play, play.getActors()
                                        .create(kind,
                                                new Placed(0,
                                                           19,
                                                           19,
                                                           new PlacedArea(30.0, 8.0, 0.0, 0.0),
                                                           0,
                                                           0,
                                                           Shot.COUNTED,
                                                           ShotParams.of(0, 0, 0, 0)),
                                                30.0,
                                                8.0,
                                                0,
                                                false));
        play.step(2);
        assertTrue(play.getSimulation().getWorld().isAlive(id), "30 m: 10 m out of the view, inside the window");
        play.window(0, 0.0, 0.0, 320, 240);
        play.step(2);
        assertFalse(play.getSimulation().getWorld().isAlive(id), "more than 64 pixels out of the window");
    }

    /**
     * Test a shot on the ride ("Type 19", point 4): from its 11th step it ends once its base reaches the invented
     * ground of the objects ({@code realFakeGround}), not over it, not through walls, nor in the other stages.
     */
    @Test
    void testShotMeetsTheGroundOfTheRide()
    {
        final double ride = 6.0;
        final int down = -65_536;
        final ActorKind kind = ActorFixture.kind(ShooterRegistry.SHOT, 16, 16, 16, null, "move 2 2 loop");
        final ActorFixture play = play(Integer.valueOf(19), kind);
        play.getActors().getGround().setRide(ride);
        final long id = flush(play, play.create(kind, 5.0, ride + 3.0, ShotParams.of(0, down, 0, 0)));
        final Transformable place = play.getActors().getTransformable(id);
        play.step(31);
        assertTrue(play.getSimulation().getWorld().isAlive(id));
        assertEquals(ride + 3.0 - Scale.toMeters(31.0), place.getY(), EPSILON, "its base over the line");
        play.step(3);
        assertEquals(0, play.count(ShooterRegistry.SHOT), "its base on the line");

        final long through = flush(play,
                                   play.getActors()
                                       .create(kind,
                                               new Placed(0,
                                                          19,
                                                          19,
                                                          new PlacedArea(5.0, ride, 0.0, 0.0),
                                                          0,
                                                          0,
                                                          Shot.THROUGH_WALLS,
                                                          ShotParams.of(0, 0, 0, 0)),
                                               5.0,
                                               ride,
                                               0,
                                               false));
        play.step(20);
        assertTrue(play.getSimulation().getWorld().isAlive(through), "through walls");

        play.getActors().getGround().setRide(Double.NaN);
        final long other = flush(play, play.create(kind, 5.0, ride, ShotParams.of(0, 0, 0, 0)));
        play.step(20);
        assertTrue(play.getSimulation().getWorld().isAlive(other), "no invented ground out of the ride");
    }
}
