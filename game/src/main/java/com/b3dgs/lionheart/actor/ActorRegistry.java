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
 * The registry of a package of actors: the types of the package, each mapped to its class named by behaviour. Each
 * package of actors has exactly one registry, its only file shared with nobody, so that the batches that write actors
 * never edit the same file (docs/architecture.md, "Actors").
 * 
 * <p>
 * Until the engine of the actors exists (batch G08), a class is given by its simple name, in the package of the
 * registry. A type may map to a class of another package written by an earlier batch, by its qualified name.
 */
public interface ActorRegistry
{
    /**
     * Get the types of the package and their classes.
     * 
     * @return The class of each type, by ascending type, unmodifiable.
     */
    NavigableMap<Integer, String> getClasses();
}
