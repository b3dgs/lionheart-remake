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
 * The stages of a story that meet (requirement T5, docs/remake/passage.md): a link {@link Passage#SEAMLESS} to a stage
 * that is no boss part ({@link BossLinks}). The ground of both is the same around the place where the hero leaves the
 * first one, and the second one is loaded during the play of the first.
 */
public final class SeamLinks
{
    /**
     * Get the link of a stage to the stage it meets.
     * 
     * @param story The story.
     * @param stage The stage of the story.
     * @return The link, {@code null} for none.
     */
    public static StoryLink getSeam(StoryFile story, StoryStage stage)
    {
        for (final StoryLink link : stage.links())
        {
            if (isSeam(story, link))
            {
                return link;
            }
        }
        return null;
    }

    /**
     * Tell if a link joins two stages that meet.
     * 
     * @param story The story.
     * @param link The link.
     * @return {@code true} if it is seamless and leads to a stage of the story that is no boss part.
     */
    public static boolean isSeam(StoryFile story, StoryLink link)
    {
        return link.passage() == Passage.SEAMLESS
               && !link.isEnd()
               && story.getStage(link.to()) != null
               && !BossLinks.isBossPart(story.getStage(link.to()));
    }

    /**
     * Private constructor.
     */
    private SeamLinks()
    {
        throw new UnsupportedOperationException();
    }
}
