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
package com.b3dgs.lionheart.actor.duel;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a fighter in a duel with the hero, and what closes the way. Owner: batch G17. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class DuelRegistry implements ActorRegistry
{
    /**
     * Type 41: answers the place, the direction and the attack of the hero, no randomness (section "Type 41: hooded
     * fighter").
     */
    public static final int DUELIST = 41;
    /** Type 42: blocks the way behind the duelist (section "Type 42: post"). */
    public static final int BARRIER = 42;
    /** Class of the behaviour Duelist. */
    private static final String DUELIST_CLASS = "Duelist";
    /** Class of the behaviour Barrier. */
    private static final String BARRIER_CLASS = "Barrier";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(DUELIST), DUELIST_CLASS);
        classes.put(Integer.valueOf(BARRIER), BARRIER_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public DuelRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
