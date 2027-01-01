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
 * A bit of the flags of a record, of its type alone.
 * 
 * @param bit The bit, from 0.
 * @param name What it does.
 * @param tip More about it, empty for nothing.
 */
public record ObjectFlag(int bit, String name, String tip)
{
    /**
     * Get the mask of the bit.
     * 
     * @return The mask.
     */
    public int getMask()
    {
        return 1 << bit;
    }
}
