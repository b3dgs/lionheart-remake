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

/**
 * A link from a stage of a story: its kind, the stage it leads to and the passage.
 * 
 * @param kind The kind of the link.
 * @param to The id of the stage of the story it leads to, {@code null} for the end of the story.
 * @param passage The passage to the next stage, {@code null} if the link names none: the stage ends as those of the
 *            original (docs/remake/passage.md, "Which links").
 * @param condition The name of the condition of a {@link LinkKind#CONDITION} link (such as {@code amulet}),
 *            {@code null} for the other kinds.
 */
public record StoryLink(LinkKind kind, String to, Passage passage, String condition)
{
    /**
     * Tell if the link ends the story.
     * 
     * @return {@code true} if it leads to no stage.
     */
    public boolean isEnd()
    {
        return to == null;
    }
}
