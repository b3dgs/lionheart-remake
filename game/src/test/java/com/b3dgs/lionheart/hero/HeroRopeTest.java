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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.input.Actions;

/**
 * The hero on a rope and at a ledge (docs/reference/specs/hero.md, "Catches a rope", "Hangs", "Swing", "Climbs up",
 * "Climbs down", "Lets go"), on the stage "moves".
 */
final class HeroRopeTest
{
    /** Precision of a computed number. */
    private static final double EXACT = 1.0E-6;
    /** Under the horizontal rope, pixels. */
    private static final double ROPE_X = 89 * 16.0;
    /** Line of the horizontal rope, pixels. */
    private static final double ROPE = 128.0;
    /** Under the ledge, pixels. */
    private static final double LEDGE_X = 100 * 16.0 + 8.0;
    /** Line of the ledge, pixels. */
    private static final double LEDGE = 112.0;
    /** Hands over the feet, pixels (hero.md, "Catches a rope": 49). */
    private static final double HANDS = 49.0;
    /** Fall from a rope: the hang depth 52 and the start of the fall 2 (hero.md, "Lets go"). */
    private static final double LET_GO = 54.0;
    /** Steps up held for the highest jump. */
    private static final int LONG = 23;
    /** Steps up held to reach the ledge. */
    private static final int SHORT = 5;
    /** Most steps of a wait. */
    private static final int STEPS = 200;
    /** Picture of the swing at rest (hero.md, "Swing"). */
    private static final int SWING_REST = 36;
    /** Picture along a rope (hero.md, "Hangs"). */
    private static final int ALONG = 23;
    /** Distance of a picture along a rope, pixels (hero.md, "Hangs": 6). */
    private static final double ALONG_STEP = 6.0;
    /** Highest speed along a flat rope, pixels per step (hero.md, "Speeds by ground type", hang: 1). */
    private static final double ALONG_MAX = 1.0;
    /** Picture at a ledge (hero.md, "Swing"). */
    private static final int LEDGE_PICTURE = 39;
    /** Picture of the turn at a ledge. */
    private static final int LEDGE_TURN = 40;
    /** Steps of the turn at a ledge (hero.md, "Swing": 4). */
    private static final int LEDGE_TURN_STEPS = 4;
    /** Middle and feet on a slope of 45 degrees up to the right of the stage "slopes", pixels, ground type 5. */
    private static final double[] SLOPE_45 =
    {
        648.0, 120.0
    };
    /** Highest speed up 45 degrees, pixels per step (hero.md, "Speeds by ground type": 1). */
    private static final double SLOPE_MAX = 1.0;
    /** Speed of rest there, down (hero.md, "Speeds by ground type": -1). */
    private static final double SLOPE_REST = -1.0;
    /** Steps of a climb up: the press and the counter to 55 (hero.md, "Climbs up"). */
    private static final int CLIMB_UP = 56;
    /** Steps of a climb down: the counter from 50 to 0 (hero.md, "Climbs down"). */
    private static final int CLIMB_DOWN = 51;
    /** Last picture of a climb. */
    private static final int CLIMB_LAST = 49;

    /**
     * Jump under the rope and wait for the catch.
     * 
     * @param x The place, pixels.
     * @param held The steps up is held.
     * @param down {@code true} to hold down as well.
     * @return The stage, the hero hanging or landed.
     */
    private static TestStage catchRope(double x, int held, boolean down)
    {
        final TestStage stage = new TestStage(TestStage.MOVES, x, TestStage.FLOOR);
        stage.step(2);
        stage.hold(down ? Actions.JUMP : Actions.UP, true).hold(Actions.DOWN, down).step(held);
        stage.hold(down ? Actions.JUMP : Actions.UP, false);
        stage.step(1);
        for (int step = 0; step < STEPS && stage.hero().isInAir(); step++)
        {
            stage.step(1);
        }
        stage.release();
        return stage;
    }

