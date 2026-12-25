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
package com.b3dgs.lionheart.hero;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The numbers of a rope that {@link HeroRopeTest} does not check (docs/reference/specs/hero.md, "Catches a rope or
 * ledge", "Speeds by ground type", "Table of the transitions", "Climb"): the window of the catch, the swing by the
 * speed, the sloping rope, the end of the rope, the pictures of a climb and the restart, on the stage "moves".
 */
final class HeroHangTest
{
    /** Precision of a computed number. */
    private static final double EXACT = 1.0E-6;
    /** Under the horizontal rope, pixels. */
    private static final double ROPE_X = 89 * 16.0;
    /** Line of the horizontal rope, pixels. */
    private static final double ROPE = 128.0;
    /** Right end of the horizontal rope, pixels. */
    private static final double ROPE_END = 93 * 16.0;
    /** Left end of the sloping rope, 45 degrees up to the right, pixels. */
    private static final double SLOPE_X = 94 * 16.0;
    /** Line of the sloping rope at its left end, pixels. */
    private static final double SLOPE = 112.0;
    /** Ground type of the sloping rope: 45 degrees, down to the left (hero.md, "Speeds by ground type"). */
    private static final int SLOPE_TYPE = 5;
    /** Speed of rest hanging from it, pixels per step. */
    private static final double SLOPE_REST = -1.0;
    /** Speed hanging from it with the stick up the slope, pixels per step. */
    private static final double SLOPE_SLOW = -0.5;
    /** Speed hanging from it with the stick down the slope, pixels per step. */
    private static final double SLOPE_FAST = -1.5;
    /** Hands over the feet, pixels (collisions.md, "Walls, ceiling, ropes": 49). */
    private static final double HANDS = 49.0;
    /** Fall from a rope, pixels (hero.md, "Table of the transitions": {@code heroY} + 54). */
    private static final double DROP = 54.0;
    /** Half of the distance of the feet, pixels: he falls once both are beyond the end. */
    private static final double HALF_FEET = 3.5;
    /** Gravity of the first step of a fall, pixels per step (hero.md, "Accelerations": 28672 / 65536). */
    private static final double GRAVITY = 28672.0 / 65536.0;
    /** Hands a little over the line, pixels. */
    private static final double SMALL = 0.01;
    /** First picture of a climb. */
    private static final int CLIMB_FIRST = 39;
    /** Steps of a picture of a climb. */
    private static final int CLIMB_PICTURE = 5;
    /** Steps of a climb up. */
    private static final int CLIMB_UP = 56;
    /** Steps of a climb down. */
    private static final int CLIMB_DOWN = 51;
    /** Middle position of the swing: the picture 35. */
    private static final int SWING = 35;
    /** Widest position of the swing. */
    private static final int SWING_MAX = 3;
    /** Most steps of a wait. */
    private static final int STEPS = 200;

    /**
     * Drop the hero with his hands over a line.
     * 
     * @param x The place, pixels.
     * @param hands The hands, pixels.
     * @param speed The horizontal speed he keeps in the fall, pixels per step.
     * @return The stage, the hero hanging.
     */
    private static TestStage drop(double x, double hands, double speed)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, x, hands - HANDS);
        stage.hero().air = true;
        for (int step = 0; step < STEPS && !stage.hero().isHanging(); step++)
        {
            stage.hero().setSpeed(Scale.toSpeed(speed), stage.hero().getSpeedY());
            stage.step(1);
        }
        assertTrue(stage.hero().isHanging());
        return stage;
    }

    /**
     * The hands must cross the line in the step: on it at its end is enough, just over it is not, and from just under
     * it he never catches.
     */
    @Test
    void testWindow()
    {
        checkCatch(GRAVITY, 2);
        checkCatch(GRAVITY + SMALL, 3);

        final TestStage under = new TestStage(TestStage.MOVES, ROPE_X, ROPE - HANDS - 1.0);
        under.hero().air = true;
        for (int step = 0; step < STEPS && under.hero().isInAir(); step++)
        {
            under.step(1);
            assertFalse(under.hero().isHanging());
        }
        assertEquals(TestStage.FLOOR, under.feet(), EXACT);
        under.close();
    }

    /**
     * Check the step of the catch of a hero who starts to fall: he moves by the gravity from the second step.
     * 
     * @param height The hands over the line at the start, pixels.
     * @param caught The expected step.
     */
    private static void checkCatch(double height, int caught)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, ROPE_X, ROPE - HANDS + height);
        stage.hero().air = true;
        for (int step = 1; step <= caught; step++)
        {
            stage.step(1);
            assertEquals(step == caught, stage.hero().isHanging(), "step " + step + " from " + height);
        }
        stage.close();
    }

    /**
     * The swing starts by the whole speed of the step before, rounded down, plus 1, at most 3, and turns him.
     */
    @Test
    void testSwingPower()
    {
        checkSwing(0.0, 1, true);
        checkSwing(0.75, 1, true);
        checkSwing(1.0, 2, true);
        checkSwing(2.0, 3, true);
        checkSwing(3.0, 3, true);
        checkSwing(-0.5, 2, false);
        checkSwing(-2.0, 3, false);
    }

    /**
     * Check the swing of a catch.
     * 
     * @param speed The horizontal speed before the catch, pixels per step.
     * @param power The expected power.
     * @param right {@code true} if he must look to the right.
     */
    private static void checkSwing(double speed, int power, boolean right)
    {
        final TestStage stage = drop(ROPE_X, ROPE + 1.0, speed);
        assertEquals(power, stage.hero().counters.swingPower, "power at " + speed);
        assertEquals(right, stage.hero().isFacingRight(), "side at " + speed);
        assertEquals(0.0, stage.speedX(), EXACT);
        assertEquals(ROPE, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * On a rope of 45 degrees he hangs at the line under his hands and slides down it, his hands on the line at each
     * step: 1 pixel per step released, half a pixel with the stick up the slope, 1.5 with the stick down. He swings
     * without end and cannot climb. At its end he falls.
     */
    @Test
    void testSlopingRope()
    {
        checkSlide(Actions.RIGHT, 4, SLOPE_SLOW);
        checkSlide(Actions.LEFT, 15, SLOPE_FAST);

        final TestStage stage = drop(SLOPE_X + 28.0, SLOPE + 34.0, 0.0);
        final Hero hero = stage.hero();
        assertEquals(SLOPE_TYPE, hero.getGround());
        assertEquals(SWING_MAX, hero.counters.swingPower);
        stage.step(6);
        assertEquals(SLOPE_REST, stage.speedX(), EXACT);
        stage.hold(Actions.UP, true);
        double line = stage.feet();
        for (int step = 0; step < STEPS && hero.isHanging(); step++)
        {
            checkOnSlope(stage);
            assertFalse(hero.isClimbing());
            assertTrue(Math.abs(hero.getPicture() - SWING) <= SWING_MAX, "picture " + hero.getPicture());
            line = stage.feet();
            stage.step(1);
        }
        assertTrue(hero.isInAir());
        assertTrue(stage.x() < SLOPE_X - HALF_FEET);
        assertEquals(line - DROP, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Moving up along the sloping rope faster than he falls, he passes through it: the line is compared with the hands
     * of the start of the step, at the place of its end (collisions.md, "Walls, ceiling, ropes", 3).
     */
    @Test
    void testMissUpSlope()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, SLOPE_X + 8.0, SLOPE + 8.0 - HANDS + 1.0);
        final Hero hero = stage.hero();
        hero.air = true;
        for (int step = 0; step < 3; step++)
        {
            hero.setSpeed(Scale.toSpeed(3.0), 0.0);
            final double feet = stage.feet();
            stage.step(1);
            assertFalse(hero.isHanging());
            assertTrue(hero.isInAir());
            assertEquals(feet, stage.feet(), EXACT);
        }
        assertTrue(stage.feet() + HANDS < SLOPE + stage.x() - SLOPE_X, "his hands are under the rope");
        stage.close();
    }

    /**
     * Put elsewhere while he hangs or climbs, he does not go back to the rope: he falls from his new place; started
     * again, he stands.
     */
    @Test
    void testMovedAway()
    {
        for (final boolean climbs : new boolean[]
        {
            false, true
        })
        {
            final TestStage stage = drop(ROPE_X, ROPE + 1.0, 0.0);
            stage.step(1).hold(Actions.UP, climbs).step(2);
            assertEquals(climbs, stage.hero().isClimbing());
            stage.put(ROPE_X, ROPE + 100.0);
            stage.release().step(1);
            assertFalse(stage.hero().isHanging());
            assertTrue(stage.hero().isInAir());

            stage.hero().reset();
            stage.put(ROPE_X, TestStage.FLOOR);
            stage.step(1);
            assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
            assertFalse(stage.hero().isInAir());
            stage.close();
        }
    }

    /**
     * A climb up stopped by a hit that leaves him on the rope: he still hangs, at the same place, and can climb again.
     */
    @Test
    void testStoppedClimb()
    {
        final TestStage stage = drop(ROPE_X, ROPE + 1.0, 0.0);
        final double x = stage.x();
        stage.step(1).hold(Actions.UP, true).step(5);
        assertTrue(stage.hero().isClimbing());
        stage.hero().stopClimb();
        stage.release().step(3);
        assertTrue(stage.hero().isHanging());
        assertFalse(stage.hero().isClimbing());
        assertEquals(ROPE, stage.feet(), EXACT);
        assertEquals(x, stage.x(), EXACT);
        stage.hold(Actions.UP, true).step(1);
        assertTrue(stage.hero().isClimbing());
        assertEquals(0, stage.hero().getClimbCount());
        stage.close();
    }

    /**
     * Check the speed on the sloping rope with the stick to a side, reached then kept.
     * 
     * @param side The side.
     * @param steps The steps to reach it from the catch.
     * @param speed The expected speed, pixels per step.
     */
    private static void checkSlide(Action side, int steps, double speed)
    {
        final TestStage stage = drop(SLOPE_X + 28.0, SLOPE + 34.0, 0.0);
        stage.hold(side, true);
        for (int step = 0; step < steps; step++)
        {
            checkOnSlope(stage);
            stage.step(1);
        }
        assertEquals(speed, stage.speedX(), EXACT);
        stage.step(2);
        assertEquals(speed, stage.speedX(), EXACT);
        assertTrue(stage.hero().isHanging());
        assertFalse(stage.hero().isRight(), "he looks down the slope");
        checkOnSlope(stage);
        stage.close();
    }

    /**
     * Check that the hands are on the line of the sloping rope, the middle of the ones under both feet, the ends of
     * the rope left out.
     * 
     * @param stage The stage.
     */
    private static void checkOnSlope(TestStage stage)
    {
        if (stage.x() >= SLOPE_X + HALF_FEET)
        {
            assertEquals(SLOPE + stage.x() - SLOPE_X, stage.feet(), EXACT);
        }
    }

    /**
     * Along the horizontal rope: he hangs while a foot is under it, then falls 54 pixels under the line.
     */
    @Test
    void testEndOfRope()
    {
        final TestStage stage = drop(ROPE_X, ROPE + 1.0, 0.0);
        stage.hold(Actions.RIGHT, true);
        double last = stage.x();
        for (int step = 0; step < STEPS && stage.hero().isHanging(); step++)
        {
            last = stage.x();
            stage.step(1);
        }
        assertTrue(last <= ROPE_END + HALF_FEET, "the last place " + last);
        assertTrue(stage.x() > ROPE_END + HALF_FEET, "the place of the fall " + stage.x());
        assertEquals(last + 1.0, stage.x(), EXACT);
        assertTrue(stage.hero().isInAir());
        assertEquals(ROPE - DROP, stage.feet(), EXACT);
        assertEquals(-GRAVITY, stage.speedY(), EXACT);
        stage.close();
    }

    /**
     * Up held since before the catch does not climb; released then pressed, he climbs: the picture 39 plus one for each
     * 5 steps, without a move whatever the stick. Down on the rope the same pictures come back from 49.
     */
    @Test
    void testClimb()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, ROPE_X, TestStage.FLOOR);
        final Hero hero = stage.hero();
        stage.step(2).hold(Actions.UP, true);
        for (int step = 0; step < STEPS && !hero.isHanging(); step++)
        {
            stage.step(1);
        }
        stage.step(CLIMB_UP);
        assertTrue(hero.isHanging());
        assertFalse(hero.isClimbing(), "up is still held from the jump");

        stage.release().step(1).hold(Actions.UP, true).hold(Actions.RIGHT, true);
        final double x = stage.x();
        for (int count = 0; count < CLIMB_UP - 1; count++)
        {
            stage.step(1);
            checkClimb(stage, x, count, CLIMB_FIRST + count / CLIMB_PICTURE);
            assertTrue(hero.isHanging());
        }
        stage.release().step(1);
        assertFalse(hero.isClimbing());
        assertTrue(hero.isOnRope());
        assertTrue(hero.isWobbling());

        stage.hold(Actions.DOWN, true);
        for (int count = CLIMB_DOWN - 1; count > 0; count--)
        {
            stage.step(1);
            checkClimb(stage, x, count, CLIMB_FIRST + (count + CLIMB_PICTURE - 1) / CLIMB_PICTURE);
            assertFalse(hero.isHanging());
        }
        stage.step(1);
        assertFalse(hero.isClimbing());
        assertTrue(hero.isHanging());
        assertEquals(ROPE, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Check a step of a climb.
     * 
     * @param stage The stage.
     * @param x The place of the climb, pixels.
     * @param count The expected counter.
     * @param picture The expected picture.
     */
    private static void checkClimb(TestStage stage, double x, int count, int picture)
    {
        assertTrue(stage.hero().isClimbing(), "climbs at " + count);
        assertEquals(count, stage.hero().getClimbCount());
        assertEquals(picture, stage.hero().getPicture(), "picture at " + count);
        assertTrue(stage.hero().isRight());
        assertEquals(x, stage.x(), EXACT);
        assertEquals(ROPE, stage.feet(), EXACT);
    }

    /**
     * A restart in the middle of a climb leaves nothing of the rope: put on the floor he stands and walks.
     */
    @Test
    void testRestart()
    {
        final TestStage stage = drop(ROPE_X, ROPE + 1.0, 0.0);
        final Hero hero = stage.hero();
        stage.step(1).hold(Actions.UP, true).step(CLIMB_PICTURE);
        assertTrue(hero.isClimbing());
        stage.release();
        hero.restart();
        HeroSystem.place(stage.simulation().getTransformables().get(stage.simulation().getHero(0)),
                         Scale.toMeters(ROPE_X),
                         Scale.toMeters(TestStage.FLOOR));
        stage.step(1);
        assertFalse(hero.isHanging());
        assertFalse(hero.isClimbing());
        assertFalse(hero.isInAir());
        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
        stage.hold(Actions.RIGHT, true).step(CLIMB_PICTURE);
        assertTrue(stage.x() > ROPE_X);
        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
        stage.close();
    }
}
