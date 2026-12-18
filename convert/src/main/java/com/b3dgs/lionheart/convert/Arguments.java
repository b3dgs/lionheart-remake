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
package com.b3dgs.lionheart.convert;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The arguments of the command line: {@code <converter...|all> [--original <dir>] [--resources <dir>] [--check]}.
 * 
 * @param converters The converters to run, in the order of the registry.
 * @param original The folder of the original material.
 * @param resources The folder of the resources of the game.
 * @param check {@code true} to convert into a temporary folder and compare with the resources.
 */
record Arguments(List<Converter> converters, Path original, Path resources, boolean check)
{
    /** Every converter. */
    static final String ALL = "all";
    /** Option of the folder of the original material. */
    static final String OPTION_ORIGINAL = "--original";
    /** Option of the folder of the resources. */
    static final String OPTION_RESOURCES = "--resources";
    /** Option of the check. */
    static final String OPTION_CHECK = "--check";
    /** Default folder of the original material, from the root of the repository. */
    static final Path DEFAULT_ORIGINAL = Path.of("original");
    /** Default folder of the resources of the game, from the root of the repository. */
    static final Path DEFAULT_RESOURCES = Path.of("game", "src", "main", "resources");

    /**
     * Read the arguments.
     * 
     * @param args The arguments of the command line.
     * @param known The converters of the registry.
     * @return The arguments.
     * @throws IllegalArgumentException If an argument is unknown, an option has no value or no converter is named.
     */
    static Arguments parse(String[] args, List<Converter> known)
    {
        final List<String> names = new ArrayList<>();
        Path original = DEFAULT_ORIGINAL;
        Path resources = DEFAULT_RESOURCES;
        boolean check = false;
        int i = 0;
        while (i < args.length)
        {
            final String arg = args[i];
            if (OPTION_ORIGINAL.equals(arg) || OPTION_RESOURCES.equals(arg))
            {
                if (i + 1 >= args.length)
                {
                    throw new IllegalArgumentException("No folder after " + arg);
                }
                final Path folder = Path.of(args[i + 1]);
                if (OPTION_ORIGINAL.equals(arg))
                {
                    original = folder;
                }
                else
                {
                    resources = folder;
                }
                i++;
            }
            else if (OPTION_CHECK.equals(arg))
            {
                check = true;
            }
            else if (arg.startsWith("-"))
            {
                throw new IllegalArgumentException("Unknown option " + arg);
            }
            else
            {
                names.add(arg);
            }
            i++;
        }
        return new Arguments(select(names, known), original, resources, check);
    }

    /**
     * Select the converters named, in the order of the registry.
     * 
     * @param names The names given, or {@link #ALL}.
     * @param known The converters of the registry.
     * @return The converters named.
     * @throws IllegalArgumentException If a name is unknown or none is given.
     */
    private static List<Converter> select(List<String> names, List<Converter> known)
    {
        if (names.isEmpty())
        {
            throw new IllegalArgumentException("No converter named");
        }
        final List<String> found = new ArrayList<>();
        for (final Converter converter : known)
        {
            found.add(converter.getName());
        }
        for (final String name : names)
        {
            if (!ALL.equals(name) && !found.contains(name))
            {
                throw new IllegalArgumentException("Unknown converter " + name);
            }
        }
        final List<Converter> selected = new ArrayList<>();
        for (final Converter converter : known)
        {
            if (names.contains(ALL) || names.contains(converter.getName()))
            {
                selected.add(converter);
            }
        }
        return selected;
    }
}
