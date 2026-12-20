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

/**
 * The reach of a type of actor beyond the area of its record: the parts it places around itself, as the balls of a
 * rotating chain or the links and the end piece of a swinging platform. The spawn widens the area of the record by it
 * plus {@link ActorSpawn#CREATION}, to create and remove the actor as a whole, not by its pivot alone.
 */
@FunctionalInterface
public interface ActorReach
{
    /** No reach: the area of the record alone. */
    ActorReach NONE = (placed, set) -> 0.0;

    /**
     * Get the reach of an actor from its record.
     * 
     * @param placed The record.
     * @param set The kinds of the stage, for the sizes of the parts.
     * @return The reach around the area of the record, meters, 0 for none.
     */
    double getReach(Placed placed, ActorSet set);
}
