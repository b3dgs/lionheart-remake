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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link MovesFile} on its example, {@code data/hero-moves.json}, a copy of {@code hero/moves.json}.
 */
final class MovesFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "hero-moves";
    /** Precision of a number. */
    private static final double EXACT = 1.0E-9;
    /** One pixel in 1/65536. */
    private static final double ONE = 65536.0;
    /** Ground type of 45 degrees, down to the right. */
    private static final int DOWN_45 = 4;
    /** Highest speed on {@link #DOWN_45} (hero.md, "Speeds by ground type"). */
    private static final double DOWN_45_MAX = 4.0;
    /** Tolerance on 60 degrees (hero.md, "Speeds by ground type"). */
    private static final double STEEP_TOLERANCE = 10.0;
    /** Ground type of 60 degrees. */
    private static final int STEEP = 6;
    /** Boost of a jump (hero.md, "Jump": 35328). */
    private static final double BOOST = 35328.0;
    /** Gravity (hero.md, "Falls": 28672). */
    private static final double GRAVITY = 28672.0;
    /** Steps of the climb up (55). */
    private static final int CLIMB_UP = 55;

    /**
     * Test the reading of the example: each ground type once in order, the numbers of the spec.
     */
    @Test
    void testExample()
    {
        final MovesFile moves = MovesFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals(MovesFile.LAST + 2, moves.grounds().size());
        for (int i = 0; i < moves.grounds().size(); i++)
        {
            assertEquals(i + MovesFile.OBJECT, moves.grounds().get(i).ground());
        }
        assertNull(moves.grounds().get(0).hang());
        assertNotNull(moves.grounds().get(1).hang());
        assertEquals(DOWN_45_MAX, moves.grounds().get(DOWN_45 + 1).max(), EXACT);
        assertEquals(1.0, moves.grounds().get(DOWN_45 + 1).rest(), EXACT);
        assertEquals(STEEP_TOLERANCE, moves.grounds().get(STEEP + 1).tolerance(), EXACT);
        assertEquals(BOOST / ONE, moves.jump().boost(), EXACT);
        assertEquals(GRAVITY / ONE, moves.accelerations().gravity(), EXACT);
        assertEquals(CLIMB_UP, moves.pictures().climbUp());
    }

    /**
     * Test that the file of the game is the example.
     */
    @Test
    void testGameFile()
    {
        final MovesFile game = MovesFile.load(DataExamples.resources(), MovesFile.FILE);

        assertEquals(MovesFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE)), game);
    }

    /**
     * Test the refusals: another format, a newer version, missing grounds, an unknown field, a type twice or out of
     * range, the speeds while hanging on an object or missing on a type of the map.
     */
    @Test
    void testRefusals()
    {
        DataExamples.assertCommonRefusals(MovesFile::read, EXAMPLE, MovesFile.FORMAT, "grounds");
        DataExamples.assertRefused(MovesFile::read, EXAMPLE, "\"ground\": 1,", "\"ground\": 0,", "ground");
        DataExamples.assertRefused(MovesFile::read, EXAMPLE, "\"ground\": 7,", "\"ground\": 8,", "ground");
        DataExamples.assertRefused(MovesFile::read,
                                   EXAMPLE,
                                   "\"tolerance\": 256.0",
                                   "\"tolerance\": 256.0, \"hang\": {\"min\": 0, \"rest\": 0, \"max\": 0}",
                                   "hang");
        DataExamples.assertRefused(MovesFile::read, EXAMPLE, "\"hang\": {", "\"hang-other\": {", "hang");
    }
}
