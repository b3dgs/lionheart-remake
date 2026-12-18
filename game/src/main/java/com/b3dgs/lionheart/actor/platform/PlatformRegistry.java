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
package com.b3dgs.lionheart.actor.platform;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: platforms that move by themselves and carry the hero. Owner: batch G08. Specs:
 * docs/reference/specs/objects-common.md, one section per type.
 */
public final class PlatformRegistry implements ActorRegistry
{
    /** Type 0: visits a list of points (section "Type 0: linear platform"). */
    public static final int PATH_PLATFORM = 0;
    /**
     * Type 2: turns; the sword freezes it for a time, only then the hero can walk on it (section "Type 2: hit-me
     * platform").
     */
    public static final int FREEZABLE_PLATFORM = 2;
    /** Class of the behaviour PathPlatform. */
    private static final String PATH_PLATFORM_CLASS = "PathPlatform";
    /** Class of the behaviour FreezablePlatform. */
    private static final String FREEZABLE_PLATFORM_CLASS = "FreezablePlatform";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(PATH_PLATFORM), PATH_PLATFORM_CLASS);
        classes.put(Integer.valueOf(FREEZABLE_PLATFORM), FREEZABLE_PLATFORM_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public PlatformRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
