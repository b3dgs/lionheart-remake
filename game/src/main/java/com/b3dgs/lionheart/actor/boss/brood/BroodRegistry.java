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
package com.b3dgs.lionheart.actor.boss.brood;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a flying boss that lays eggs, and its brood. Owner: batch G15. Specs:
 * docs/reference/specs/bosses.md, one section per type.
 */
public final class BroodRegistry implements ActorRegistry
{
    /** Type 45: the boss: flies, attacks, lays eggs (section "Boss 1"). */
    public static final int BROOD_BOSS = 45;
    /** Type 46: falls, then hatches a hatchling (section "Objects of boss 1"). */
    public static final int EGG = 46;
    /** Type 47: jumps, then walks in its direction (section "Objects of boss 1"). */
    public static final int HATCHLING = 47;
    /** Type 51: flies towards the hero; once hit, stops and can be stood on (section "Objects of boss 1"). */
    public static final int FLUTTERER = 51;
    /** Type 52: an invisible platform or hit box that follows the boss (section "Objects of boss 1"). */
    public static final int FOLLOWING_BOX = 52;
    /** Type 53: an explosion that rises (section "Death of boss 1"). */
    public static final int RISING_EXPLOSION = 53;
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(BROOD_BOSS), ActorFactory.of(BroodBoss.class, BroodBoss::new));
        factories.put(Integer.valueOf(EGG), ActorFactory.of(Egg.class, Egg::new));
        factories.put(Integer.valueOf(HATCHLING), ActorFactory.of(Hatchling.class, Hatchling::new));
        factories.put(Integer.valueOf(FLUTTERER), ActorFactory.of(Flutterer.class, Flutterer::new));
        factories.put(Integer.valueOf(FOLLOWING_BOX), ActorFactory.of(FollowingBox.class, FollowingBox::new));
        factories.put(Integer.valueOf(RISING_EXPLOSION), ActorFactory.of(RisingExplosion.class, RisingExplosion::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public BroodRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
