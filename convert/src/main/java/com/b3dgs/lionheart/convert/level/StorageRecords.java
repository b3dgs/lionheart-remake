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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The storage records of the original, left out of the converted placements (docs/levels.md, "Objects of a level";
 * owner's decision of 2026-12-21, batch G24d F2).
 *
 * <p>
 * The Amiga game keeps one record of each enemy kind of a stage packed in an area the hero never reaches (a storage
 * cluster), so that its objects created at runtime (explosions, parts, invisibility, crystal stars, shots) have their
 * graphics loaded. The remake takes the kind of a runtime object from the stage file ({@link Roles}, the
 * {@code objects} of {@code stage.json}) or from a constant of the type file, so these records are not needed; with the
 * spawn of a record seen by a fast view (cheat flight), they would appear inside the ground. Each listed record is
 * packed with records of other kinds, on no ground the hero reaches, not attached and attached by none, of no revive
 * type, and referenced by no stage file, playtest or test. The other records keep their numbers.
 *
 * <p>
 * Kept as doubtful (not listed): 1_e record 2, 2_2 normal records 100 to 104, 6_e records 1 to 4, and the generator of
 * 4_1 and its ball (normal records 32 and 33).
 */
final class StorageRecords
{
    /** Separator of a stage and its version. */
    private static final String SLASH = "/";

    // CHECKSTYLE OFF: MagicNumber
    /**
     * The removed record numbers, by stage and hard flag ({@code 0} or {@code 1}): the key is {@code stage/hard}, the
     * value the bounds of its ranges of numbers, both included.
     */
    private static final Map<String, Set<Integer>> REMOVED = Map.ofEntries(entry("1_1/0", 1, 8),
                                                                           entry("1_1/1", 1, 8),
                                                                           entry("1_2/0", 52, 59),
                                                                           entry("1_2/1", 55, 62),
                                                                           entry("1_3/0", 1, 8),
                                                                           entry("1_3/1", 1, 8),
                                                                           entry("2_1/0", 45, 49),
                                                                           entry("2_1/1", 57, 61),
                                                                           entry("2_2/0", 96, 99),
                                                                           entry("2_2/1", 116, 120),
                                                                           entry("3_1/0", 74, 75, 107, 117),
                                                                           entry("3_1/1", 105, 106, 139, 149),
                                                                           entry("3_2/0", 10, 15, 17, 19, 21, 24),
                                                                           entry("3_2/1", 11, 16, 18, 20, 22, 25),
                                                                           entry("3_3/0", 67, 79),
                                                                           entry("3_3/1", 76, 88),
                                                                           entry("4_1/0", 28, 31, 34, 35, 125, 130),
                                                                           entry("4_1/1", 29, 32, 36, 37, 128, 133),
                                                                           entry("7_1/0", 1, 9),
                                                                           entry("7_1/1", 1, 9),
                                                                           entry("8_1/0", 1, 9),
                                                                           entry("8_1/1", 1, 9));
    // CHECKSTYLE ON: MagicNumber

    /**
     * Get the removed records of a version of a stage.
     *
     * @param stage The stage identifier ({@code 1_1}).
     * @param hard {@code 1} for the records of the hard version, {@code 0} for the normal ones.
     * @return The removed record numbers, empty for none.
     */
    static Set<Integer> removed(String stage, int hard)
    {
        return REMOVED.getOrDefault(stage + SLASH + hard, Set.of());
    }

    /**
     * Get the records of a version of a stage without its storage records.
     *
     * @param stage The stage identifier ({@code 1_1}).
     * @param hard {@code 1} for the records of the hard version, {@code 0} for the normal ones.
     * @param objects The records of that version, in their order.
     * @return The kept records, in their order, with their numbers.
     * @throws IllegalStateException If a removed record is missing, attached or attached by a kept record.
     */
    static List<Placement> keep(String stage, int hard, List<Placement> objects)
    {
        final Set<Integer> removed = removed(stage, hard);
        final Set<Integer> found = new TreeSet<>();
        for (final Placement object : objects)
        {
            if (removed.contains(Integer.valueOf(object.number())))
            {
                found.add(Integer.valueOf(object.number()));
                if (object.attached() != 0)
                {
                    throw new IllegalStateException(stage + SLASH + hard + " storage record " + object.number()
                                                    + " is attached to " + object.attached());
                }
            }
            else if (removed.contains(Integer.valueOf(object.attached())))
            {
                throw new IllegalStateException(stage + SLASH + hard + " record " + object.number()
                                                + " is attached to the storage record " + object.attached());
            }
        }
        if (found.size() != removed.size())
        {
            throw new IllegalStateException(stage + SLASH + hard + " storage records " + removed + " found " + found);
        }
        return objects.stream().filter(object -> !removed.contains(Integer.valueOf(object.number()))).toList();
    }

    /**
     * Get an entry of the table.
     * 
     * @param key The stage and its hard flag, {@code stage/hard}.
     * @param bounds The first and last number of each range, both included.
     * @return The entry, the numbers of its ranges.
     */
    private static Map.Entry<String, Set<Integer>> entry(String key, int... bounds)
    {
        final Set<Integer> numbers = new TreeSet<>();
        for (int i = 0; i < bounds.length; i += 2)
        {
            for (int number = bounds[i]; number <= bounds[i + 1]; number++)
            {
                numbers.add(Integer.valueOf(number));
            }
        }
        return Map.entry(key, Set.copyOf(numbers));
    }

    /**
     * Private constructor.
     */
    private StorageRecords()
    {
        throw new UnsupportedOperationException();
    }
}
