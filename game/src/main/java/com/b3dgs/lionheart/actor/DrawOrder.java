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

import com.b3dgs.lionengine.ecs.TraitStorage;

/**
 * The order of drawing of the actors (objects.md, "Draw order").
 */
final class DrawOrder
{
    /**
     * Sort actors by their order of drawing, insertion sort, no allocation.
     * 
     * @param storage The storage of the actors.
     * @param buffer The actors.
     * @param length The number of actors.
     */
    static void sort(TraitStorage<Actor> storage, long[] buffer, int length)
    {
        for (int i = 1; i < length; i++)
        {
            final long id = buffer[i];
            final long key = storage.get(id).getDrawOrder();
            int j = i - 1;
            while (j >= 0 && storage.get(buffer[j]).getDrawOrder() > key)
            {
                buffer[j + 1] = buffer[j];
                j--;
            }
            buffer[j + 1] = id;
        }
    }

    /**
     * Not instantiable.
     */
    private DrawOrder()
    {
        super();
    }
}
