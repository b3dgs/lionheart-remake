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
package com.b3dgs.lionheart.actor.climber;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: climbers of walls and ceilings. Owner: batch G16. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class ClimberRegistry implements ActorRegistry
{
    /**
     * Type 27: small; may start on the ceiling and drop; also made by generators and by the hunting climber (section
     * "Type 27: small spider").
     */
    public static final int DROPPING_CLIMBER = 27;
    /**
     * Type 28: every choice from the place of the hero and its counters, no randomness (section "Type 28: big spider").
     */
    public static final int HUNTING_CLIMBER = 28;
    /** Name of the class of the behaviour DroppingClimber. */
    private static final String DROPPING_CLIMBER_CLASS = "DroppingClimber";
    /** Name of the class of the behaviour HuntingClimber. */
    private static final String HUNTING_CLIMBER_CLASS = "HuntingClimber";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(DROPPING_CLIMBER), ActorFactory.planned(DROPPING_CLIMBER_CLASS));
        factories.put(Integer.valueOf(HUNTING_CLIMBER), ActorFactory.planned(HUNTING_CLIMBER_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public ClimberRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
