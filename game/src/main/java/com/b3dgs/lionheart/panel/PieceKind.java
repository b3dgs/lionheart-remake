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
package com.b3dgs.lionheart.panel;

/**
 * What a {@link Piece} of the panel shows.
 */
public enum PieceKind
{
    /** A heart of the slots: the value is its type, 0 full, 1 lost, 2 empty. */
    HEART,
    /** The icon of the crystals. */
    CRYSTAL_ICON,
    /** A digit of the crystals: the value is the digit. */
    CRYSTAL_DIGIT,
    /** The sword, only with the option that shows its level: the value is the level, from 1. */
    SWORD,
    /** The icon of the amulet, only with the amulet. */
    AMULET,
    /** The face of the hero: the value is the index of the player, whose colours it has. */
    FACE,
    /** A digit of the lives: the value is the digit. */
    LIVES_DIGIT,
    /** A line of text of a prompt, in place of the hearts. */
    TEXT
}
