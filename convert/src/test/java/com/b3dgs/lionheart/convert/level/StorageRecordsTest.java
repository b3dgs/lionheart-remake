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
package com.b3dgs.lionheart.convert.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Test {@link StorageRecords}: the storage clusters of the original left out of the placements, the other records kept
 * with their numbers (owner's decision of 2026-12-21).
 */
final class StorageRecordsTest
{
    /** The folder of the original. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The number of removed records, the 22 clusters together. */
    private static final int REMOVED = 205;
    /** Separator of a stage and its version. */
    private static final String SLASH = "/";

    /**
     * Make a record.
     *
     * @param number The record.
     * @param attached The record it is attached to, {@code 0} for none.
     * @return The record.
     */
    private static Placement placement(int number, int attached)
    {
        return new Placement(number, 1, 0, 0, 16, 16, attached, 0, 0, new int[]
        {
            0
        });
    }

    /**
     * Test the table on the records of the original: each listed record absent, its neighbours present, the kept
     * records the same with their numbers, in their order.
     *
     * @throws IOException If the original cannot be read.
     */
    @Test
    void testOriginal() throws IOException
    {
        final Map<String, List<Placement>> placements = Placement.read(ORIGINAL);
        int total = 0;
        for (final Stage stage : Stage.ALL)
        {
            for (final int hard : new int[]
            {
                0, 1
            })
            {
                final List<Placement> all = placements.get(stage.id() + SLASH + hard);
                final Set<Integer> removed = StorageRecords.removed(stage.id(), hard);
                if (all == null)
                {
                    assertTrue(removed.isEmpty(), stage.id());
                    continue;
                }
                final List<Placement> kept = StorageRecords.keep(stage.id(), hard, all);
                final Set<Integer> numbers = kept.stream()
                                                 .map(object -> Integer.valueOf(object.number()))
                                                 .collect(Collectors.toSet());
                final Set<Integer> original = all.stream()
                                                 .map(object -> Integer.valueOf(object.number()))
                                                 .collect(Collectors.toSet());
                for (final Integer number : removed)
                {
                    final String name = stage.id() + SLASH + hard + " record " + number;
                    assertTrue(original.contains(number), name);
                    assertFalse(numbers.contains(number), name);
                    for (final int side : new int[]
                    {
                        -1, 1
                    })
                    {
                        final Integer neighbour = Integer.valueOf(number.intValue() + side);
                        if (original.contains(neighbour) && !removed.contains(neighbour))
                        {
                            assertTrue(numbers.contains(neighbour), name + " neighbour " + neighbour);
                        }
                    }
                }
                assertEquals(all.stream().filter(object -> !removed.contains(Integer.valueOf(object.number()))).toList(),
                             kept,
                             stage.id());
                total += removed.size();
            }
        }
        assertEquals(REMOVED, total);
    }

    /**
     * Test the stages kept whole and the doubtful records kept: 1_e record 2, 2_2 normal 100 to 104, 6_e 1 to 4, the
     * generator of 4_1 and its ball (normal 32 and 33).
     */
    @Test
    void testKept()
    {
        for (final String stage : List.of("1_e", "5_1", "5_e", "6_1", "6_e", "7_2"))
        {
            assertTrue(StorageRecords.removed(stage, 0).isEmpty(), stage);
            assertTrue(StorageRecords.removed(stage, 1).isEmpty(), stage);
        }
        for (int number = 100; number <= 104; number++)
        {
            assertFalse(StorageRecords.removed("2_2", 0).contains(Integer.valueOf(number)));
        }
        assertFalse(StorageRecords.removed("4_1", 0).contains(Integer.valueOf(32)));
        assertFalse(StorageRecords.removed("4_1", 0).contains(Integer.valueOf(33)));
        assertEquals(Set.of(28, 29, 30, 31, 34, 35, 125, 126, 127, 128, 129, 130), StorageRecords.removed("4_1", 0));
    }

    /**
     * Test the refusals: a removed record attached, a kept record attached to a removed one, a removed record missing.
     */
    @Test
    void testRefusals()
    {
        final List<Placement> attached = List.of(placement(1, 9), placement(2, 0), placement(3, 0), placement(4, 0), placement(5, 0),
                                                 placement(6, 0), placement(7, 0), placement(8, 0), placement(9, 0));
        assertThrows(IllegalStateException.class, () -> StorageRecords.keep("1_1", 0, attached));
        final List<Placement> linked = List.of(placement(1, 0), placement(2, 0), placement(3, 0), placement(4, 0), placement(5, 0),
                                               placement(6, 0), placement(7, 0), placement(8, 0), placement(9, 8));
        assertThrows(IllegalStateException.class, () -> StorageRecords.keep("1_1", 0, linked));
        final List<Placement> missing = List.of(placement(1, 0), placement(9, 0));
        assertThrows(IllegalStateException.class, () -> StorageRecords.keep("1_1", 0, missing));
        final List<Placement> whole = List.of(placement(1, 0), placement(2, 0), placement(3, 0), placement(4, 0), placement(5, 0),
                                              placement(6, 0), placement(7, 0), placement(8, 0), placement(9, 0));
        assertEquals(List.of(placement(9, 0)), StorageRecords.keep("1_1", 0, whole));
    }
}
