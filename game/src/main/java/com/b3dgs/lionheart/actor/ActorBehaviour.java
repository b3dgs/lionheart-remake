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

import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * The behaviour of one actor: the routine of its type in the original (docs/reference/specs/objects.md, "One object in
 * the step"), one instance per object, created by the factory of its type ({@link ActorFactory}). It keeps the private
 * variables of the object; the common state is in its {@link Actor} trait.
 * 
 * <p>
 * The step of a behaviour advances the animation, sets the bits, the motion of the step
 * ({@link Actor#setMotion(double, double)}) and the offset of the frame ({@link Actor#setOffset(double, double)}), or
 * ends the object through {@link Actors}. The motion is applied by the movement of the engine after the behaviours.
 */
public interface ActorBehaviour
{
    /**
     * Initialise the object: its animation, its bits, its variables from its record ({@code InitGegner}). It cannot
     * create other objects. The position is already the one of the record.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    void init(Actors actors, long id, Actor actor);

    /**
     * Run one step of the object, once its initial delay is over.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    void step(Actors actors, long id, Actor actor);

    /**
     * Get the collision layer of the object when it cannot be walked on: what the hero and the fight meet.
     * 
     * @return The layer of {@link CollisionLayers}, {@link CollisionLayers#ENEMY} by default.
     */
    default int getLayer()
    {
        return CollisionLayers.ENEMY;
    }

    /**
     * Tell whether the object stops the hero at its sides while it has {@link Actor#BLOCKING} (collisions.md, "Contacts
     * with the objects", second pass): a solid box. None by default: the big spider of world 2 is blocking in the
     * original but its stage was played without it (docs/game.md, "World 3 actors (G17)").
     * 
     * @return {@code true} if it is a solid while blocking.
     */
    default boolean isSolid()
    {
        return false;
    }
}
