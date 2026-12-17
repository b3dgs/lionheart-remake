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
package com.b3dgs.lionheart.actor.drifter;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: actors that drift: stones that float or burn, a charger that rushes past its target.
 * Owner: batch G18. Specs: docs/reference/specs/objects-swamp-tower.md and
 * docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class DrifterRegistry implements ActorRegistry
{
    /** Type 55: a platform with a delay, can be walked on (section "Type 55: burning stone"). */
    public static final int BURNING_PLATFORM = 55;
    /** Type 59: floats; can be hit and stood on, hurts nobody (section "59 MovingStone"). */
    public static final int FLOATING_STONE = 59;
    /** Type 61: waits, then rushes past its target (section "61 SecretGhost"). */
    public static final int CHARGER = 61;
    /** Class of the behaviour BurningPlatform. */
    private static final String BURNING_PLATFORM_CLASS = "BurningPlatform";
    /** Class of the behaviour FloatingStone. */
    private static final String FLOATING_STONE_CLASS = "FloatingStone";
    /** Class of the behaviour Charger. */
    private static final String CHARGER_CLASS = "Charger";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(BURNING_PLATFORM), BURNING_PLATFORM_CLASS);
        classes.put(Integer.valueOf(FLOATING_STONE), FLOATING_STONE_CLASS);
        classes.put(Integer.valueOf(CHARGER), CHARGER_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public DrifterRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
