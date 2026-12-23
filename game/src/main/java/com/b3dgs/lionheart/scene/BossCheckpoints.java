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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;

/**
 * The checkpoints of a level found by their name, for the boss parts.
 */
final class BossCheckpoints
{
    /**
     * Find the order of a checkpoint of the level by its name.
     * 
     * @param stage The stage.
     * @param name The name of the checkpoint.
     * @return The order, {@link LevelProgress#NO_ORDER} for none.
     */
    static int findOrder(StageLevel stage, String name)
    {
        int order = LevelProgress.NO_ORDER;
        for (final LevelLayer layer : stage.getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                order = findOrder(objects, name, order);
            }
        }
        return order;
    }

    /**
     * Find the order of a checkpoint of a layer by its name.
     * 
     * @param objects The layer of objects.
     * @param name The name of the checkpoint.
     * @param order The order found so far.
     * @return The order of the last checkpoint of the name, else the order found so far.
     */
    private static int findOrder(ObjectLayer objects, String name, int order)
    {
        int found = order;
        for (final LevelCheckpoint checkpoint : objects.checkpoints())
        {
            if (checkpoint.name().equals(name))
            {
                found = checkpoint.order();
            }
        }
        return found;
    }

    /**
     * No instance.
     */
    private BossCheckpoints()
    {
        throw new UnsupportedOperationException();
    }
}
