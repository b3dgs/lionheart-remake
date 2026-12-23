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

import java.util.List;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.stage.StoryFile;

/**
 * How a stage starts in a play: the stage, the version of its levels and the strength of the strokes of the
 * difficulty, the farthest checkpoint, and the black steps of the original.
 * 
 * @param stage The key of the stage file.
 * @param levels The version of the levels of the difficulty ({@code normal}, {@code hard}).
 * @param strength The factor of the strength of the strokes of the difficulty.
 * @param checkpoint The order of the farthest checkpoint, {@link LevelProgress#NO_ORDER} for the start of the stage.
 * @param waits {@code true} for the black steps after a load and a death (game-loop.md, "The 43 black frames of a
 *            lost life"), {@code false} to play at once, as the test stages and their playtests do.
 * @param story The key of the story whose links give the boss parts ({@code stage.BossLinks}) and whose stages
 *            the keys of the cheat mode load, {@code null} for the
 *            story of the original ({@link PlaySetup#ORIGINAL_STORY}).
 * @param amulet {@code true} if the heroes own the amulet: a level with the entry {@code amulet} (4_1) starts there.
 */
public record StageStart(ResourceKey stage, String levels, double strength, int checkpoint, boolean waits,
                         ResourceKey story, boolean amulet)
{
    /** Version of the levels of the normal difficulty. */
    public static final String NORMAL = "normal";

    /**
     * Start a stage without the amulet.
     * 
     * @param stage The key of the stage file.
     * @param levels The version of the levels of the difficulty ({@code normal}, {@code hard}).
     * @param strength The factor of the strength of the strokes of the difficulty.
     * @param checkpoint The order of the farthest checkpoint, {@link LevelProgress#NO_ORDER} for the start.
     * @param waits {@code true} for the black steps after a load and a death.
     * @param story The key of the story whose links give the boss parts, {@code null} for the original.
     */
    public StageStart(ResourceKey stage, String levels, double strength, int checkpoint, boolean waits,
                      ResourceKey story)
    {
        this(stage, levels, strength, checkpoint, waits, story, false);
    }

    /**
     * Start a stage with the boss parts of the story of the original.
     * 
     * @param stage The key of the stage file.
     * @param levels The version of the levels of the difficulty ({@code normal}, {@code hard}).
     * @param strength The factor of the strength of the strokes of the difficulty.
     * @param checkpoint The order of the farthest checkpoint, {@link LevelProgress#NO_ORDER} for the start.
     * @param waits {@code true} for the black steps after a load and a death.
     */
    public StageStart(ResourceKey stage, String levels, double strength, int checkpoint, boolean waits)
    {
        this(stage, levels, strength, checkpoint, waits, null, false);
    }

    /**
     * Get the story whose links give the boss parts.
     * 
     * @return The key of the story file.
     */
    public ResourceKey resolveStory()
    {
        return story != null ? story : PlaySetup.ORIGINAL_STORY.story();
    }

    /**
     * Load the story of the start.
     * 
     * @param resources The resources of the game.
     * @return The story, {@code null} if its file does not exist.
     */
    StoryFile loadStory(Resources resources)
    {
        return resources.exists(resolveStory()) ? StoryFile.load(resources, resolveStory()) : null;
    }

    /**
     * Load the stages of the keys of the cheat mode, from the story of the start.
     * 
     * @param resources The resources of the game.
     * @return The ids of the stages in the story, in the order of the keys, empty without a story file.
     */
    List<String> loadCheats(Resources resources)
    {
        final StoryFile loaded = loadStory(resources);
        return loaded == null ? List.of() : loaded.cheats();
    }

    /**
     * Start a stage at once, in its normal levels, with the strength of the original, from its start.
     * 
     * @param stage The key of the stage file.
     * @return The start.
     */
    public static StageStart of(ResourceKey stage)
    {
        return new StageStart(stage, NORMAL, 1.0, LevelProgress.NO_ORDER, false);
    }

    /**
     * Start the stage of a setup at once, as {@link #of(ResourceKey)}: a stage played alone.
     * 
     * @param setup The setup.
     * @return The start.
     * @throws IllegalArgumentException If the setup is a story.
     */
    static StageStart ofSetup(PlaySetup setup)
    {
        if (setup.isStory())
        {
            throw new IllegalArgumentException("A stage alone: " + setup);
        }
        return of(setup.stage());
    }

    /**
     * Start a stage of the original story at once, as {@link #of(ResourceKey)}: a stage key of the cheat mode in a
     * stage alone.
     * 
     * @param resources The resources.
     * @param id The id of the stage in the original story.
     * @return The start.
     * @throws IllegalArgumentException If the story has no such stage.
     */
    public static StageStart ofStory(Resources resources, String id)
    {
        final StoryFile story = StoryFile.load(resources, PlaySetup.ORIGINAL_STORY.story());
        if (story.getStage(id) == null)
        {
            throw new IllegalArgumentException("No stage " + id);
        }
        return of(story.getStage(id).stage());
    }
}
