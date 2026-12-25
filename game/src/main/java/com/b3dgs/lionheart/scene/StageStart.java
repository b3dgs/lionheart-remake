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
import java.util.Optional;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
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
 * @param amulet {@code true} if the heroes own the amulet, or come back from a secret stage
 *            ({@link com.b3dgs.lionheart.stage.StoryRun#isAtReturn()}): a level with the entry {@code amulet} (4_1)
 *            starts there.
 */
public record StageStart(ResourceKey stage, String levels, double strength, int checkpoint, boolean waits,
                         ResourceKey story, boolean amulet)
{
    /** Version of the levels of the normal difficulty. */
    public static final String NORMAL = "normal";
    /** Name of the stage file in the folder of a stage. */
    private static final String STAGE_FILE = "stage.json";
    /** Separator of the folders of a key. */
    private static final char SEPARATOR = '/';
    /** Folders over the level of a difficulty where its stage file is: its own, then the one over it. */
    private static final int LEVEL_DEPTH = 2;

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
        return resources.exists(resolveStory())
            ? StoryFile.load(resources, resolveStory()).getChain(levels, stage)
            : null;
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
     * Start a stage at once, as {@link #of(ResourceKey)}, in the levels its key names. The file of the levels of a
     * difficulty (its own level or its differences, {@code stage.StageDifficulty}), beside its stage file or in a
     * folder beside it, plays this version: a playtest names its hard level so (docs/levels.md, "The hard routes").
     * 
     * @param resources The resources.
     * @param level The key of the stage file, or of the level or the differences of one of its difficulties.
     * @return The start.
     */
    public static StageStart ofLevel(Resources resources, ResourceKey level)
    {
        String folder = level.path();
        for (int i = 0; i < LEVEL_DEPTH && folder.indexOf(SEPARATOR) != -1; i++)
        {
            folder = folder.substring(0, folder.lastIndexOf(SEPARATOR));
            final ResourceKey stage = new ResourceKey(folder + SEPARATOR + STAGE_FILE);
            final Optional<String> levels = findLevels(resources, stage, level);
            if (levels.isPresent())
            {
                return new StageStart(stage, levels.get(), 1.0, LevelProgress.NO_ORDER, false);
            }
        }
        return of(level);
    }

    /**
     * Find the version of the levels of a stage that a file holds.
     * 
     * @param resources The resources.
     * @param stage The key of the stage file, which may not exist.
     * @param level The key of the file.
     * @return The version of the difficulty that has this level or these differences, empty for none.
     */
    private static Optional<String> findLevels(Resources resources, ResourceKey stage, ResourceKey level)
    {
        if (stage.equals(level) || !resources.exists(stage))
        {
            return Optional.empty();
        }
        return StageFile.load(resources, stage)
                        .difficulties()
                        .stream()
                        .filter(difficulty -> level.equals(difficulty.level())
                                              || level.equals(difficulty.differences()))
                        .map(StageDifficulty::levels)
                        .findFirst();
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
