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
 * The boss parts of a story: a stage whose link has the passage {@link Passage#SEAMLESS} switches to the stage of that
 * link at its boss point, in the same play (docs/reference/specs/bosses.md, "Start of the fight of boss 1"; the
 * original: the restart point 7777 of 1_3 and the set 1_e). The stage of the boss part keeps the display of the stage
 * it comes from, its host (docs/game.md, "Display of the boss parts"). A secret stage goes back by its link
 * {@link LinkKind#RETURN} ({@link #getReturn(StoryFile, ResourceKey)}).
 * 
 * <p>
 * A boss part ends by a victory: it has a link {@link LinkKind#BOSS_VICTORY}. A link {@link Passage#SEAMLESS} to a
 * stage without one joins two stages that meet ({@link SeamLinks}).
 */
public final class BossLinks
{
    /**
     * Get the link of a stage to its boss part.
     * 
     * @param story The story.
     * @param stage The stage file played.
     * @return The link with the passage {@link Passage#SEAMLESS}, {@code null} for none.
     */
    public static StoryLink getLink(StoryFile story, ResourceKey stage)
    {
        for (final StoryStage played : story.stages())
        {
            final StoryLink link = played.stage().equals(stage) ? findLink(story, played) : null;
            if (link != null)
            {
                return link;
            }
        }
        return null;
    }

    /**
     * Find the link of a stage of the story to its boss part.
     * 
     * @param story The story.
     * @param played The stage of the story.
     * @return The link, {@code null} for none.
     */
    private static StoryLink findLink(StoryFile story, StoryStage played)
    {
        for (final StoryLink link : played.links())
        {
            if (isBossLink(story, link))
            {
                return link;
            }
        }
        return null;
    }

    /**
     * Tell if a link leads seamlessly to a boss part of the story.
     * 
     * @param story The story.
     * @param link The link.
     * @return {@code true} if it is a link to a boss part.
     */
    private static boolean isBossLink(StoryFile story, StoryLink link)
    {
        return link.passage() == Passage.SEAMLESS
               && !link.isEnd()
               && story.getStage(link.to()) != null
               && isBossPart(story.getStage(link.to()));
    }

    /**
     * Tell if a stage of a story is a boss part: it goes on by the victory over its boss.
     * 
     * @param stage The stage.
     * @return {@code true} if it has a link {@link LinkKind#BOSS_VICTORY}.
     */
    static boolean isBossPart(StoryStage stage)
    {
        for (final StoryLink link : stage.links())
        {
            if (link.kind() == LinkKind.BOSS_VICTORY)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get the boss part of a stage.
     * 
     * @param story The story.
     * @param stage The stage file played.
     * @return The stage file of its boss part, {@code null} for none.
     */
    public static ResourceKey getBossPart(StoryFile story, ResourceKey stage)
    {
        final StoryLink link = getLink(story, stage);
        return link == null ? null : story.getStage(link.to()).stage();
    }

    /**
     * Get the stage a boss part comes from.
     * 
     * @param story The story.
     * @param bossPart The stage file of the boss part.
     * @return The stage file of its host, {@code null} if it is no boss part of the story.
     */
    public static ResourceKey getHost(StoryFile story, ResourceKey bossPart)
    {
        for (final StoryStage host : story.stages())
        {
            final ResourceKey part = getBossPart(story, host.stage());
            if (bossPart.equals(part))
            {
                return host.stage();
            }
        }
        return null;
    }

    /**
     * Get the way back of a secret stage: its link {@link LinkKind#RETURN}, taken when its prize is picked up, after
     * the pose of the end (game-loop.md, "Order of the stages": the amulet taken in 8_1, a pose of 350 steps, then 4_1
     * loaded again).
     *
     * @param story The story.
     * @param stage The stage file played.
     * @return The link back, {@code null} if the stage is no secret stage of the story.
     */
    public static StoryLink getReturn(StoryFile story, ResourceKey stage)
    {
        for (final StoryStage played : story.stages())
        {
            if (played.stage().equals(stage))
            {
                return findReturn(story, played);
            }
        }
        return null;
    }

    /**
     * Find the link back of a stage of the story.
     *
     * @param story The story.
     * @param played The stage played.
     * @return The link back, {@code null} if it has none.
     */
    private static StoryLink findReturn(StoryFile story, StoryStage played)
    {
        for (final StoryLink link : played.links())
        {
            if (link.kind() == LinkKind.RETURN && !link.isEnd() && story.getStage(link.to()) != null)
            {
                return link;
            }
        }
        return null;
    }

    /**
     * Private constructor.
     */
    private BossLinks()
    {
        throw new UnsupportedOperationException();
    }
}
