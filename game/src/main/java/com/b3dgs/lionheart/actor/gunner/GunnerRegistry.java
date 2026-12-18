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
package com.b3dgs.lionheart.actor.gunner;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: guns, their beams, and the guards of the ship. Owner: batch G19. Specs:
 * docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class GunnerRegistry implements ActorRegistry
{
    /** Type 65: shoots at a rhythm, can be stood on (section "65 ShipHead"). */
    public static final int TURRET_HEAD = 65;
    /** Type 71: a gun that burns for a time (section "71 Laser"). */
    public static final int LASER = 71;
    /** Type 72: the flash of the gun (section "72, 73 LaserFlash"). */
    public static final int LASER_FLASH = 72;
    /** Type 73: the flash of the gun that hurts (section "72, 73 LaserFlash"). */
    public static final int LASER_BEAM = 73;
    /** Type 74: harmless dust (section "74 LaserDust"). */
    public static final int LASER_DUST = 74;
    /** Type 75: flies across and descends (section "75 ShipFlugi"). */
    public static final int DIVING_FLYER = 75;
    /** Type 76: guards its area; one of them is the boss of the ship (section "76 Killer"). */
    public static final int AREA_GUARD = 76;
    /** Name of the class of the behaviour TurretHead. */
    private static final String TURRET_HEAD_CLASS = "TurretHead";
    /** Name of the class of the behaviour Laser. */
    private static final String LASER_CLASS = "Laser";
    /** Name of the class of the behaviour LaserFlash. */
    private static final String LASER_FLASH_CLASS = "LaserFlash";
    /** Name of the class of the behaviour LaserDust. */
    private static final String LASER_DUST_CLASS = "LaserDust";
    /** Name of the class of the behaviour DivingFlyer. */
    private static final String DIVING_FLYER_CLASS = "DivingFlyer";
    /** Name of the class of the behaviour AreaGuard. */
    private static final String AREA_GUARD_CLASS = "AreaGuard";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(TURRET_HEAD), ActorFactory.planned(TURRET_HEAD_CLASS));
        factories.put(Integer.valueOf(LASER), ActorFactory.planned(LASER_CLASS));
        factories.put(Integer.valueOf(LASER_FLASH), ActorFactory.planned(LASER_FLASH_CLASS));
        factories.put(Integer.valueOf(LASER_BEAM), ActorFactory.planned(LASER_FLASH_CLASS));
        factories.put(Integer.valueOf(LASER_DUST), ActorFactory.planned(LASER_DUST_CLASS));
        factories.put(Integer.valueOf(DIVING_FLYER), ActorFactory.planned(DIVING_FLYER_CLASS));
        factories.put(Integer.valueOf(AREA_GUARD), ActorFactory.planned(AREA_GUARD_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public GunnerRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
