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
/**
 * Actors that drift: stones that float or burn, a charger that rushes past its target. Owner: batch G18. Specs:
 * docs/reference/specs/objects-swamp-tower.md and docs/reference/specs/objects-castle-flight.md.
 * 
 * <p>
 * Its types and their classes are in {@link DrifterRegistry}, the only registry of the package. It calls core, actor
 * and the engine.
 */
package com.b3dgs.lionheart.actor.drifter;
