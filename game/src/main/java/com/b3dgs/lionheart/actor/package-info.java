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
 * The common part of the actors: their trait (type, hits, state), their type files ({@code lionheart.actor}, read by
 * {@link com.b3dgs.lionheart.actor.ActorTypeFile}) and the contract of the registries, later their
 * life, hits, flash, chains and creation near the views (batch G08). It calls core and the engine; each package of
 * actors below it calls it.
 */
package com.b3dgs.lionheart.actor;
