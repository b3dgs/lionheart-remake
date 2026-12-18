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
 * The hero on the ground (docs/reference/specs/hero.md, "Speeds by ground type", "Accelerations", "Left and right",
 * "Down", "15. Stands, falls or lands", "Table of the transitions"), on the test stages.
 */
final class HeroGroundTest
{
    /** Precision of a computed number. */
    private static final double EXACT = 1.0E-6;
    /** Precision of the numbers of the spec, pixels. */
    private static final double PIXEL = 1.0;
    /** One pixel in 1/65536. */
    private static final double ONE = 65536.0;
    /** Acceleration on the ground (hero.md, "Accelerations": 10240). */
    private static final double GROUND = 10240.0 / ONE;
    /** Friction, the stick to a side (8192). */
    private static final double SIDE = 8192.0 / ONE;
    /** Friction, the stick released (12288). */
    private static final double RELEASED = 12288.0 / ONE;
    /** Divisor of the friction below the ground type 4. */
    private static final double DIVISOR = 8.0;
    /** Loss of a turn per step (hero.md, "Consequences": 20480 + 1024). */
    private static final double TURN = 21504.0 / ONE;
    /** Place on the flat. */
    private static final double FLAT_X = 100.0;
    /** Most steps of a measure. */
    private static final int STEPS = 400;
    /** Steps to stop from the top speed (hero.md, "Consequences": 11). */
    private static final int STOP_STEPS = 11;
    /**
     * Measures of the stage "slopes": ground type, middle and feet of the start in pixels, the direction held, the
     * speeds min, rest, max of the type (hero.md, "Speeds by ground type").
     */
    private static final double[][] SLOPES =
    {
        {
            3, 168, 68, 1, -3.0, 0.0, 1.5
        },
        {
            2, 360, 108, 1, -1.5, 0.0, 3.0
        },
        {
            5, 648, 120, 1, -4.0, -1.0, 1.0
        },
        {
            4, 932, 300, 1, -1.0, 1.0, 4.0
        },
        {
            2, 440, 68, -1, -1.5, 0.0, 3.0
        },
        {
            4, 1160, 72, -1, -1.0, 1.0, 4.0
        }
    };
    /** Plateau of the 60 degree slopes of the stage "moves", pixels. */
    private static final double STEEP_PLATEAU = 80.0;
    /** A place on the plateau, before the slope down to the right. */
    private static final double STEEP_RIGHT = 585.0;
    /** A place on the plateau, before the slope down to the left. */
    private static final double STEEP_LEFT = 535.0;
    /** A place on the flat before the 60 degree slope up. */
    private static final double STEEP_FOOT = 480.0;
    /** Start of the 60 degree slope up, pixels. */
    private static final double STEEP_START = 512.0;
    /** First picture of the slide (hero.md, "Slide"). */
    private static final int SLIDE_FAST = 18;
    /** The left wall of the stage, the right side of its first column, pixels. */
    private static final double WALL = 16.0;
    /** Half the body, pixels. */
    private static final double HALF = 4.0;
    /** Gaps of the stage "moves": first cell, width in cells. */
    private static final int[][] GAPS =
    {
        {
            42, 1
        },
        {
            47, 2
        },
        {
            53, 3
        },
        {
            60, 4
        },
        {
            68, 5
        }
    };
    /** Floor of the pit under the gaps, pixels. */
    private static final double PIT = 16.0;
    /** Drop at the start of a fall, pixels (hero.md, "Starts to fall"). */
    private static final double FALL_START = 2.0;
    /** Steps up held for the shortest jump. */
    private static final int SHORT = 1;
    /** Steps up held for the longest jump. */
    private static final int LONG = 23;

    /**
     * Compute the steps to reach the highest speed from 0 by the rules of hero.md, "Left and right": he looks to the
     * right at the start, the gain is doubled while he looks away from the stick.
     * 
     * @param type The ground type.
     * @param rest The speed of rest.
     * @param max The highest speed in the direction held.
     * @param direction 1 to the right, -1 to the left.
     * @return The steps.
     */
    private static int reference(int type, double rest, double max, int direction)
    {
        final double friction = type < 4 ? SIDE / DIVISOR : SIDE;
        double v = 0.0;
        boolean right = true;
        for (int step = 1; step <= STEPS; step++)
        {
            v += direction * (right == direction > 0 ? GROUND : GROUND * 2.0);
            if (direction * v >= direction * max)
            {
                return step;
            }
            v = v > rest ? Math.max(rest, v - friction) : Math.min(rest, v + friction);
            if (Double.compare(v, 0.0) != 0)
            {
                right = v > 0.0;
            }
        }
        return STEPS;
    }

