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
 * behaviour per object.
 */
public final class ActorFactory
{
    /** No reach: the area of the record alone. */
    private static final ToDoubleBiFunction<Placed, ActorSet> NO_REACH = (placed, set) -> 0.0;

    /**
     * Create the factory of a written behaviour.
     * 
     * @param supplier Creates a new behaviour, one per object.
     * @return The factory.
     */
    public static ActorFactory of(Supplier<? extends ActorBehaviour> supplier)
    {
        return new ActorFactory(supplier, NO_REACH);
    }

    /**
     * Create the factory of a written behaviour whose parts reach beyond the area of its record.
     * 
     * @param supplier Creates a new behaviour, one per object.
     * @param reach The reach of its parts: from the record and the kinds of the stage (for the sizes of the parts), the
     *            reach around the area of the record, meters, 0 for none.
     * @return The factory.
     */
    public static ActorFactory of(Supplier<? extends ActorBehaviour> supplier,
                                  ToDoubleBiFunction<Placed, ActorSet> reach)
    {
        return new ActorFactory(supplier, reach);
    }

    /** Creates the behaviours. */
    private final Supplier<? extends ActorBehaviour> supplier;
    /** The reach of the parts. */
    private final ToDoubleBiFunction<Placed, ActorSet> reach;

    /**
     * Create a factory.
     * 
     * @param supplier Creates the behaviours.
     * @param reach The reach of the parts.
     */
    private ActorFactory(Supplier<? extends ActorBehaviour> supplier, ToDoubleBiFunction<Placed, ActorSet> reach)
    {
        super();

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
     * Create the behaviour of one object.
     * 
     * @return The new behaviour.
     */
    public ActorBehaviour create()
    {
        return supplier.get();
    }
}
