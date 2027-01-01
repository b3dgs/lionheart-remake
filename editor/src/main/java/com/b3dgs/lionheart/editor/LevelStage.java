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
package com.b3dgs.lionheart.editor;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The stage of a level file shown in the editor: the stage file {@value #STAGE_FILE} beside it, or in the folder above
 * for the level of a difficulty kept in a folder of its own ({@code 1-1/hard/level.json}), when that stage plays the
 * level, for its own level or for the version of one of its difficulties.
 * 
 * @param key The key of the stage file.
 * @param file The stage file.
 * @param difficulty The difficulty whose version is the level, {@code null} for the level of the stage.
 */
public record LevelStage(ResourceKey key, StageFile file, StageDifficulty difficulty)
{
    /** Name of the stage file beside a level file. */
    static final String STAGE_FILE = "stage.json";

    /**
     * Find the stage of a level file: the stage file beside it, else in the folder above, that plays the level.
     * 
     * @param resources The resources of the level file, as edited.
     * @param level The key of the level file.
     * @return The stage, {@code null} if no stage file there plays the level.
     * @throws com.b3dgs.lionengine.DefinitionException If a stage file there is not valid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a stage file there cannot be read.
     */
    public static LevelStage find(Resources resources, ResourceKey level)
    {
        final String folder = getFolder(level.path());
        LevelStage found = find(resources, new ResourceKey(folder + STAGE_FILE), level);
        if (found == null && !folder.isEmpty())
        {
            final String above = getFolder(folder.substring(0, folder.length() - 1));
            found = find(resources, new ResourceKey(above + STAGE_FILE), level);
        }
        return found;
    }

    /**
     * Get the folder of a path.
     * 
     * @param path The path.
     * @return Its folder with its last separator, empty for a path at the root.
     */
    private static String getFolder(String path)
    {
        return path.substring(0, path.lastIndexOf('/') + 1);
    }

    /**
     * Read a stage file, if it plays a level.
     * 
     * @param resources The resources of the level file, as edited.
     * @param key The key of the stage file.
     * @param level The key of the level file.
     * @return The stage, {@code null} if the stage file is missing or plays another level.
     * @throws com.b3dgs.lionengine.DefinitionException If the stage file is not valid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the stage file cannot be read.
     */
    private static LevelStage find(Resources resources, ResourceKey key, ResourceKey level)
    {
        LevelStage found = null;
        if (resources.exists(key))
        {
            found = of(key, StageFile.load(resources, key), level);
        }
        return found;
    }

    /**
     * Get the stage of a level from its stage file.
     * 
     * @param key The key of the stage file.
     * @param file The stage file.
     * @param level The key of the level file.
     * @return The stage, {@code null} if the stage file plays another level.
     */
    private static LevelStage of(ResourceKey key, StageFile file, ResourceKey level)
    {
        LevelStage found = null;
        if (file.level().equals(level))
        {
            found = new LevelStage(key, file, null);
        }
        for (final StageDifficulty difficulty : file.difficulties())
        {
            if (found == null && level.equals(difficulty.level()))
            {
                found = new LevelStage(key, file, difficulty);
            }
        }
        return found;
    }

    /**
     * Get the placement file of the level.
     * 
     * @return The key of its placement file, which may not exist.
     */
    public ResourceKey placement()
    {
        return file.getPlacement(difficulty);
    }
}
