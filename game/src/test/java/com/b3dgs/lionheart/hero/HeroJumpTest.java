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
import com.b3dgs.lionheart.input.Actions;

/**
 * The jump of the hero (docs/reference/specs/hero.md, "Jump", "Up", "Boost", "13. Walls, ceiling, rope"; requirements
 * P4, P5), on the test stages, against the numbers of the spec within 1 pixel.
 */
final class HeroJumpTest
{
    /** Precision of the numbers of the spec, pixels. */
    private static final double PIXEL = 1.0;
    /** Precision of a computed number, pixels. */
    private static final double EXACT = 1.0E-6;
    /** Place of the standing jumps, pixels. */
    private static final double STAND_X = 100.0;
    /** Place of the start of the running jumps, pixels. */
    private static final double RUN_X = 24.0;
    /** Steps to reach the top speed on the flat (hero.md, "Consequences": 2.0 at step 15). */
    private static final int TOP_SPEED_STEPS = 15;
    /** Steps the jumps are followed. */
    private static final int FOLLOW = 80;
    /** Steps up is held, then the highest point and its step (hero.md, "Jump": the table of the heights). */
    private static final double[][] HEIGHTS =
    {
        {
            1, 20.3, 10
        },
        {
            5, 38.4, 14
        },
        {
            12, 60.8, 20
        },
        {
            23, 70.3, 23
        },
        {
            40, 70.3, 23
        }
    };
    /** Highest point of a jump from a 60 degree slope (hero.md, "Jump"), pixels. */
    private static final double STEEP_TOP = 29.5;
    /** Step of the highest point of a jump from a 60 degree slope. */
    private static final int STEEP_TOP_STEP = 13;
    /** Plateau of the 60 degree slopes of the stage "moves", pixels. */
    private static final double STEEP_PLATEAU = 80.0;
    /** A place on it, before the slope down. */
    private static final double STEEP_X = 585.0;
    /** Ceiling 4 cells over the floor in the stage "moves", pixels. */
    private static final double CEILING_X = 77 * 16;
    /** Height of the body, pixels. */
    private static final double BODY = 48.0;
    /** Distance from the floor to the ceiling, pixels. */
    private static final double CEILING = 64.0;
    /** Speed after the head crash, pixels per step (hero.md, "13. Walls, ceiling, rope": -1 then the gravity). */
    private static final double CRASH = -1.0 - 28672.0 / 65536.0;

    /**
     * Run steps until the hero lands, and give the highest point.
     * 
     * @param stage The stage.
     * @param held The steps up stays held, from the first.
     * @param action The action of the jump.
     * @return The highest feet over the start, its step and the step of the landing.
     */
    private static double[] follow(TestStage stage, int held, Action action)
    {
        final double start = stage.feet();
        double top = 0.0;
        int topStep = 0;
        int land = 0;
        stage.hold(action, true);
        for (int step = 1; step <= FOLLOW && land == 0; step++)
        {
            stage.hold(action, step <= held).step(1);
            if (stage.feet() - start > top + EXACT)
            {
                top = stage.feet() - start;
                topStep = step;
            }
            if (!stage.hero().isInAir())
            {
                land = step;
            }
        }
        return new double[]
        {
            top, topStep, land
        };
    }

    /**
     * The heights of the table of the spec: up held 1, 5, 12, 23 steps and more.
     */
    @Test
    void testHeights()
    {
        for (final double[] row : HEIGHTS)
        {
            final TestStage stage = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
            stage.step(2);
            final double[] jump = follow(stage, (int) row[0], Actions.UP);
            final JumpReference reference = new JumpReference((int) row[0]);

            assertEquals(row[1], jump[0], PIXEL, "Height, up held " + row[0]);
            assertEquals(row[2], jump[1], "Step of the top, up held " + row[0]);
            assertEquals(reference.top(), jump[0], EXACT, "Height of the rules, up held " + row[0]);
            assertEquals(reference.land(), jump[2], "Landing of the rules, up held " + row[0]);
            assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
            stage.close();
        }
    }

    /**
     * The length of the running jumps: 2 pixels a step in the air, from the jump step to the landing included.
     */
    @Test
    void testLengths()
    {
        for (final double[] row : HEIGHTS)
        {
            final TestStage stage = new TestStage(TestStage.MOVES, RUN_X, TestStage.FLOOR);
            stage.step(2).hold(Actions.RIGHT, true).step(TOP_SPEED_STEPS);
            assertEquals(2.0, stage.speedX(), EXACT);
            final double start = stage.x();
            final double[] jump = follow(stage, (int) row[0], Actions.UP);
            final JumpReference reference = new JumpReference((int) row[0]);

            assertEquals(2.0 * reference.land(), stage.x() - start, PIXEL, "Length, up held " + row[0]);
            assertEquals(reference.land(), jump[2], "Landing, up held " + row[0]);
            stage.close();
        }
    }

