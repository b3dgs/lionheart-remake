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
package com.b3dgs.lionheart.actor.thrower;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: throwers and what they throw. Owner: batch G19. Specs:
 * docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class ThrowerRegistry implements ActorRegistry
{
    /** Type 66: throws a stone (section "66 Katapult"). */
    public static final int CATAPULT = 66;
    /** Type 67: waits until freed; can be stood on and carries the hero (section "67 KataStone"). */
    public static final int CATAPULT_STONE = 67;
    /** Type 68: throws barrels (section "68 FasslSepp"). */
    public static final int BARREL_THROWER = 68;
    /** Type 69: a barrel that explodes (section "69 FasslBomb"). */
    public static final int BARREL = 69;
    /** Type 70: an explosion that hurts (section "70 FBExplo"). */
    public static final int BLAST = 70;
    /** Type 99: throws grenades (section "99 GranatenSchmeissa"). */
    public static final int GRENADE_THROWER = 99;
    /** Type 100: falls faster and faster, explodes on the ground (section "100 Granate"). */
    public static final int GRENADE = 100;
    /** Name of the class of the behaviour Catapult. */
    private static final String CATAPULT_CLASS = "Catapult";
    /** Name of the class of the behaviour CatapultStone. */
    private static final String CATAPULT_STONE_CLASS = "CatapultStone";
    /** Name of the class of the behaviour BarrelThrower. */
    private static final String BARREL_THROWER_CLASS = "BarrelThrower";
    /** Name of the class of the behaviour Barrel. */
    private static final String BARREL_CLASS = "Barrel";
    /** Name of the class of the behaviour Blast. */
    private static final String BLAST_CLASS = "Blast";
    /** Name of the class of the behaviour GrenadeThrower. */
    private static final String GRENADE_THROWER_CLASS = "GrenadeThrower";
    /** Name of the class of the behaviour Grenade. */
    private static final String GRENADE_CLASS = "Grenade";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(CATAPULT), ActorFactory.planned(CATAPULT_CLASS));
        factories.put(Integer.valueOf(CATAPULT_STONE), ActorFactory.planned(CATAPULT_STONE_CLASS));
        factories.put(Integer.valueOf(BARREL_THROWER), ActorFactory.planned(BARREL_THROWER_CLASS));
        factories.put(Integer.valueOf(BARREL), ActorFactory.planned(BARREL_CLASS));
        factories.put(Integer.valueOf(BLAST), ActorFactory.planned(BLAST_CLASS));
        factories.put(Integer.valueOf(GRENADE_THROWER), ActorFactory.planned(GRENADE_THROWER_CLASS));
        factories.put(Integer.valueOf(GRENADE), ActorFactory.planned(GRENADE_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public ThrowerRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
