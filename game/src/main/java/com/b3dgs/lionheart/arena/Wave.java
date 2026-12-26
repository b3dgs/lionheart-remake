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
package com.b3dgs.lionheart.arena;

import java.util.List;

import com.b3dgs.lionheart.actor.Placed;

/**
 * A wave of an arena: the objects that come together.
 * 
 * @param step The step of the play they come at, from its start.
 * @param objects The objects, in the order they come.
 */
public record Wave(int step, List<Placed> objects)
{
    /**
     * Keep the values.
     * 
     * @param step The step of the play they come at.
     * @param objects The objects.
     */
    public Wave
    {
        objects = List.copyOf(objects);
    }
}
