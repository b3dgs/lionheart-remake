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
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;

/**
 * The tables of the file of the moves of the game against docs/reference/specs/hero.md, "Speeds by ground type",
 * "Accelerations" and "Jump".
 */
final class MovesTablesTest
{
    /** Precision of a number. */
    private static final double EXACT = 1.0E-12;
    /** One pixel in 1/65536. */
    private static final double ONE = 65536.0;
    /**
     * Rows of the speeds: ground, min, rest, max, tolerance, then the hang min, rest and max (none for the ground -1).
     */
    private static final double[][] SPEEDS =
    {
        {
            -1, -2.0, 0.0, 2.0, 256.0
        },
        {
            0, -2.0, 0.0, 2.0, 4.0, -1.0, 0.0, 1.0
        },
        {
            1, -2.0, 0.0, 2.0, 4.0, -1.0, 0.0, 1.0
        },
        {
            2, -1.5, 0.0, 3.0, 5.0, 0.5, 1.0, 1.5
        },
        {
            3, -3.0, 0.0, 1.5, 5.0, -1.5, -1.0, -0.5
        },
        {
            4, -1.0, 1.0, 4.0, 6.0, 0.5, 1.0, 1.5
        },
        {
            5, -4.0, -1.0, 1.0, 6.0, -1.5, -1.0, -0.5
        },
        {
            6, 0.5, 1.0, 2.0, 10.0, 0.5, 1.0, 1.5
        },
        {
            7, -2.0, -1.0, -0.5, 10.0, -1.5, -1.0, -0.5
        }
    };

    /**
     * Each ground type has its speeds, its tolerance and its speeds while hanging.
     */
    @Test
    void testSpeeds()
    {
        final MovesFile moves = MovesFile.load(DataExamples.resources(), MovesFile.FILE);

        assertEquals(SPEEDS.length, moves.grounds().size());
        for (int i = 0; i < SPEEDS.length; i++)
        {
            final double[] row = SPEEDS[i];
            final MovesFile.Ground ground = moves.grounds().get(i);
            final String name = "Ground " + row[0];
            assertEquals((int) row[0], ground.ground(), name);
            assertEquals(row[1], ground.min(), EXACT, name);
            assertEquals(row[2], ground.rest(), EXACT, name);
            assertEquals(row[3], ground.max(), EXACT, name);
            assertEquals(row[4], ground.tolerance(), EXACT, name);
            if (row.length == 5)
            {
                assertNull(ground.hang(), name);
            }
            else
            {
                assertEquals(row[5], ground.hang().min(), EXACT, name);
                assertEquals(row[6], ground.hang().rest(), EXACT, name);
                assertEquals(row[7], ground.hang().max(), EXACT, name);
            }
        }
    }

    /**
     * The accelerations and the frictions, in 1/65536 of a pixel per step, the doubling of a turn, the gravity and the
     * fastest fall.
     */
    @Test
    void testAccelerations()
    {
        final MovesFile.Accelerations a = MovesFile.load(DataExamples.resources(), MovesFile.FILE).accelerations();

        assertEquals(10240.0 / ONE, a.ground(), EXACT);
        assertEquals(8192.0 / ONE, a.air(), EXACT);
        assertEquals(513.0 / ONE, a.slow(), EXACT);
        assertEquals(2.0, a.turn(), EXACT);
        assertEquals(4096.0 / ONE, a.frictionAir(), EXACT);
        assertEquals(8192.0 / ONE, a.frictionSide(), EXACT);
        assertEquals(12288.0 / ONE, a.frictionReleased(), EXACT);
        assertEquals(8.0, a.frictionSideDivisor(), EXACT);
        assertEquals(28672.0 / ONE, a.gravity(), EXACT);
        assertEquals(8.0, Math.abs(a.fastestFall()), EXACT);
    }

    /**
     * The jump: speed 4, the boosts and what the boost loses at each step.
     */
    @Test
    void testJump()
    {
        final MovesFile.Jump jump = MovesFile.load(DataExamples.resources(), MovesFile.FILE).jump();

        assertEquals(4.0, jump.speed(), EXACT);
        assertEquals(35328.0 / ONE, jump.boost(), EXACT);
        assertEquals(27648.0 / ONE, jump.boostFlying(), EXACT);
        assertEquals(16896.0 / ONE, jump.boostSteep(), EXACT);
        assertEquals(2.5, jump.speedSteep(), EXACT);
        assertEquals(1536.0 / ONE, jump.boostLoss(), EXACT);
        assertEquals(35328.0 / ONE, 23 * 1536.0 / ONE, EXACT);
        assertEquals(27648.0 / ONE, 18 * 1536.0 / ONE, EXACT);
        assertEquals(16896.0 / ONE, 11 * 1536.0 / ONE, EXACT);
    }
}
