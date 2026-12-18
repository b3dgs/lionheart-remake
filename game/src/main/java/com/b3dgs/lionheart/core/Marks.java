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
package com.b3dgs.lionheart.core;

/**
 * The marks of the cells of a stage, as the engine masks of {@code TileMarks} (the mark {@code n} is the bit
 * {@code 1 << n}): the flags of a cell of the original (docs/reference/formats, the flags of a tile), written in the
 * tilesets and the levels by the level converter in the same numbering (batch G02). The hero, the fight and the actors
 * read them with {@code MarkQuery.getMarks(x, y)}.
 */
public final class Marks
{
    /** A rope: the hero hangs from it and moves along it. */
    public static final int ROPE = 1;
    /** An edge that can be climbed. */
    public static final int CLIMBING = 1 << 1;
    /** A cell that hurts. */
    public static final int DAMAGING = 1 << 2;
    /** A cell that kills. */
    public static final int DEADLY = 1 << 3;
    /** A cell that can be destroyed. */
    public static final int DESTRUCTIBLE = 1 << 4;
    /** Every mark of the game. */
    public static final int ALL = ROPE | CLIMBING | DAMAGING | DEADLY | DESTRUCTIBLE;

    /**
     * Private constructor.
     * 
     * @throws UnsupportedOperationException Always.
     */
    private Marks()
    {
        throw new UnsupportedOperationException();
    }
}
