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
package com.b3dgs.lionheart.actor.flyer;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: flyers that follow their own line. Owner: batch G12. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class FlyerRegistry implements ActorRegistry
{
    /** Type 23: flies in a straight line (section "Type 23: straight flyer"). */
    public static final int STRAIGHT_FLYER = 23;
    /**
     * Type 26: flies between two points; a hit stuns it and the hero can walk on it (section "Type 26: flying shell").
     */
    public static final int SHUTTLE_FLYER = 26;
    /** Name of the class of the behaviour StraightFlyer. */
    private static final String STRAIGHT_FLYER_CLASS = "StraightFlyer";
    /** Name of the class of the behaviour ShuttleFlyer. */
    private static final String SHUTTLE_FLYER_CLASS = "ShuttleFlyer";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(STRAIGHT_FLYER), ActorFactory.planned(STRAIGHT_FLYER_CLASS));
        factories.put(Integer.valueOf(SHUTTLE_FLYER), ActorFactory.planned(SHUTTLE_FLYER_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public FlyerRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
