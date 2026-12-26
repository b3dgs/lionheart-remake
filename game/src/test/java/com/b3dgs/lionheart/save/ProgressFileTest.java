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
package com.b3dgs.lionheart.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test {@link ProgressFile}.
 */
final class ProgressFileTest
{
    /** Key of the file. */
    private static final ResourceKey KEY = Saves.getProgressKey("original", "normal");
    /** A progress: stage two, its second checkpoint, the values of a normal game (game-loop.md). */
    private static final Progress PROGRESS = new Progress("two", 1, 3, 4, 3, 6, 12, 2, 2500L, true);

    /**
     * Test that a progress written is read again equal.
     */
    @Test
    void testRoundTrip()
    {
        final byte[] bytes = ProgressFile.write(PROGRESS);

        assertEquals(PROGRESS, ProgressFile.decode(KEY, bytes));
        assertArrayEquals(bytes, ProgressFile.write(ProgressFile.decode(KEY, bytes)));
        assertEquals(0, ProgressFile.MIGRATIONS.size(), "One step per older version");
    }

    /**
     * Test the way back of a secret stage without prize, and a save written before this member, read without it.
     */
    @Test
    void testReturned()
    {
        final Progress returned = new Progress("swamp", -1, 5, 5, 4, 6, 0, 1, 0L, false, true);
        assertEquals(returned, ProgressFile.decode(KEY, ProgressFile.write(returned)));

        final String text = new String(ProgressFile.write(PROGRESS), StandardCharsets.UTF_8);
        final String before = text.replaceFirst(",\\s*\"returned\": false", "");
        assertNotEquals(text, before);
        assertEquals(PROGRESS, ProgressFile.decode(KEY, before.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * Test what the other players of a co-op keep: written after the members of one player, whose file has no such
     * member; a value out of range is refused.
     */
    @Test
    void testOthers()
    {
        final Progress shared = new Progress("two", 1, 4, 4, 3, 6, 12, 2, 2500L, true, false, List.of(
            new Progress.Other(5, 1, 20, 3),
            new Progress.Other(4, 2, 0, 1)));
        final byte[] bytes = ProgressFile.write(shared);
        assertEquals(shared, ProgressFile.decode(KEY, bytes));

        final String text = new String(bytes, StandardCharsets.UTF_8);
        assertFalse(new String(ProgressFile.write(PROGRESS), StandardCharsets.UTF_8).contains("others"));
        final byte[] refused = text.replace("\"sword\": 3", "\"sword\": 0").getBytes(StandardCharsets.UTF_8);
        assertThrows(DefinitionException.class, () -> ProgressFile.decode(KEY, refused));
    }

    /**
     * Test the refusals: another format, a newer version, a missing member, a value out of range.
     */
    @Test
    void testRefusals()
    {
        final String text = new String(ProgressFile.write(PROGRESS), StandardCharsets.UTF_8);

        for (final String[] change : new String[][]
        {
            {
                "lionheart.save", "lionheart.options"
            },
            {
                "\"version\": 1", "\"version\": 2"
            },
            {
                "\"amulet\": true", "\"amulets\": true"
            },
            {
                "\"sword\": 2", "\"sword\": 0"
            },
            {
                "\"checkpoint\": 1", "\"checkpoint\": -2"
            }
        })
        {
            final byte[] changed = text.replace(change[0], change[1]).getBytes(StandardCharsets.UTF_8);
            assertThrows(DefinitionException.class, () -> ProgressFile.decode(KEY, changed), change[1]);
        }
    }
}
