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

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A stage of a story: its id in the story, its file and its links.
 * 
 * @param id The id of the stage in the story, unique in it.
 * @param stage The key of the stage file.
 * @param links The links from the stage, in the order of the file.
 */
public record StoryStage(String id, ResourceKey stage, List<StoryLink> links)
{
    /**
     * Keep the values.
     * 
     * @param id The id of the stage in the story.
     * @param stage The key of the stage file.
     * @param links The links from the stage.
     */
    public StoryStage
    {
        links = List.copyOf(links);
    }
}
