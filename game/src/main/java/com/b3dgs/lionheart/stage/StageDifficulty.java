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
package com.b3dgs.lionheart.stage;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A difficulty a stage is played in (requirement E5): the version of the levels it names, and the level it plays.
 * 
 * @param levels The version of the levels, as {@link DifficultyFile#levels()} names it.
 * @param level The key of a level file of its own, {@code null} if it plays the level of the stage.
 * @param differences The key of the changes to the level of the stage, {@code null} if none
 *            ({@link DifferencesFile}, applied by {@link StageFile#loadLevel} and {@link StageFile#loadPlacement}).
 */
public record StageDifficulty(String levels, ResourceKey level, ResourceKey differences)
{
    /**
     * Tell if the difficulty plays the level of the stage as it is.
     * 
     * @return {@code true} if it names neither a level of its own nor differences.
     */
    public boolean isSameLevel()
    {
        return level == null && differences == null;
    }
}
