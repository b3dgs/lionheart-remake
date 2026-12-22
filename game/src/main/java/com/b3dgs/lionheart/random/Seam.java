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
package com.b3dgs.lionheart.random;

/**
 * Where two blocks of a level meet: the hero stands there at the exit of the one and at the entry of the other.
 * 
 * @param column The column, the last one of the block on the left.
 * @param row The row of the ground, from the bottom of the level.
 */
public record Seam(int column, int row)
{
    /** Half of a cell. */
    private static final double HALF = 0.5;

    /**
     * Get the middle of the hero.
     * 
     * @return The x, meters from the left of the level.
     */
    public double x()
    {
        return column + HALF;
    }

    /**
     * Get the feet of the hero.
     * 
     * @return The feet, meters from the bottom of the level, y upwards.
     */
    public double feet()
    {
        return row + 1.0;
    }
}
