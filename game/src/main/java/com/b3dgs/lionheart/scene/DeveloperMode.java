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
package com.b3dgs.lionheart.scene;

/**
 * What a launch adds for a developer (docs/decisions/0009-development-build.md).
 */
public enum DeveloperMode
{
    /** Nothing: the game of the player. */
    OFF,
    /** The game of the player, from the launcher menu, with the debug view and its keys in every play. */
    DEBUG,
    /** A development build: the debug view too, but the game starts on the gallery and plays the test level. */
    DEVELOPMENT;

    /**
     * Tell if the debug view and the statistics of the frames can be shown.
     * 
     * @return {@code true} if they can.
     */
    public boolean hasDebug()
    {
        return this != OFF;
    }

    /**
     * Tell if it is a development build.
     * 
     * @return {@code true} for the gallery at the start and the test level.
     */
    public boolean isDevelopment()
    {
        return this == DEVELOPMENT;
    }
}
