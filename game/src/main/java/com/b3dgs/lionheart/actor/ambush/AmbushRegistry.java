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
package com.b3dgs.lionheart.actor.ambush;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: actors that wait for the hero to come near, then attack. Owner: batch G38. The original
 * has none of them (docs/remake/desert.md, "Actors").
 */
public final class AmbushRegistry implements ActorRegistry
{
    /** Type 105: walks to and fro, and strikes the hero in front (desert.md, "Actors"). */
    public static final int STRIKER = 105;
    /** Type 106: hidden in the ground, rises near the hero and sways (desert.md, "Actors"). */
    public static final int LURKER = 106;
    /** Type 107: flies in waves and dives at the hero under it (desert.md, "Actors"). */
    public static final int WAVE_DIVER = 107;
    /** The factory of each type, of the package. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(STRIKER), ActorFactory.of(Striker::new));
        factories.put(Integer.valueOf(LURKER), ActorFactory.of(Lurker::new));
        factories.put(Integer.valueOf(WAVE_DIVER), ActorFactory.of(WaveDiver::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public AmbushRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
