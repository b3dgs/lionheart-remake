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
 * The common part of the actors: their trait (type, hits, state, flash, bits, contacts), their type files
 * ({@code lionheart.actor}, read by {@link com.b3dgs.lionheart.actor.ActorTypeFile}) with the animations of their
 * sheet, the records of a level ({@code lionheart.placement}, {@link com.b3dgs.lionheart.actor.PlacementFile}), the
 * contract of the registries and their factories, and the life of the actors
 * ({@link com.b3dgs.lionheart.actor.Actors}): the behaviours run in the shared step, the creation just outside the
 * view of any player and the removal ({@link com.b3dgs.lionheart.actor.ActorSpawn}), the hits, explosions and stars,
 * the ground of the walkers, and what the packages of actors share: {@code ActorUnits}, {@code ShotParams} and the
 * state of the play {@code WaterLine}, {@code ShotField}, {@code LevelHeight}, {@code HeroSight}
 * (the {@code HeroLook} of the play) and {@code Meals}. It calls core and
 * the engine; each package of actors below it calls it.
 */
package com.b3dgs.lionheart.actor;
