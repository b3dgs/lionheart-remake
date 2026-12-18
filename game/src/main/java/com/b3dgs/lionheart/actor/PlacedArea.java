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
package com.b3dgs.lionheart.actor;

/**
 * The area of a placed record ({@link Placed}): the place that decides the creation of its object, meters from the
 * bottom left of the level, y upwards. The object starts at its top left corner.
 * 
 * @param x The left of the area, meters.
 * @param y The bottom of the area, meters, y upwards.
 * @param width The width of the area, meters.
 * @param height The height of the area, meters.
 */
public record PlacedArea(double x, double y, double width, double height)
{
    /**
     * Get the top of the area: the y where the object starts.
     * 
     * @return The top, meters, y upwards.
     */
    public double top()
    {
        return y + height;
    }
}
