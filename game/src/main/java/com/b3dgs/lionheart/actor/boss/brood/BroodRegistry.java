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
    /** Class of the behaviour BroodBoss. */
    private static final String BROOD_BOSS_CLASS = "BroodBoss";
    /** Class of the behaviour Egg. */
    private static final String EGG_CLASS = "Egg";
    /** Class of the behaviour Hatchling. */
    private static final String HATCHLING_CLASS = "Hatchling";
    /** Class of the behaviour Flutterer. */
    private static final String FLUTTERER_CLASS = "Flutterer";
    /** Class of the behaviour FollowingBox. */
    private static final String FOLLOWING_BOX_CLASS = "FollowingBox";
    /** Class of the behaviour RisingExplosion. */
    private static final String RISING_EXPLOSION_CLASS = "RisingExplosion";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(BROOD_BOSS), BROOD_BOSS_CLASS);
        classes.put(Integer.valueOf(EGG), EGG_CLASS);
        classes.put(Integer.valueOf(HATCHLING), HATCHLING_CLASS);
        classes.put(Integer.valueOf(FLUTTERER), FLUTTERER_CLASS);
        classes.put(Integer.valueOf(FOLLOWING_BOX), FOLLOWING_BOX_CLASS);
        classes.put(Integer.valueOf(RISING_EXPLOSION), RISING_EXPLOSION_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public BroodRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
