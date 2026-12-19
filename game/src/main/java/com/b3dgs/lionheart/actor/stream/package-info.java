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
 * Actors of the water: the stream and what lives in it. Owner: batch G20. Specs:
 * docs/reference/specs/objects-castle-flight.md.
 * 
 * <p>
 * Its types and their classes are in {@link StreamRegistry}, the only registry of the package. It calls core, actor,
 * the stage facts of actor.ground ({@code WaterLine}) and actor.shooter ({@code ShotField}, {@code Shot}) and the
 * engine.
 */
package com.b3dgs.lionheart.actor.stream;
