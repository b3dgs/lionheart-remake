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
package com.b3dgs.lionheart.editor.object;

/**
 * What the parameters of a type draw over the level, and what the mouse can move of it.
 */
public enum ObjectShape
{
    /** Nothing. */
    NONE,
    /** A way of points, groups of three parameters from the second one: each point moves. */
    WAYPOINTS,
    /** A way of moves and turns, groups of two parameters from the third one. */
    MOVES,
    /** A walk to a column, the second parameter: the end moves. */
    COLUMN,
    /** A flight to a place, the first and the second parameters: the place moves. */
    TARGET,
    /** A walk to both sides of the start: its end moves. */
    RANGE,
    /** A walk to the left of the start: its end moves. */
    LEFT,
    /** A walk to the right of the start: its end moves. */
    RIGHT,
    /** A distance to the hero: it moves. */
    REACH,
    /** A walk between two places, the second and the third parameters: both move. */
    ENDS,
    /** A chain that turns. */
    CHAIN,
    /** A chain that swings. */
    SWING,
    /** A column that rises. */
    FOUNTAIN
}
