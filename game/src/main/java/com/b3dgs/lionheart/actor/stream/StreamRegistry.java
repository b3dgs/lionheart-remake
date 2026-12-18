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
package com.b3dgs.lionheart.actor.stream;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: actors of the water: the stream and what lives in it. Owner: batch G20. Specs:
 * docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class StreamRegistry implements ActorRegistry
{
    /** Type 62: a marker without picture nor contact that sets the speed of the water (section "62 WaterSpeed"). */
    public static final int STREAM_MARKER = 62;
    /** Type 63: shoots at a rhythm, can be stood on (section "63 StoneHead"). */
    public static final int SPITTING_HEAD = 63;
    /** Type 64: leaps towards the hero (section "64 SuperFish"). */
    public static final int LEAPER = 64;
    /** Name of the class of the behaviour StreamMarker. */
    private static final String STREAM_MARKER_CLASS = "StreamMarker";
    /** Name of the class of the behaviour SpittingHead. */
    private static final String SPITTING_HEAD_CLASS = "SpittingHead";
    /** Name of the class of the behaviour Leaper. */
    private static final String LEAPER_CLASS = "Leaper";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(STREAM_MARKER), ActorFactory.planned(STREAM_MARKER_CLASS));
        factories.put(Integer.valueOf(SPITTING_HEAD), ActorFactory.planned(SPITTING_HEAD_CLASS));
        factories.put(Integer.valueOf(LEAPER), ActorFactory.planned(LEAPER_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public StreamRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
