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
    /** Class of the behaviour Target. */
    private static final String TARGET_CLASS = "Target";
    /** Class of the behaviour Checkpoint. */
    private static final String CHECKPOINT_CLASS = "Checkpoint";
    /** Class of the behaviour Generator. */
    private static final String GENERATOR_CLASS = "Generator";
    /** Class of the behaviour BreakableTiles. */
    private static final String BREAKABLE_TILES_CLASS = "BreakableTiles";
    /** Class of the behaviour BreakablePart. */
    private static final String BREAKABLE_PART_CLASS = "BreakablePart";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(TARGET), TARGET_CLASS);
        classes.put(Integer.valueOf(CHECKPOINT), CHECKPOINT_CLASS);
        classes.put(Integer.valueOf(GENERATOR), GENERATOR_CLASS);
        classes.put(Integer.valueOf(BREAKABLE_TILES), BREAKABLE_TILES_CLASS);
        classes.put(Integer.valueOf(BREAKABLE_PART), BREAKABLE_PART_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public DeviceRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
