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
package com.b3dgs.lionheart.actor.catalog;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;
import com.b3dgs.lionheart.actor.boss.brood.BroodRegistry;
import com.b3dgs.lionheart.actor.boss.phased.PhasedRegistry;
import com.b3dgs.lionheart.actor.boss.segmented.SegmentedRegistry;
import com.b3dgs.lionheart.actor.boss.weakpoint.WeakPointRegistry;
import com.b3dgs.lionheart.actor.chain.ChainRegistry;
import com.b3dgs.lionheart.actor.climber.ClimberRegistry;
import com.b3dgs.lionheart.actor.device.DeviceRegistry;
import com.b3dgs.lionheart.actor.drifter.DrifterRegistry;
import com.b3dgs.lionheart.actor.duel.DuelRegistry;
import com.b3dgs.lionheart.actor.effect.EffectRegistry;
import com.b3dgs.lionheart.actor.eruption.EruptionRegistry;
import com.b3dgs.lionheart.actor.flyer.FlyerRegistry;
import com.b3dgs.lionheart.actor.ground.GroundRegistry;
import com.b3dgs.lionheart.actor.gunner.GunnerRegistry;
import com.b3dgs.lionheart.actor.launcher.LauncherRegistry;
import com.b3dgs.lionheart.actor.part.PartRegistry;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.actor.platform.PlatformRegistry;
import com.b3dgs.lionheart.actor.scroller.ScrollerRegistry;
import com.b3dgs.lionheart.actor.shooter.ShooterRegistry;
import com.b3dgs.lionheart.actor.stream.StreamRegistry;
import com.b3dgs.lionheart.actor.thrower.ThrowerRegistry;
import com.b3dgs.lionheart.actor.walker.WalkerRegistry;

// CHECKSTYLE OFF: ClassDataAbstractionCoupling|ClassFanOutComplexity
/**
 * Every type of actor of the game: the registries of all the packages of actors, joined. It is written once, with every
 * package; a batch adds its types and classes to the registry of its own package, never here. A type in two
 * registries is refused.
 */
public final class ActorCatalog
// CHECKSTYLE ON: ClassDataAbstractionCoupling|ClassFanOutComplexity
{
    /**
     * Create the registry of each package of actors.
     * 
     * @return The registries, in the order of the batches that own them.
     */
    public static List<ActorRegistry> createRegistries()
    {
        return List.of(new PlatformRegistry(),
                       new WalkerRegistry(),
                       new PickupRegistry(),
                       new EffectRegistry(),
                       new DeviceRegistry(),
                       new ShooterRegistry(),
                       new FlyerRegistry(),
                       new GroundRegistry(),
                       new PartRegistry(),
                       new BroodRegistry(),
                       new ClimberRegistry(),
                       new LauncherRegistry(),
                       new ChainRegistry(),
                       new DuelRegistry(),
                       new EruptionRegistry(),
                       new DrifterRegistry(),
                       new SegmentedRegistry(),
                       new ThrowerRegistry(),
                       new GunnerRegistry(),
                       new ScrollerRegistry(),
                       new WeakPointRegistry(),
                       new StreamRegistry(),
                       new PhasedRegistry());
    }

    /** The registry of each type. */
    private final NavigableMap<Integer, ActorRegistry> registries;

    /**
     * Create the catalog of every package of actors.
     * 
     * @throws IllegalStateException If a type is in two registries.
     */
    public ActorCatalog()
    {
        this(createRegistries());
    }

    /**
     * Create the catalog of some registries.
     * 
     * @param list The registries.
     * @throws IllegalStateException If a type is in two registries.
     */
    public ActorCatalog(List<ActorRegistry> list)
    {
        super();

        final NavigableMap<Integer, ActorRegistry> types = new TreeMap<>();
        for (final ActorRegistry registry : list)
        {
            for (final Integer type : registry.getFactories().keySet())
            {
                final ActorRegistry other = types.put(type, registry);
                if (other != null)
                {
                    throw new IllegalStateException("Type " + type
                                                    + " in "
                                                    + other.getClass().getName()
                                                    + " and "
                                                    + registry.getClass().getName());
                }
            }
        }
        registries = Collections.unmodifiableNavigableMap(types);
    }

    /**
     * Get every type.
     * 
     * @return The types, ascending.
     */
    public NavigableSet<Integer> getTypes()
    {
        return registries.navigableKeySet();
    }

    /**
     * Get the registry of each type.
     * 
     * @return The registry of each type, by ascending type.
     */
    public Map<Integer, ActorRegistry> getRegistries()
    {
        return registries;
    }

    /**
     * Get the registry of a type.
     * 
     * @param type The type.
     * @return The registry of its package.
     * @throws IllegalArgumentException If no registry has the type.
     */
    public ActorRegistry getRegistry(int type)
    {
        final ActorRegistry registry = registries.get(Integer.valueOf(type));
        if (registry == null)
        {
            throw new IllegalArgumentException("Unknown type of actor " + type);
        }
        return registry;
    }

    /**
     * Get the factory of the behaviour of a type.
     * 
     * @param type The type.
     * @return The factory, planned when the behaviour is not written yet.
     * @throws IllegalArgumentException If no registry has the type.
     */
    public ActorFactory getFactory(int type)
    {
        return getRegistry(type).getFactories().get(Integer.valueOf(type));
    }

    /**
     * Get the qualified name of the class of a type: a planned class is in the package of its registry.
     * 
     * @param type The type.
     * @return The qualified name of its class.
     * @throws IllegalArgumentException If no registry has the type.
     */
    public String getClassName(int type)
    {
        final ActorRegistry registry = getRegistry(type);
        return registry.getFactories().get(Integer.valueOf(type)).getQualifiedName(registry);
    }
}
