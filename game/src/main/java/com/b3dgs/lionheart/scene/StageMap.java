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

import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * A level read for a play, with its maps and its placement: the one of the stage, or the one of a boss part with a map
 * of its own, read with the stage and played from the switch on ({@link StageLevel#prepareMap(StageFile)}).
 * 
 * @param level The level.
 * @param placement The placement file.
 * @param objects The placement, {@code null} for none.
 * @param maps The maps of the level.
 */
record StageMap(Level level, ResourceKey placement, PlacementFile objects, LevelMaps maps)
{
    /**
     * Read the level of a stage file.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene.
     * @param file The stage file.
     * @param played The difficulty played.
     * @return The level.
     */
    static StageMap read(Resources resources, SheetGroup group, StageFile file, StageDifficulty played)
    {
        final Level level = file.loadLevel(resources, played);
        return new StageMap(level,
                            file.getPlacement(played),
                            file.loadPlacement(resources, played),
                            LevelMaps.create(level, group, resources));
    }

    /**
     * Get the map of the ground.
     * 
     * @return The map.
     */
    TileMap getGround()
    {
        return maps.getLayers().getMap(StageLevel.GROUND);
    }
}
