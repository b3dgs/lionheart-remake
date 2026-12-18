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
package com.b3dgs.lionheart.actor.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;
import com.b3dgs.lionheart.actor.walker.WalkerRegistry;

/**
 * Test {@link ActorCatalog}: every type of {@code original/enemies.tsv} in exactly one package, the packages of the
 * batches that run at the same time never shared, the classes named by behaviour.
 */
final class ActorCatalogTest
{
    /** The table of the types of the original, read for its column of types only. */
    private static final Path ENEMIES = Path.of("..", "original", "enemies.tsv");
    /** The column of the type. */
    private static final String TACTIC = "tactic";
    /** Number of types of the original. */
    private static final int TYPES = 100;
    /** Root of the packages of actors. */
    private static final String ROOT = "com.b3dgs.lionheart.actor.";
    /** A class named in a registry. */
    private static final Pattern CLASS = Pattern.compile("[A-Z][a-z]+([A-Z][a-z]+)*");
    /** Words of a world, a stage or an enemy of one world, never in a package or a class (rule 2 of game.md). */
    private static final List<String> FORBIDDEN = List.of("world",
                                                          "stage",
                                                          "swamp",
                                                          "castle",
                                                          "lava",
                                                          "ship",
                                                          "spider",
                                                          "wasp",
                                                          "dragon",
                                                          "drache",
                                                          "demon",
                                                          "ghost",
                                                          "fish",
                                                          "alien",
                                                          "kettle",
                                                          "godzilla",
                                                          "jabber",
                                                          "mampfer",
                                                          "statue",
                                                          "moon");

    /**
     * Get the types of the batches of docs/architecture.md, "Actors".
     * 
     * @return The types of each batch.
     */
    private static Map<String, Set<Integer>> batches()
    {
        final Map<String, Set<Integer>> batches = new TreeMap<>();
        batches.put("G08", types(0, range(2, 8), range(10, 16), 38, 39, 40, 54, 60));
        batches.put("G12", types(range(17, 26)));
        batches.put("G15", types(45, 46, 47, 51, 52, 53));
        batches.put("G16", types(27, 28));
        batches.put("G17", types(range(29, 37), range(41, 44)));
        batches.put("G18", types(48, 49, 50, 55, 56, 57, 58, 59, 61));
        batches.put("G19", types(range(65, 76), range(82, 86), range(89, 101)));
        batches.put("G20", types(62, 63, 64, 77, 78, 79, 80, 81, 87, 88));
        return batches;
    }

    /**
     * Get the numbers of a range.
     * 
     * @param first The first number.
     * @param last The last number.
     * @return The numbers.
     */
    private static int[] range(int first, int last)
    {
        return IntStream.rangeClosed(first, last).toArray();
    }

    /**
     * Join numbers and ranges.
     * 
     * @param parts Numbers or arrays of numbers.
     * @return The set.
     */
    private static Set<Integer> types(Object... parts)
    {
        final Set<Integer> set = new TreeSet<>();
        for (final Object part : parts)
        {
            if (part instanceof final int[] numbers)
            {
                Arrays.stream(numbers).forEach(set::add);
            }
            else
            {
                set.add((Integer) part);
            }
        }
        return set;
    }

    /**
     * Read the types of the original.
     * 
     * @return The distinct values of the column {@value #TACTIC}.
     * @throws IOException If the table cannot be read.
     */
    private static Set<Integer> readOriginalTypes() throws IOException
    {
        final List<String> lines = Files.readAllLines(ENEMIES, StandardCharsets.UTF_8);
        final int column = Arrays.asList(lines.get(0).split("\t")).indexOf(TACTIC);
        assertTrue(column >= 0, lines.get(0));
        final Set<Integer> types = new TreeSet<>();
        for (final String line : lines.subList(1, lines.size()))
        {
            if (!line.isBlank())
            {
                types.add(Integer.valueOf(line.split("\t")[column]));
            }
        }
        return types;
    }

