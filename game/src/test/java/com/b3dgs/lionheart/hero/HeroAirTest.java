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

import com.b3dgs.lionheart.input.Actions;

/**
 * Left and right in the air and kneeling, and the fastest fall (hero.md, "Left and right", "Accelerations").
 */
final class HeroAirTest
{
    /** Precision of a computed number. */
    private static final double EXACT = 1.0E-6;
    /** One pixel in 1/65536. */
    private static final double ONE = 65536.0;
    /** Gain in the air: 8192 less the friction 4096 / 8 (hero.md, "Consequences": 7680). */
    private static final double GAIN = 7680.0 / ONE;
    /** Loss in the air with the stick released (4096). */
    private static final double LOSS = 4096.0 / ONE;
    /** Place on the flat. */
    private static final double FLAT_X = 100.0;
    /** Height of the fall over the floor, pixels. */
    private static final double HIGH = 1000.0;
    /** Fastest fall, pixels per step down (hero.md, "Accelerations": -524288). */
    private static final double FASTEST = -8.0;

    /**
     * In the air the gain is 7680 per step and the loss 4096 when the stick is released.
     */
    @Test
    void testAir()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR + 200.0);
        stage.step(3).hold(Actions.RIGHT, true).step(1);
        assertTrue(stage.hero().isInAir());
        double previous = stage.speedX();
        for (int step = 0; step < 4; step++)
        {
            stage.step(1);
            assertEquals(GAIN, stage.speedX() - previous, EXACT);
            previous = stage.speedX();
        }
        stage.release();
        for (int step = 0; step < 4; step++)
        {
            stage.step(1);
            assertEquals(LOSS, previous - stage.speedX(), EXACT);
            previous = stage.speedX();
        }
        assertTrue(stage.hero().isInAir());
        stage.close();
    }

    /**
     * Kneeling, the gain of 513 is smaller than the friction of 1024 and the speed stays 0; looking the other way the
     * double 1026 leaves 2: he turns round.
     */
    @Test
    void testKneeling()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR);
        stage.step(2).hold(Actions.DOWN, true).hold(Actions.RIGHT, true).step(3);

        assertTrue(stage.hero().isKneeling());
        assertEquals(0.0, stage.speedX(), EXACT);
        assertTrue(stage.hero().isRight());

        stage.hold(Actions.RIGHT, false).hold(Actions.LEFT, true).step(1);

        assertTrue(stage.hero().isKneeling());
        assertEquals(0.0, stage.speedX(), EXACT);
        assertFalse(stage.hero().isRight());
        stage.close();
    }

    /**
     * The fall never goes faster than 8 pixels per step.
     */
    @Test
    void testFastestFall()
    {
        final TestStage stage = new TestStage(TestStage.MOVES, FLAT_X, TestStage.FLOOR + HIGH);
        stage.step(2);
        assertTrue(stage.hero().isInAir());
        double lowest = 0.0;
        for (int step = 0; step < 200 && stage.hero().isInAir(); step++)
        {
            stage.step(1);
            lowest = Math.min(lowest, stage.speedY());
            assertTrue(stage.speedY() >= FASTEST - EXACT);
        }
        assertEquals(FASTEST, lowest, EXACT);
        stage.close();
    }
}
