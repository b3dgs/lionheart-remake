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
    /** Name of the class of the behaviour BroodBoss. */
    private static final String BROOD_BOSS_CLASS = "BroodBoss";
    /** Name of the class of the behaviour Egg. */
    private static final String EGG_CLASS = "Egg";
    /** Name of the class of the behaviour Hatchling. */
    private static final String HATCHLING_CLASS = "Hatchling";
    /** Name of the class of the behaviour Flutterer. */
    private static final String FLUTTERER_CLASS = "Flutterer";
    /** Name of the class of the behaviour FollowingBox. */
    private static final String FOLLOWING_BOX_CLASS = "FollowingBox";
    /** Name of the class of the behaviour RisingExplosion. */
    private static final String RISING_EXPLOSION_CLASS = "RisingExplosion";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(BROOD_BOSS), ActorFactory.planned(BROOD_BOSS_CLASS));
        factories.put(Integer.valueOf(EGG), ActorFactory.planned(EGG_CLASS));
        factories.put(Integer.valueOf(HATCHLING), ActorFactory.planned(HATCHLING_CLASS));
        factories.put(Integer.valueOf(FLUTTERER), ActorFactory.planned(FLUTTERER_CLASS));
        factories.put(Integer.valueOf(FOLLOWING_BOX), ActorFactory.planned(FOLLOWING_BOX_CLASS));
        factories.put(Integer.valueOf(RISING_EXPLOSION), ActorFactory.planned(RISING_EXPLOSION_CLASS));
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
