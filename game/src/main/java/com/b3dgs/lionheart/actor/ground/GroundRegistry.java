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

import com.b3dgs.lionheart.actor.ActorFactory;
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
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(SPIKE), ActorFactory.of(Spike.class, Spike::new));
        factories.put(Integer.valueOf(SINKING_PLATFORM), ActorFactory.of(SinkingPlatform.class, SinkingPlatform::new));
        factories.put(Integer.valueOf(TONGUE_RISER), ActorFactory.of(TongueRiser.class, TongueRiser::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public GroundRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
