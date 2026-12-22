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
 * The random levels (requirement E7): blocks of a level cut from its maps, joined by a seed into a level with its
 * start, its checkpoints, its pickups and its exit, served to the game as files in memory.
 * {@link com.b3dgs.lionheart.random.RandomStage} is its entry; the scene of the mode calls it before a play. It calls
 * core, actor, stage and the engine.
 */
package com.b3dgs.lionheart.random;
