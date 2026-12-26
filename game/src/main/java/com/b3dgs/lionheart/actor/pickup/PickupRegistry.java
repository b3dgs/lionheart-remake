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
package com.b3dgs.lionheart.actor.pickup;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: what the hero takes: one class, the effect of each type in its data. Specs:
 * docs/reference/specs/objects-common.md, one section per type.
 */
public final class PickupRegistry implements ActorRegistry
{
    /** Type 5: a crystal; a hundred of them give a heart (section "Type 5: crystal"). */
    public static final int CRYSTAL = 5;
    /** Type 38: one hit point back (section "Type 38: small potion"). */
    public static final int SMALL_POTION = 38;
    /** Type 39: every hit point back (section "Type 39: big potion"). */
    public static final int BIG_POTION = 39;
    /** Type 40: one life more (section "Type 40: extra life"). */
    public static final int EXTRA_LIFE = 40;
    /** Type 54: the level of the sword given by its parameter (section "Type 54: sword"). */
    public static final int SWORD = 54;
    /** Type 60: the amulet (section "Type 60: amulet"). */
    public static final int AMULET = 60;
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(CRYSTAL), ActorFactory.of(Pickup::new));
        factories.put(Integer.valueOf(SMALL_POTION), ActorFactory.of(Pickup::new));
        factories.put(Integer.valueOf(BIG_POTION), ActorFactory.of(Pickup::new));
        factories.put(Integer.valueOf(EXTRA_LIFE), ActorFactory.of(Pickup::new));
        factories.put(Integer.valueOf(SWORD), ActorFactory.of(Pickup::new));
        factories.put(Integer.valueOf(AMULET), ActorFactory.of(Pickup::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Tell if a type is one that the hero takes.
     * 
     * @param type The type.
     * @return {@code true} for a pickup.
     */
    public static boolean isPickup(int type)
    {
        return FACTORIES.containsKey(Integer.valueOf(type));
    }

    /**
     * Create the registry.
     */
    public PickupRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