    /**
     * Test that the catalog has exactly the types of the original.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testOriginalTypes() throws IOException
    {
        final Set<Integer> original = readOriginalTypes();

        assertEquals(TYPES, original.size());
        assertEquals(original, new ActorCatalog().getTypes());
    }

    /**
     * Test that each package of actors has one registry, and that the batches that write actors never share a
     * package.
     */
    @Test
    void testPackagesByBatch()
    {
        final Map<String, Set<Integer>> batches = batches();
        final Set<Integer> all = new TreeSet<>();
        batches.values().forEach(all::addAll);
        assertEquals(new ActorCatalog().getTypes(), all);

        final Set<String> packages = new HashSet<>();
        for (final ActorRegistry registry : ActorCatalog.createRegistries())
        {
            final String name = registry.getClass().getPackageName();
            assertTrue(packages.add(name), name);
            assertTrue(name.startsWith(ROOT), name);
            assertTrue(registry.getClass().getSimpleName().endsWith("Registry"), name);
            final List<String> owners = new ArrayList<>();
            batches.forEach((batch, types) ->
            {
                if (types.containsAll(registry.getFactories().keySet()))
                {
                    owners.add(batch);
                }
            });
            assertEquals(1, owners.size(), () -> name + " " + registry.getFactories().keySet() + " in " + owners);
        }
    }

    /**
     * Test that the packages and the classes are named by behaviour: no number, no world, stage or enemy of one world.
     */
    @Test
    void testNamesByBehaviour()
    {
        final ActorCatalog catalog = new ActorCatalog();
        for (final Integer type : catalog.getTypes())
        {
            final String name = catalog.getClassName(type.intValue());
            final String simple = name.substring(name.lastIndexOf('.') + 1);
            assertTrue(CLASS.matcher(simple).matches(), name);
            final String lower = name.substring(ROOT.length()).toLowerCase(Locale.ROOT);
            for (final String word : FORBIDDEN)
            {
                assertFalse(lower.contains(word), () -> name + " has " + word);
            }
        }
    }

    /**
     * Test the lookups of the catalog.
     */
    @Test
    void testLookups()
    {
        final ActorCatalog catalog = new ActorCatalog();

        assertEquals("com.b3dgs.lionheart.actor.walker.HoleJumper", catalog.getClassName(WalkerRegistry.HOLE_JUMPER));
        assertEquals(WalkerRegistry.class, catalog.getRegistry(WalkerRegistry.EATER).getClass());
        assertEquals(TYPES, catalog.getRegistries().size());
        assertThrows(IllegalArgumentException.class, () -> catalog.getRegistry(1));
        final Set<Integer> types = catalog.getTypes();
        final Integer zero = Integer.valueOf(0);
        assertThrows(UnsupportedOperationException.class, () -> types.remove(zero));
        final Map<Integer, ActorFactory> walkers = new WalkerRegistry().getFactories();
        final Integer one = Integer.valueOf(1);
        final ActorFactory other = ActorFactory.planned("Other");
        assertThrows(UnsupportedOperationException.class, () -> walkers.put(one, other));
        assertTrue(catalog.getFactory(WalkerRegistry.EATER).isAvailable());
    }

    /**
     * Test that a type in two registries is refused, and that a class of another package is kept as named.
     */
    @Test
    void testRegistries()
    {
        final List<ActorRegistry> twice = List.of(new WalkerRegistry(), new WalkerRegistry());
        assertThrows(IllegalStateException.class, () -> new ActorCatalog(twice));

        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>(new HashMap<>(Map.of(Integer.valueOf(200),
                                                                                                  ActorFactory.planned("com.example.Other"))));
        final ActorCatalog catalog = new ActorCatalog(List.of(() -> factories));

        assertEquals("com.example.Other", catalog.getClassName(200));
        assertFalse(catalog.getFactory(200).isAvailable());
        final ActorFactory factory = catalog.getFactory(200);
        assertThrows(UnsupportedOperationException.class, factory::create);
    }
}
