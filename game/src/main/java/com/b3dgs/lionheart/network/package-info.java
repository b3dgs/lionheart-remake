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
 * The game of two machines (docs/remake/network.md): what the host sends of its play and what it accepts, the sessions
 * of the host and of the guest, the search of the games of the local network. The host decides; the guest sends its
 * buttons and draws. It calls the packages {@code core}, {@code input} and {@code stage}, the engine, and never the
 * scenes. Nothing here listens nor sends before the player asks for it ({@link com.b3dgs.lionheart.network.Lobby}).
 */
package com.b3dgs.lionheart.network;
