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
package com.b3dgs.lionheart.actor.part;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: parts placed or driven by another object. Owner: batch G12. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class PartRegistry implements ActorRegistry
{
    /** Type 25: no behaviour of its own: its creator places it (section "Type 25: passive part"). */
    public static final int PASSIVE_PART = 25;
    /** Class of the behaviour PassivePart. */
    private static final String PASSIVE_PART_CLASS = "PassivePart";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(PASSIVE_PART), PASSIVE_PART_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public PartRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
