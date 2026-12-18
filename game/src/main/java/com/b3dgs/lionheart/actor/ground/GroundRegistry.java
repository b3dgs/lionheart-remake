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
package com.b3dgs.lionheart.actor.ground;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: actors that rise from the ground or sink into it. Owner: batch G12. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class GroundRegistry implements ActorRegistry
{
    /** Type 17: comes out of the ground in two moves (section "Type 17: spike"). */
    public static final int SPIKE = 17;
    /** Type 22: floats, sinks while the hero stands on it (section "Type 22: floating platform"). */
    public static final int SINKING_PLATFORM = 22;
    /**
     * Type 24: comes out of the ground near the hero and puts out a tongue he can walk on (section "Type 24: alien with
     * a tongue").
     */
    public static final int TONGUE_RISER = 24;
    /** Class of the behaviour Spike. */
    private static final String SPIKE_CLASS = "Spike";
    /** Class of the behaviour SinkingPlatform. */
    private static final String SINKING_PLATFORM_CLASS = "SinkingPlatform";
    /** Class of the behaviour TongueRiser. */
    private static final String TONGUE_RISER_CLASS = "TongueRiser";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(SPIKE), SPIKE_CLASS);
        classes.put(Integer.valueOf(SINKING_PLATFORM), SINKING_PLATFORM_CLASS);
        classes.put(Integer.valueOf(TONGUE_RISER), TONGUE_RISER_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public GroundRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
