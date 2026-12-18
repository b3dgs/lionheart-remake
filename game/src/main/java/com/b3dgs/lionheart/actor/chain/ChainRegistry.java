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
package com.b3dgs.lionheart.actor.chain;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: chains that turn or swing, and their links. Owner: batch G17. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class ChainRegistry implements ActorRegistry
{
    /** Type 34: turns a chain of fire balls around its center (section "Type 34: rotating fire chain"). */
    public static final int ROTATING_CHAIN = 34;
    /** Type 35: a fire ball of a turning chain (section "Types 35 and 37: links of a turning chain"). */
    public static final int CHAIN_BALL = 35;
    /** Type 36: a platform or a ball swinging on a chain (section "Type 36: swinging platform or ball"). */
    public static final int SWINGING_PLATFORM = 36;
    /** Type 37: the end piece of a chain (section "Types 35 and 37: links of a turning chain"). */
    public static final int CHAIN_END = 37;
    /** Name of the class of the behaviour RotatingChain. */
    private static final String ROTATING_CHAIN_CLASS = "RotatingChain";
    /** Name of the class of the behaviour ChainLink. */
    private static final String CHAIN_LINK_CLASS = "ChainLink";
    /** Name of the class of the behaviour SwingingPlatform. */
    private static final String SWINGING_PLATFORM_CLASS = "SwingingPlatform";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(ROTATING_CHAIN), ActorFactory.planned(ROTATING_CHAIN_CLASS));
        factories.put(Integer.valueOf(CHAIN_BALL), ActorFactory.planned(CHAIN_LINK_CLASS));
        factories.put(Integer.valueOf(SWINGING_PLATFORM), ActorFactory.planned(SWINGING_PLATFORM_CLASS));
        factories.put(Integer.valueOf(CHAIN_END), ActorFactory.planned(CHAIN_LINK_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public ChainRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
