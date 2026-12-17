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
package com.b3dgs.lionheart.stage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link DifficultyFile} on its example, {@code data/difficulty.json}: the normal difficulty of the original
 * (docs/reference/specs/game-loop.md, "New game and difficulty": 4 hearts, 6 continues, 3 tries).
 */
final class DifficultyFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "difficulty";
    /** Hearts of the normal difficulty. */
    private static final int HEARTS = 4;
    /** Tries of a game: {@code numLives} 2, so 3 attempts. */
    private static final int TRIES = 3;
    /** Continues of the normal difficulty. */
    private static final int CONTINUES = 6;

    /**
     * Test the reading of the example.
     */
    @Test
    void testExample()
    {
        final DifficultyFile difficulty = DifficultyFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals(new DifficultyFile("difficulty.example", HEARTS, TRIES, CONTINUES, 1.0, "normal"), difficulty);
    }

    /**
     * Test the refusals: another format, a newer version, each missing field, an unknown field, values out of range.
     */
    @Test
    void testRefusals()
    {
        for (final String field : new String[]
        {
            "title", "hearts", "tries", "continues", "strength", "levels"
        })
        {
            DataExamples.assertCommonRefusals(DifficultyFile::read, EXAMPLE, DifficultyFile.FORMAT, field);
        }
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"hearts\": 4", "\"hearts\": 9", "hearts");
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"hearts\": 4", "\"hearts\": 0", "hearts");
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"tries\": 3", "\"tries\": 0", "tries");
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"continues\": 6", "\"continues\": -1", "continues");
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"strength\": 1.0", "\"strength\": -1.0", "strength");
        DataExamples.assertRefused(DifficultyFile::read, EXAMPLE, "\"hearts\": 4", "\"hearts\": \"4\"", "hearts");
    }

    /**
     * Test the strength of the difficulty lionhard of the original: halved.
     */
    @Test
    void testLionhardStrength()
    {
        final DifficultyFile lionhard = DifficultyFile.read(DataExamples.change(EXAMPLE,
                                                                                "\"strength\": 1.0",
                                                                                "\"strength\": 0.5"));

        assertEquals(0.5, lionhard.strength());
    }
}