    /**
     * Falling, the hands cross the rope: he hangs, the box on the line, without speed, the swing at rest.
     */
    @Test
    void testCatch()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, ROPE_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.UP, true);
        double hands = stage.feet() + HANDS;
        while (stage.hero().isInAir() || hands < ROPE)
        {
            hands = stage.feet() + HANDS;
            stage.step(1);
        }
        assertTrue(hands > ROPE, "The hands were over the line before the catch");
        assertTrue(stage.hero().isHanging());
        assertFalse(stage.hero().isAtLedge());
        assertEquals(ROPE, stage.feet(), EXACT);
        assertEquals(0.0, stage.speedY(), EXACT);
        assertEquals(SWING_REST, stage.hero().getPicture());
        stage.close();
    }

    /**
     * Down held, he does not catch the rope.
     */
    @Test
    void testNoCatchWithDown()
    {
        final TestStage stage = catchRope(ROPE_X, LONG, true);

        assertFalse(stage.hero().isHanging());
        assertEquals(TestStage.FLOOR, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Along the rope: 1 pixel per step at most, the picture 23 after 6 pixels; released, he swings.
     */
    @Test
    void testAlong()
    {
        final TestStage stage = catchRope(ROPE_X, LONG, false);
        final double start = stage.x();
        stage.hold(Actions.RIGHT, true);
        while (stage.hero().getPicture() != ALONG)
        {
            stage.step(1);
        }
        assertTrue(stage.x() - start >= ALONG_STEP);
        assertTrue(stage.x() - start < ALONG_STEP + ALONG_MAX + ALONG_MAX);
        stage.step(SHORT);
        assertEquals(ALONG_MAX, stage.speedX(), EXACT);
        assertEquals(ROPE, stage.feet(), EXACT);

        stage.release();
        while (Double.compare(stage.speedX(), 0.0) != 0)
        {
            stage.step(1);
        }
        stage.step(1);
        final int swing = stage.hero().getPicture();
        assertNotEquals(ALONG, swing);
        stage.step(STEPS / 10);
        assertNotEquals(swing, stage.hero().getPicture(), "He swings");
        stage.close();
    }

    /**
     * Up while hanging: 56 steps of climb with the pictures 39 to 49, then he stands on the rope.
     */
    @Test
    void testClimbUp()
    {
        final TestStage stage = climbUp();

        assertFalse(stage.hero().isHanging());
        assertTrue(stage.hero().isOnRope());
        assertFalse(stage.hero().isInAir());
        assertEquals(ROPE, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Catch the rope and climb up.
     * 
     * @return The stage, the hero on the rope.
     */
    private static TestStage climbUp()
    {
        final TestStage stage = catchRope(ROPE_X, LONG, false);
        stage.hold(Actions.UP, true);
        int steps = 0;
        int last = 0;
        do
        {
            last = stage.hero().getPicture();
            stage.step(1);
            steps++;
        }
        while (stage.hero().isClimbing() || stage.hero().isHanging());
        assertEquals(CLIMB_UP, steps);
        assertEquals(CLIMB_LAST, last);
        stage.release().step(1);
        return stage;
    }

    /**
     * Down standing on the rope: 51 steps of climb, then he hangs, looking the other way; down again, he lets go 54
     * pixels lower.
     */
    @Test
    void testClimbDownAndLetGo()
    {
        final TestStage stage = climbUp();
        final boolean right = stage.hero().isFacingRight();
        stage.hold(Actions.DOWN, true);
        int steps = 0;
        do
        {
            stage.step(1);
            steps++;
        }
        while (stage.hero().isClimbing());

        assertEquals(CLIMB_DOWN, steps);
        assertTrue(stage.hero().isHanging());
        assertEquals(!right, stage.hero().isFacingRight());

        stage.step(1);

        assertTrue(stage.hero().isInAir());
        assertEquals(ROPE - LET_GO, stage.feet(), EXACT);
        assertEquals(HeroSystem.PICTURE_FALL, stage.hero().getPicture());
        stage.close();
    }

    /**
     * Walking on a rope, he drops through it and catches it with the hands.
     */
    @Test
    void testWalkOnRope()
    {
        final TestStage stage = climbUp();
        stage.hold(Actions.RIGHT, true);
        for (int step = 0; step < STEPS && !stage.hero().isHanging(); step++)
        {
            stage.step(1);
        }
        assertTrue(stage.hero().isHanging());
        assertEquals(ROPE, stage.feet(), EXACT);
        stage.close();
    }

    /**
     * Down at a ledge, he lets go of it; dropped on 45 degrees he runs up at 1 pixel per step (requirement B12: in the
     * original the state of the ledge stays, its acceleration of a quarter is less than the friction and he slides).
     */
    @Test
    void testDropFromLedgeRuns()
    {
        final TestStage ledge = catchRope(LEDGE_X, SHORT, false);
        assertTrue(ledge.hero().isAtLedge());
        ledge.hold(Actions.DOWN, true).step(1).release();
        checkDropped(ledge);
        ledge.close();

        final TestStage slope = new TestStage(TestStage.SLOPES, SLOPE_45[0], SLOPE_45[1] + LET_GO + 20.0);
        slope.hero().hang = true;
        slope.hero().ledge = true;
        slope.hold(Actions.DOWN, true).step(1).release();
        checkDropped(slope);
        for (int step = 0; step < STEPS && slope.hero().isInAir(); step++)
        {
            slope.step(1);
        }
        assertEquals(5, slope.hero().getGround(), "landed on 45 degrees");
        slope.step(LONG);
        assertEquals(SLOPE_REST, slope.speedX(), EXACT, "he slides released");
        slope.hold(Actions.RIGHT, true);
        for (int step = 0; step < STEPS && slope.speedX() < SLOPE_MAX && slope.hero().getGround() == 5; step++)
        {
            slope.step(1);
        }
        assertEquals(5, slope.hero().getGround());
        assertEquals(SLOPE_MAX, slope.speedX(), EXACT, "he runs up");
        slope.close();
    }

    /**
     * Check that a hero let go of a ledge.
     * 
     * @param stage The stage.
     */
    private static void checkDropped(TestStage stage)
    {
        assertTrue(stage.hero().isInAir());
        assertFalse(stage.hero().isHanging());
        assertFalse(stage.hero().isAtLedge());
    }

    /**
     * A ledge: he hangs at its line, turns in 4 steps with the picture 40, climbs up and stands on it.
     */
    @Test
    void testLedge()
    {
        final TestStage stage = catchRope(LEDGE_X, SHORT, false);

        assertTrue(stage.hero().isAtLedge());
        assertEquals(LEDGE, stage.feet(), EXACT);
        assertEquals(LEDGE_PICTURE, stage.hero().getPicture());

        stage.hold(Actions.LEFT, true).step(1).release();
        for (int step = 0; step < LEDGE_TURN_STEPS; step++)
        {
            assertEquals(LEDGE_TURN, stage.hero().getPicture(), "Turn step " + step);
            stage.step(1);
        }
        assertEquals(LEDGE_PICTURE, stage.hero().getPicture());
        assertFalse(stage.hero().isFacingRight());

        stage.hold(Actions.UP, true);
        int steps = 0;
        do
        {
            stage.step(1);
            steps++;
        }
        while (stage.hero().isClimbing() || stage.hero().isHanging());

        assertEquals(CLIMB_UP, steps);
        assertFalse(stage.hero().isInAir());
        assertEquals(LEDGE, stage.feet(), EXACT);
        stage.close();
    }
}
