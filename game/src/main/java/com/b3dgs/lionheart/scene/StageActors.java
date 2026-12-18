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

import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The actors of a stage in a play: the kinds of its stage file (each enemy index and each role) from the catalog, the
 * records of the placement of its level, the cells of its level.
 */
final class StageActors
{
    /**
     * Create the actors of a stage. A type file not written yet is left out, so the objects of its type are not
     * created; a level without placement file has no object.
     * 
     * @param resources The resources of the game.
     * @param simulation The play.
     * @param stage The stage.
     * @return The actors.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    static Actors create(Resources resources, Simulation simulation, StageLevel stage)
    {
        final ActorCatalog catalog = new ActorCatalog();
        final StageFile file = stage.getFile();
        final Actors actors = new Actors(simulation,
                                         ActorSet.load(resources,
                                                       existing(resources, file.actors()),
                                                       existing(resources, file.objects()),
                                                       catalog::getFactory),
                                         stage.getCells());
        if (resources.exists(stage.getPlacement()))
        {
            actors.getSpawn().setPlacement(PlacementFile.load(resources, stage.getPlacement()));
        }
        return actors;
    }

    /**
     * Keep the actor type files that exist.
     * 
     * @param <K> The type of the key.
     * @param resources The resources of the game.
     * @param files The type files.
     * @return The type files that exist, in the order of their keys.
     */
    static <K> Map<K, ResourceKey> existing(Resources resources, Map<K, ResourceKey> files)
    {
        final Map<K, ResourceKey> found = new TreeMap<>();
        for (final Map.Entry<K, ResourceKey> entry : files.entrySet())
        {
            if (resources.exists(entry.getValue()))
            {
                found.put(entry.getKey(), entry.getValue());
            }
        }
        return found;
    }

    /**
     * Private constructor.
     */
    private StageActors()
    {
        throw new UnsupportedOperationException();
    }
}
