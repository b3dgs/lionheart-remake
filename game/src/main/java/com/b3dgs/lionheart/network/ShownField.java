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
package com.b3dgs.lionheart.network;

/**
 * Whole number shown by the host, with the range outside which the guest refuses it.
 * 
 * @param index The place among the numbers of its kind, from 0.
 * @param low The lowest value.
 * @param high The highest value.
 * @param smooth <code>true</code> for a place in pixels, which goes from one step to the next when a step is missing.
 */
public record ShownField(int index, int low, int high, boolean smooth)
{
    /**
     * Check if a value is in the range.
     * 
     * @param value The value.
     * @return <code>true</code> if in the range.
     */
    public boolean accepts(int value)
    {
        return value >= low && value <= high;
    }

    /**
     * Bring a value in the range.
     * 
     * @param value The value.
     * @return The nearest value in the range.
     */
    int clamp(int value)
    {
        return Math.clamp(value, low, high);
    }
}
