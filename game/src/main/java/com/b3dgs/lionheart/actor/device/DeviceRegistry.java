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
package com.b3dgs.lionheart.actor.device;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: devices of a stage: checkpoints, generators, breakable tiles, targets. Owner: batch
 * G08. Specs: docs/reference/specs/objects-common.md, one section per type.
 */
public final class DeviceRegistry implements ActorRegistry
{
    /** Type 6: flashes when hit and does nothing else (section "Type 6: special object"). */
    public static final int TARGET = 6;
    /** Type 12: acts once when the hero touches it (section "Type 12: revive point"). */
    public static final int CHECKPOINT = 12;
    /** Type 13: creates copies of its attached record (section "Type 13: generator"). */
    public static final int GENERATOR = 13;
    /**
     * Type 14: keeps a breakable part on each destructible tile near the hero (section "Type 14: destroy generator").
     */
    public static final int BREAKABLE_TILES = 14;
    /** Type 15: a destructible tile the sword breaks (section "Type 15: destroy part"). */
    public static final int BREAKABLE_PART = 15;
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(TARGET), ActorFactory.of(Target.class, Target::new));
        factories.put(Integer.valueOf(CHECKPOINT), ActorFactory.of(Checkpoint.class, Checkpoint::new));
        factories.put(Integer.valueOf(GENERATOR), ActorFactory.of(Generator.class, Generator::new));
        factories.put(Integer.valueOf(BREAKABLE_TILES), ActorFactory.of(BreakableTiles.class, BreakableTiles::new));
        factories.put(Integer.valueOf(BREAKABLE_PART), ActorFactory.of(BreakablePart.class, BreakablePart::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public DeviceRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
