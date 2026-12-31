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

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The files of a boss part, read with the stage: the original loads them when the fight starts, the remake then waits
 * for none (docs/game.md, "Load of the boss parts").
 * 
 * @param file The stage file of the boss part.
 * @param set Its kinds.
 * @param boss The kind of its boss, {@code null} for a boss part with a map of its own.
 * @param leftLimit The left limit of the cameras, pixels from the left of the map.
 */
record BossFiles(StageFile file, ActorSet set, ActorKind boss, int leftLimit)
{
    /**
     * Read the files of a boss part, its map with them if it has its own.
     * 
     * @param resources The resources of the game.
     * @param part The stage file of the boss part, {@code null} for none.
     * @param stage The stage loaded.
     * @return The files, {@code null} for none.
     */
    static BossFiles read(Resources resources, ResourceKey part, StageLevel stage)
    {
        if (part == null)
        {
            return null;
        }
        final StageFile file = StageFile.load(resources, part);
        final ActorCatalog catalog = new ActorCatalog();
        final ActorSet set = ActorSet.load(resources,
                                           StageActors.existing(resources, file.actors()),
                                           StageActors.existing(resources, file.objects()),
                                           catalog::getFactory);
        final ActorKind boss = findBoss(set);
        if (boss == null)
        {
            stage.prepareMap(file);
        }
        return new BossFiles(file, set, boss, readLeftLimit(resources, file, stage));
    }

    /**
     * Find the boss of the set: the kind that has a start.
     * 
     * @param set The kinds of the boss part.
     * @return The kind, {@code null} if none has a start.
     */
    private static ActorKind findBoss(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getInts(BossSwitch.START).length == BossPlace.PAIR)
            {
                return kind;
            }
        }
        return null;
    }

    /**
     * Read the left limit of the cameras in the boss part: the left of the camera of its placement, written by the
     * converter (camera-display.md, "Limits of the camera": 9136 in 1_e, bosses.md, "Start of the fight of boss 1",
     * 3), 0 without a placement.
     * 
     * @param resources The resources of the game.
     * @param file The boss part.
     * @param stage The stage loaded.
     * @return The limit, pixels from the left of the map.
     */
    private static int readLeftLimit(Resources resources, StageFile file, StageLevel stage)
    {
        final PlacementFile placement =
                                      file.loadPlacement(resources,
                                                         file.getDifficultyOrFirst(stage.getDifficulty().levels()));
        return placement == null ? 0 : (int) Math.round(Scale.toPixels(placement.cameraX()));
    }

    /**
     * Get the music of the boss part.
     * 
     * @return The music, {@code null} for none.
     */
    Track getMusic()
    {
        return PlaySetup.getMusic(file);
    }
}
