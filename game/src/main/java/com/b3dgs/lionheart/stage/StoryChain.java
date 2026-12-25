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

import java.util.List;

/**
 * A chain of the stages of a story, that a version of the levels plays in place of the stages of the story
 * ({@link StoryFile#getChain(String)}).
 * 
 * @param start The id of the first stage.
 * @param stages The stages, at least one.
 * @param cheats The ids of the stages of the keys of the cheat mode, in the order of the keys.
 */
public record StoryChain(String start, List<StoryStage> stages, List<String> cheats)
{
    /**
     * Keep the values.
     * 
     * @param start The id of the first stage.
     * @param stages The stages.
     * @param cheats The ids of the stages of the keys of the cheat mode.
     */
    public StoryChain
    {
        stages = List.copyOf(stages);
        cheats = List.copyOf(cheats);
    }
}
