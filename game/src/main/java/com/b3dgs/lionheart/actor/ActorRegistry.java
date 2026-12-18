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

import java.util.NavigableMap;

/**
 * The registry of a package of actors: the types of the package, each mapped to the factory of its behaviour, a class
 * named by behaviour. Each package of actors has exactly one registry, its only file shared with nobody, so that the
 * batches that write actors never edit the same file (docs/architecture.md, "Actors").
 * 
 * <p>
 * A type whose behaviour is not written yet has a planned factory ({@link ActorFactory#planned(String)}) with the
 * simple name of its class, in the package of the registry. A type may map to a behaviour of another package written by
 * an earlier batch.
 */
public interface ActorRegistry
{
    /**
     * Get the types of the package and the factories of their behaviours.
     * 
     * @return The factory of each type, by ascending type, unmodifiable.
     */
    NavigableMap<Integer, ActorFactory> getFactories();
}
