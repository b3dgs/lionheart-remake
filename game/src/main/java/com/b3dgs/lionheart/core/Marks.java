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
 * tilesets and the levels by the level converter in the same numbering, then the floor of the original
 * that a cell keeps ({@link #FLOOR}). The hero, the fight and the actors read them with
 * {@code MarkQuery.getMarks(x, y)}; the collision of the stage reads the kept floors.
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
    /**
     * A cell that keeps the floor of the original instead of the floor of its tile (requirements section 7, "Collision
     * from the tile", the row of 2,060 cells): the usual collision of the tile would make a floor or a slope appear,
     * disappear or change there. The marks {@link #FLOOR_SLOPE_LOW}, {@link #FLOOR_SLOPE_HIGH}, {@link #FLOOR_TO_LEFT}
     * and {@link #FLOOR_HALF} give that floor with the bits of the ground byte of the original (docs/reference/formats/
     * map.md, "Height of the ground"); without any of them the cell has no floor. The walls and the ceiling stay those
     * of the tile, without walls under a slope, as the original ignores the walls of a cell with a slope.
     */
    public static final int FLOOR = 1 << 5;
    /** The bit 0 of the slope of a kept floor ({@link #FLOOR}): 1 a slope of 30 degrees, 3 with the next of 60. */
    public static final int FLOOR_SLOPE_LOW = 1 << 6;
    /** The bit 1 of the slope of a kept floor ({@link #FLOOR}): 2 a slope of 45 degrees, 3 with the last of 60. */
    public static final int FLOOR_SLOPE_HIGH = 1 << 7;
    /** The bit 3 of the ground byte of a kept floor ({@link #FLOOR}): its slope goes down to the left. */
    public static final int FLOOR_TO_LEFT = 1 << 8;
    /**
     * The bit 5 of the ground byte of a kept floor ({@link #FLOOR}): a flat floor on the top of the cell, or the half
     * of its slope.
     */
    public static final int FLOOR_HALF = 1 << 9;
    /** Every mark of a kept floor. */
    public static final int FLOOR_ALL = FLOOR | FLOOR_SLOPE_LOW | FLOOR_SLOPE_HIGH | FLOOR_TO_LEFT | FLOOR_HALF;
    /**
     * A cell that keeps the wall on its left of the original (bit 3 of the ground byte of a cell without slope,
     * collisions.md, "Walls, ceiling, ropes") that the usual collision of its tile lacks: without it, the hero walks
     * into the ground there (3_3, the walls of the red pit of the start, owner's playtest of 2026-12-21).
     */
    public static final int WALL_LEFT = 1 << 10;
    /** A cell that keeps the wall on its right of the original (bit 2) that the usual collision of its tile lacks. */
    public static final int WALL_RIGHT = 1 << 11;
    /** Every mark of a kept wall. */
    public static final int WALLS = WALL_LEFT | WALL_RIGHT;
    /** Every mark of the game. */
    public static final int ALL = ROPE | CLIMBING | DAMAGING | DEADLY | DESTRUCTIBLE | FLOOR_ALL | WALLS;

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
