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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveStore;

/**
 * Test {@link BestTimes}, their file ({@link BestTimesFile}) and how {@link Saves} keeps them.
 */
final class BestTimesTest
{
    /** A time. */
    private static final BestTime DUSK = new BestTime("custom", "dusk", "normal", 642L);
    /** Times of two stages, one of them in two difficulties. */
    private static final BestTimes TIMES = BestTimes.NONE.with(DUSK)
                                                         .with(new BestTime("custom", "dusk", "hard", 700L))
                                                         .with(new BestTime("lionheart", "1-1", "normal", 5000L));

    /** The storage. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The warnings logged. */
    private final List<String> warnings = new ArrayList<>();

    /**
     * Create saves over the storage, their warnings recorded.
     * 
     * @return The saves.
     */
    private Saves create()
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            if (level == LogLevel.WARNING)
            {
                warnings.add(message + " " + error);
            }
        }));
    }

    /**
     * Write a file in the storage.
     * 
     * @param path The path of the file.
     * @param text The content.
     * @throws IOException If it cannot be written.
     */
    private void put(String path, String text) throws IOException
    {
        try (OutputStream output = storage.openWrite(new ResourceKey(path)))
        {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Test the times: one for each story set, stage and difficulty, replaced by a shorter one only.
     */
    @Test
    void testBest()
    {
        assertEquals(642L, TIMES.get("custom", "dusk", "normal"));
        assertEquals(700L, TIMES.get("custom", "dusk", "hard"));
        assertEquals(BestTimes.NO_TIME, TIMES.get("custom", "dusk", "beginner"));
        assertEquals(BestTimes.NO_TIME, TIMES.get("lionheart", "dusk", "normal"));
        assertEquals(BestTimes.NO_TIME, TIMES.get("custom", "1-1", "normal"));

        assertSame(TIMES, TIMES.with(new BestTime("custom", "dusk", "normal", 643L)), "longer");
        assertSame(TIMES, TIMES.with(DUSK), "the same time");
        final BestTimes better = TIMES.with(new BestTime("custom", "dusk", "normal", 641L));
        assertEquals(641L, better.get("custom", "dusk", "normal"));
        assertEquals(700L, better.get("custom", "dusk", "hard"));
        assertEquals(3, better.times().size());
    }

    /**
     * Test the longest times: a time is replaced by a longer one only.
     */
    @Test
    void testLongest()
    {
        assertSame(TIMES, TIMES.withLongest(new BestTime("custom", "dusk", "normal", 641L)), "shorter");
        assertSame(TIMES, TIMES.withLongest(DUSK), "the same time");
        final BestTimes better = TIMES.withLongest(new BestTime("custom", "dusk", "normal", 643L));
        assertEquals(643L, better.get("custom", "dusk", "normal"));
        assertEquals(3, better.times().size());
        assertEquals(1L, TIMES.withLongest(new BestTime("battle", "battle", "normal", 1L)).get("battle", "battle", "normal"));
    }

    /**
     * Test the file: the times written are read again, a stage written twice has its shortest time.
     */
    @Test
    void testFile()
    {
        final byte[] bytes = BestTimesFile.write(TIMES);
        assertEquals(TIMES, BestTimesFile.decode(Saves.TIMES_KEY, bytes));
        assertEquals(BestTimes.NONE, BestTimesFile.decode(Saves.TIMES_KEY, BestTimesFile.write(BestTimes.NONE)));
        assertEquals(0, BestTimesFile.MIGRATIONS.size(), "One step per older version");

        final BestTimes twice = new BestTimes(List.of(new BestTime("custom", "dusk", "normal", 650L), DUSK));
        assertEquals(new BestTimes(List.of(DUSK)),
                     BestTimesFile.decode(Saves.TIMES_KEY, BestTimesFile.write(twice)));
    }

    /**
     * Test the files refused: another format, a newer version, a missing member, a member unknown, a time of no step.
     */
    @Test
    void testRefused()
    {
        final String text = new String(BestTimesFile.write(new BestTimes(List.of(DUSK))), StandardCharsets.UTF_8);
        for (final String[] change : new String[][]
        {
            {
                "lionheart.times", "lionheart.save"
            },
            {
                "\"version\": 1", "\"version\": 2"
            },
            {
                "\"stage\"", "\"stages\""
            },
            {
                "\"times\"", "\"time\""
            },
            {
                "642", "0"
            }
        })
        {
            final String changed = text.replace(change[0], change[1]);
            assertNotEquals(text, changed, change[0]);
            final byte[] bytes = changed.getBytes(StandardCharsets.UTF_8);
            assertThrows(DefinitionException.class, () -> BestTimesFile.decode(Saves.TIMES_KEY, bytes), change[1]);
        }
    }

    /**
     * Test the times in the saves: none without a file, written once when they change, read again by the next start.
     */
    @Test
    void testSaves()
    {
        final Saves saves = create();
        assertSame(BestTimes.NONE, saves.getBestTimes());
        saves.write();
        assertFalse(storage.has(Saves.TIMES_KEY), "nothing to write");

        saves.setBestTimes(TIMES);
        saves.write();
        assertEquals(TIMES, create().getBestTimes());
        assertTrue(storage.delete(Saves.TIMES_KEY));
        saves.write();
        assertFalse(storage.has(Saves.TIMES_KEY), "written again unchanged");
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    /**
     * Test a damaged file: its backup is read, and without one there is no time yet, each with a warning.
     * 
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testDamaged() throws IOException
    {
        put(Saves.TIMES_KEY.path(), "{\"format\": \"lionheart.times\", ");
        assertSame(BestTimes.NONE, create().getBestTimes());
        assertEquals(1, warnings.size(), warnings.toString());

        put(Saves.TIMES_KEY.path() + SaveStore.BACKUP_SUFFIX,
            new String(BestTimesFile.write(TIMES), StandardCharsets.UTF_8));
        assertEquals(TIMES, create().getBestTimes());
        assertEquals(2, warnings.size(), warnings.toString());
    }
}