    /**
     * The jump button jumps as up does (requirement P5).
     */
    @Test
    void testJumpButton()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        stage.step(2);
        final double[] jump = follow(stage, (int) HEIGHTS[3][0], Actions.JUMP);

        assertEquals(HEIGHTS[3][1], jump[0], PIXEL);
        assertEquals(HEIGHTS[3][2], jump[1]);
        stage.close();
    }

    /**
     * Up held after a landing does not jump again: it must be released first (hero.md, "Up", {@code jump_power}).
     */
    @Test
    void testReleaseBeforeJump()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.UP, true).step(FOLLOW);

        assertFalse(stage.hero().isInAir());
        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);

        stage.hold(Actions.UP, false).step(1).hold(Actions.UP, true).step(1);

        assertTrue(stage.hero().isInAir());
        assertEquals(HeroSystem.PICTURE_JUMP, stage.hero().getPicture());
        stage.close();
    }

    /**
     * The jump keeps the picture 12 for 4 steps, then shows 13 while it rises and 14 from the step it moves down
     * (hero.md, "Boost", "12. Movement").
     */
    @Test
    void testPictures()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.UP, true);
        for (int step = 1; step <= 4; step++)
        {
            stage.step(1);
            assertEquals(HeroSystem.PICTURE_JUMP, stage.hero().getPicture(), "Step " + step);
        }
        stage.step(1);
        assertEquals(HeroSystem.PICTURE_RISE, stage.hero().getPicture());
        while (stage.speedY() >= 0.0)
        {
            stage.step(1);
        }
        assertEquals(HeroSystem.PICTURE_RISE, stage.hero().getPicture());
        stage.step(1);
        assertEquals(HeroSystem.PICTURE_FALL, stage.hero().getPicture());
        stage.close();
    }

    /**
     * From a 60 degree slope, the jump has the smaller boost and 2.5 pixels per step down the slope (hero.md, "Jump").
     */
    @Test
    void testSteep()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STEEP_X, STEEP_PLATEAU);
        stage.step(2).hold(Actions.RIGHT, true);
        while (stage.hero().getGround() != HeroContacts.STEEP)
        {
            stage.step(1);
        }
        stage.release();
        final double[] jump = follow(stage, FOLLOW, Actions.UP);

        assertEquals(STEEP_TOP, jump[0], PIXEL);
        assertEquals(STEEP_TOP_STEP, jump[1]);
        stage.close();
    }

    /**
     * Steps of the speed 2.5 of a jump from a 60 degree slope.
     */
    @Test
    void testSteepSpeed()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STEEP_X, STEEP_PLATEAU);
        stage.step(2).hold(Actions.RIGHT, true);
        while (stage.hero().getGround() != HeroContacts.STEEP)
        {
            stage.step(1);
        }
        stage.release().hold(Actions.UP, true).step(1);

        assertEquals(2.5, stage.speedX(), EXACT);
        stage.close();
    }

    /**
     * A ceiling stops the rise: the speed becomes -1 and the boost ends (hero.md, "13. Walls, ceiling, rope").
     */
    @Test
    void testCeiling()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, CEILING_X, TestStage.FLOOR);
        stage.step(2);
        final double[] jump = follow(stage, FOLLOW, Actions.UP);

        assertEquals(CEILING - BODY, jump[0], EXACT);

        final TestStage again = new TestStage(TestStage.MOVES, CEILING_X, TestStage.FLOOR);
        again.step(2).hold(Actions.UP, true).step(1);
        while (again.speedY() > 0.0)
        {
            again.step(1);
        }
        assertEquals(CRASH, again.speedY(), EXACT);
        assertEquals(TestStage.FLOOR + CEILING - BODY, again.feet(), EXACT);
        stage.close();
        again.close();
    }

    /**
     * The option "Joystick" (menu.md, "What the values change in the game"): with 1 button the stick up and the jump
     * button jump; with 2 buttons ({@code sega}) only the jump button jumps.
     */
    @Test
    void testJumpWithUp()
    {
        final TestStage one = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        one.step(2);
        assertTrue(one.hero().getStick().isJumpWithUp());
        assertTrue(follow(one, 1, Actions.UP)[0] > PIXEL);

        final TestStage up = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        up.hero().getStick().setJumpWithUp(false);
        up.step(2);
        final double[] stickUp = follow(up, 1, Actions.UP);
        assertEquals(0.0, stickUp[0], EXACT);
        assertFalse(up.hero().isInAir());

        final TestStage button = new TestStage(TestStage.MOVES, STAND_X, TestStage.FLOOR);
        button.hero().getStick().setJumpWithUp(false);
        button.step(2);
        assertEquals(HEIGHTS[0][1], follow(button, 1, Actions.JUMP)[0], PIXEL);
    }
}