    /**
     * Hold a direction until the speed stops changing, and give the steps it took.
     * 
     * @param stage The stage.
     * @param action The direction.
     * @param max The speed awaited, pixels per step.
     * @return The steps to reach it.
     */
    private static int reach(TestStage stage, Action action, double max)
    {
        stage.hold(action, true);
        for (int step = 1; step <= STEPS; step++)
        {
            stage.step(1);
            if (Math.abs(stage.speedX() - max) < EXACT)
            {
                return step;
            }
        }
        return STEPS;
    }

    /**
     * On the flat: 9216 gained per step, 2.0 at step 15; released, he stops in 11 steps (hero.md, "Consequences").
     */
    @Test
    void testFlat()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.RIGHT, true).step(1);

        assertEquals(GROUND - SIDE / DIVISOR, stage.speedX(), EXACT);
        assertEquals(0, stage.hero().getGround());

        stage.release().step(1);
        final TestStage run = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        run.step(2);

        assertEquals(15, reach(run, Actions.RIGHT, 2.0));
        assertEquals(15, reference(0, 0.0, 2.0, 1));

        run.release().step(1);
        assertEquals(2.0 - RELEASED, run.speedX(), EXACT);
        int steps = 1;
        while (Double.compare(run.speedX(), 0.0) != 0)
        {
            run.step(1);
            steps++;
        }
        assertEquals(STOP_STEPS, steps);
        assertEquals(Hero.STAND, run.hero().getPicture());
        stage.close();
        run.close();
    }

    /**
     * A turn loses 21504 per step while he looks the old way (hero.md, "Consequences").
     */
    @Test
    void testTurn()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(2);
        reach(stage, Actions.RIGHT, 2.0);
        stage.release().hold(Actions.LEFT, true).step(1);

        assertEquals(2.0 - TURN, stage.speedX(), EXACT);
        assertTrue(stage.hero().isRight());
        stage.close();
    }

    /**
     * The highest speed of each slope and the steps to reach it from a stop (hero.md, "Speeds by ground type").
     */
    @Test
    void testSlopes()
    {
        for (final double[] row : SLOPES)
        {
            final int type = (int) row[0];
            final int direction = (int) row[3];
            final double max = direction > 0 ? row[6] : row[4];
            final TestStage stage = new TestStage(TestStage.SLOPES, row[1], row[2]);
            stage.step(1);
            final double start = stage.x();
            assertEquals(type, stage.hero().getGround(), "Type at " + row[1]);
            stage.hero().setSpeed(0.0, 0.0);

            final int steps = reach(stage, direction > 0 ? Actions.RIGHT : Actions.LEFT, max);

            assertEquals(type, stage.hero().getGround(), "Type at the end, from " + start);
            assertEquals(reference(type, row[5], max, direction), steps, "Steps on the type " + type);
            stage.step(2);
            assertEquals(max, stage.speedX(), EXACT, "Highest speed on the type " + type);
            stage.close();
        }
    }

    /**
     * On 45 degrees the speed of rest is not 0: released, he slides down (hero.md, "Table of the transitions": no
     * stand).
     */
    @Test
    void testNoStandOn45()
    {
        final TestStage stage = new TestStage(TestStage.SLOPES, SLOPES[2][1], SLOPES[2][2]);
        stage.step(STOP_STEPS * 4);

        assertEquals(-1.0, stage.speedX(), EXACT);
        assertEquals(SLOPES[2][0], stage.hero().getGround());
        stage.close();
    }

    /**
     * On 60 degrees, moving down, he slides: the picture 18 above 1.125 pixels per step, the direction kept (hero.md,
     * "Slide").
     */
    @Test
    void testSlide()
    {
        final TestStage right = new TestStage(TestStage.MOVES, STEEP_RIGHT, STEEP_PLATEAU);
        right.step(2);
        right.hero().setSpeed(Scale.toSpeed(2.0), 0.0);
        right.hold(Actions.RIGHT, true);
        while (right.hero().getGround() != HeroContacts.STEEP)
        {
            right.step(1);
        }
        assertEquals(SLIDE_FAST, right.hero().getPicture());
        assertEquals(2.0, right.speedX(), EXACT);

        final TestStage left = new TestStage(TestStage.MOVES, STEEP_LEFT, STEEP_PLATEAU);
        left.step(2);
        left.hero().setSpeed(Scale.toSpeed(-2.0), 0.0);
        left.hold(Actions.LEFT, true);
        while (left.hero().getGround() != HeroContacts.STEEP + 1)
        {
            left.step(1);
        }
        assertEquals(SLIDE_FAST, left.hero().getPicture());
        assertEquals(-2.0, left.speedX(), EXACT);
        assertFalse(left.hero().isRight());
        right.close();
        left.close();
    }

    /**
     * From the flat a 60 degree slope is a wall: he stays where he was, without speed (hero.md, "Blocked by a 60 degree
     * slope").
     */
    @Test
    void testSteepIsWall()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, STEEP_FOOT, TestStage.FLOOR);
        stage.step(2).hold(Actions.RIGHT, true).step(STOP_STEPS * 4);

        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
        assertTrue(stage.x() < STEEP_START);
        assertFalse(stage.hero().isInAir());
        stage.close();
    }

    /**
     * A wall of the map stops him.
     */
    @Test
    void testWall()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.LEFT, true).step(STEPS / 4);

        assertEquals(WALL + HALF, stage.x(), EXACT);
        assertEquals(0.0, stage.speedX(), EXACT);
        stage.close();
    }

    /**
     * Down on the flat: he kneels at once, without speed; released, he stands. Not on 45 degrees (hero.md, "Down").
     */
    @Test
    void testKneel()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(2);
        reach(stage, Actions.RIGHT, 2.0);
        stage.release().hold(Actions.DOWN, true).step(1);

        assertTrue(stage.hero().isKneeling());
        assertEquals(0.0, stage.speedX(), EXACT);
        assertEquals(HeroPoses.KNEEL, stage.hero().getPicture());

        stage.release().step(1);

        assertFalse(stage.hero().isKneeling());
        assertEquals(Hero.STAND, stage.hero().getPicture());

        final TestStage slope = new TestStage(TestStage.SLOPES, SLOPES[2][1], SLOPES[2][2]);
        slope.step(1).hold(Actions.DOWN, true).step(1);

        assertFalse(slope.hero().isKneeling());
        stage.close();
        slope.close();
    }

    /**
     * Off an edge he starts to fall: 2 pixels lower at once, the picture 14 (hero.md, "Starts to fall").
     */
    @Test
    void testFallFromEdge()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, GAPS[2][0] * 16.0 - 8.0, TestStage.FLOOR);
        stage.step(2).hold(Actions.RIGHT, true);
        while (!stage.hero().isInAir())
        {
            stage.step(1);
        }
        assertEquals(TestStage.FLOOR - FALL_START, stage.feet(), EXACT);
        assertEquals(HeroSystem.PICTURE_FALL, stage.hero().getPicture());

        stage.release();
        while (stage.hero().isInAir())
        {
            stage.step(1);
        }
        assertEquals(PIT, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * The gaps of growing width: the longest jump at full speed crosses them all, the shortest only the first two.
     */
    @Test
    void testGaps()
    {
        for (final int[] gap : GAPS)
        {
            assertEquals(TestStage.FLOOR, jumpGap(gap, LONG), PIXEL, "Long jump over " + gap[1]);
            assertEquals(gap[1] <= 2 ? TestStage.FLOOR : PIT, jumpGap(gap, SHORT), PIXEL, "Short jump over " + gap[1]);
        }
    }

    /**
     * Jump over a gap at full speed from its edge.
     * 
     * @param gap The first cell and the width of the gap.
     * @param held The steps up is held.
     * @return The feet after the landing, pixels.
     */
    private static double jumpGap(int[] gap, int held)
    {
        final double edge = gap[0] * 16.0;
        final TestStage stage = new TestStage(TestStage.MOVES, edge - 3 * 16.0, TestStage.FLOOR);
        stage.step(1);
        stage.hero().setSpeed(Scale.toSpeed(2.0), 0.0);
        stage.hold(Actions.RIGHT, true);
        while (stage.x() + 2.0 < edge)
        {
            stage.step(1);
        }
        stage.hold(Actions.UP, true);
        for (int step = 1; step <= STEPS && (step < 2 || stage.hero().isInAir()); step++)
        {
            stage.hold(Actions.UP, step <= held).step(1);
        }
        final double feet = stage.feet();
        stage.close();
        return feet;
    }
}
