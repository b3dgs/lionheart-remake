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
package com.b3dgs.lionheart.actor;

import java.util.function.Supplier;
import java.util.function.ToDoubleBiFunction;

/**
 * The factory of the behaviour of a type of actor, the value of a registry ({@link ActorRegistry}): it creates one
 * behaviour per object. A type whose batch has not written its behaviour yet has a planned factory, with only the name
 * of its class: it creates nothing, and the spawn leaves its records alone.
 */
public final class ActorFactory
{
    /** Separator of a qualified class name. */
    private static final char DOT = '.';
    /** No reach: the area of the record alone. */
    private static final ToDoubleBiFunction<Placed, ActorSet> NO_REACH = (placed, set) -> 0.0;

    /**
     * Create the factory of a written behaviour.
     * 
     * @param type The class of the behaviour.
     * @param supplier Creates a new behaviour, one per object.
     * @return The factory.
     */
    public static ActorFactory of(Class<? extends ActorBehaviour> type, Supplier<? extends ActorBehaviour> supplier)
    {
        return new ActorFactory(type.getName(), supplier, NO_REACH);
    }

    /**
     * Create the factory of a written behaviour whose parts reach beyond the area of its record.
     * 
     * @param type The class of the behaviour.
     * @param supplier Creates a new behaviour, one per object.
     * @param reach The reach of its parts: from the record and the kinds of the stage (for the sizes of the parts), the
     *            reach around the area of the record, meters, 0 for none.
     * @return The factory.
     */
    public static ActorFactory of(Class<? extends ActorBehaviour> type,
                                  Supplier<? extends ActorBehaviour> supplier,
                                  ToDoubleBiFunction<Placed, ActorSet> reach)
    {
        return new ActorFactory(type.getName(), supplier, reach);
    }

    /**
     * Create the factory of a behaviour not written yet.
     * 
     * @param name The simple name of its planned class, in the package of the registry.
     * @return The factory, {@link #isAvailable()} {@code false}.
     */
    public static ActorFactory planned(String name)
    {
        return new ActorFactory(name, null, NO_REACH);
    }

    /** The name of the class: qualified when written, simple when planned. */
    private final String name;
    /** Creates the behaviours, {@code null} when planned. */
    private final Supplier<? extends ActorBehaviour> supplier;
    /** The reach of the parts. */
    private final ToDoubleBiFunction<Placed, ActorSet> reach;

    /**
     * Create a factory.
     * 
     * @param name The name of the class.
     * @param supplier Creates the behaviours, {@code null} when planned.
     * @param reach The reach of the parts.
     */
    private ActorFactory(String name,
                         Supplier<? extends ActorBehaviour> supplier,
                         ToDoubleBiFunction<Placed, ActorSet> reach)
    {
        super();

        this.name = name;
        this.supplier = supplier;
        this.reach = reach;
    }

    /**
     * Get the reach of the parts of the behaviour beyond the area of its record: the parts it places around itself, as
     * the balls of a rotating chain or the links and the end piece of a swinging platform. The spawn widens the area of
     * the record by it plus {@link ActorSpawn#CREATION}, to create and remove the actor as a whole, not by its pivot
     * alone.
     * 
     * @return The reach from the record and the kinds of the stage, meters, 0 for none.
     */
    public ToDoubleBiFunction<Placed, ActorSet> getReach()
    {
        return reach;
    }

    /**
     * Get the name of the class of the behaviour.
     * 
     * @return The qualified name when written, the simple name in the package of the registry when planned.
     */
    public String getName()
    {
        return name;
    }

    /**
     * Get the qualified name of the class of the behaviour.
     * 
     * @param registry The registry that holds the factory: a planned class is in its package.
     * @return The qualified name.
     */
    public String getQualifiedName(ActorRegistry registry)
    {
        if (name.indexOf(DOT) >= 0)
        {
            return name;
        }
        final String registryName = registry.getClass().getName();
        return registryName.substring(0, registryName.lastIndexOf(DOT) + 1) + name;
    }

    /**
     * Tell if the behaviour is written.
     * 
     * @return {@code true} if {@link #create()} creates a behaviour.
     */
    public boolean isAvailable()
    {
        return supplier != null;
    }

    /**
     * Create the behaviour of one object.
     * 
     * @return The new behaviour.
     * @throws UnsupportedOperationException If the behaviour is only planned.
     */
    public ActorBehaviour create()
    {
        if (supplier == null)
        {
            throw new UnsupportedOperationException("Behaviour not written yet: " + name);
        }
        return supplier.get();
    }
}
