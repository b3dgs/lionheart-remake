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
 * The converter of the arenas (docs/remake/battle.md): the map of the battle of the old remake in tiles of the
 * original, and its waves given to the actors of the game. It calls the packages {@code convert},
 * {@code convert.level}, {@code convert.picture} and {@code convert.underworld} (the reader of the files of the old
 * remake), the game and the engine.
 */
package com.b3dgs.lionheart.convert.arena;
