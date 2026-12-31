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
package com.b3dgs.lionheart.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.stage.StoryStage;

/**
 * The story sets the launcher menu offers ({@link StoryIndex}) and what each holds: its name, its difficulties and
 * its stages, read from its story file. A story set, a difficulty and a stage are named as the options name them: the
 * folder of the story in {@code stories/}, the file of the difficulty in {@code difficulties/} without extension, the
 * id of the stage in the story. Each file is read once: the rows of the menu ask for them in each frame.
 */
public final class LauncherStories
{
    /** Folder of the difficulties. */
    private static final String DIFFICULTIES = "difficulties/";
    /** Extension of the data files. */
    private static final String JSON = ".json";

    /** The resources of the game. */
    private final Resources resources;
    /** The names of the story sets, in the order of the menu. */
    private final List<String> names;
    /** The story files read, by key. */
    private final Map<ResourceKey, StoryFile> stories = new HashMap<>();
    /** The files of the difficulties read, by name. */
    private final Map<String, DifficultyFile> levels = new HashMap<>();

    /**
     * Read the story sets of the game.
     * 
     * @param resources The resources of the game.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file of the story sets cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file of the story sets is refused.
     */
    public LauncherStories(Resources resources)
    {
        super();

        this.resources = resources;
        names = StoryIndex.load(resources).getNames();
    }

    /**
     * Get the story sets of the game.
     * 
     * @return The names of the story sets, in the order of the menu.
     */
    public List<String> getNames()
    {
        return names;
    }

    /**
     * Get the story set of a name of the options.
     * 
     * @param story The name of the story of the options.
     * @return The name, or the first story set when the game has none of that name.
     */
    public String getName(String story)
    {
        return names.contains(story) ? story : names.get(0);
    }

    /**
     * Get the story file of a story set.
     * 
     * @param story The name of the story set.
     * @return The key of its story file.
     */
    public ResourceKey getFile(String story)
    {
        return StoryIndex.getKey(getName(story));
    }

    /**
     * Read the story file of a story set.
     * 
     * @param story The name of the story set.
     * @return The story.
     */
    private StoryFile load(String story)
    {
        return stories.computeIfAbsent(getFile(story), key -> StoryFile.load(resources, key));
    }

    /**
     * Get the key of the name of a story set in the strings files.
     * 
     * @param story The name of the story set.
     * @return The key.
     */
    public String getTitle(String story)
    {
        return load(story).title();
    }

    /**
     * Get the difficulties of a story set, in the order of the menu.
     * 
     * @param story The name of the story set.
     * @return The names of its difficulties.
     */
    public List<String> getDifficulties(String story)
    {
        final List<String> found = new ArrayList<>();
        for (final ResourceKey key : load(story).difficulties())
        {
            final String path = key.path();
            found.add(path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.')).toLowerCase(Locale.ROOT));
        }
        return found;
    }

    /**
     * Pick a difficulty of a story set.
     * 
     * @param story The name of the story set.
     * @param wanted The name of the difficulty wanted.
     * @return The name wanted when the story has it, else the difficulty of a first start, else the first one.
     */
    public String pickDifficulty(String story, String wanted)
    {
        final List<String> offered = getDifficulties(story);
        final String picked;
        if (offered.contains(wanted))
        {
            picked = wanted;
        }
        else if (offered.contains(Options.DEFAULT_DIFFICULTY))
        {
            picked = Options.DEFAULT_DIFFICULTY;
        }
        else
        {
            picked = offered.get(0);
        }
        return picked;
    }

    /**
     * Read the file of a difficulty.
     * 
     * @param difficulty The name of the difficulty.
     * @return The difficulty.
     */
    private DifficultyFile loadDifficulty(String difficulty)
    {
        return levels.computeIfAbsent(difficulty,
                                      name -> DifficultyFile.load(resources, getDifficultyFile(name)));
    }

    /**
     * Get the key of the name of a difficulty in the strings files.
     * 
     * @param difficulty The name of the difficulty.
     * @return The key.
     */
    public String getDifficultyTitle(String difficulty)
    {
        return loadDifficulty(difficulty).title();
    }

    /**
     * Get the file of a difficulty.
     * 
     * @param difficulty The name of the difficulty.
     * @return The key of its file.
     */
    public static ResourceKey getDifficultyFile(String difficulty)
    {
        return new ResourceKey(DIFFICULTIES + difficulty + JSON);
    }

    /**
     * Read the story of a difficulty: the story file of the set, with the chain of the levels of the difficulty
     * ({@link StoryFile#getChain(String)}).
     * 
     * @param story The name of the story set.
     * @param difficulty The difficulty.
     * @return The story.
     */
    private StoryFile load(String story, String difficulty)
    {
        return load(story).getChain(loadDifficulty(difficulty).levels());
    }

    /**
     * Get the stages of a story set, which a stage mode plays alone.
     * 
     * @param story The name of the story set.
     * @param difficulty The difficulty, whose levels may have a chain of their own.
     * @return The ids of its stages, in the order of the story file.
     */
    public List<String> getStages(String story, String difficulty)
    {
        return load(story, difficulty).stages().stream().map(StoryStage::id).toList();
    }

    /**
     * Get the stage of a story set of an id of the options.
     * 
     * @param story The name of the story set.
     * @param difficulty The difficulty, whose levels may have a chain of their own.
     * @param stage The id of the stage of the options.
     * @return The id, or the first stage of the story when it has none of that id.
     */
    public String getStage(String story, String difficulty, String stage)
    {
        final StoryFile file = load(story, difficulty);
        return file.getStage(stage) == null ? file.start() : stage;
    }

    /**
     * Get the stage file of a stage of a story set.
     * 
     * @param story The name of the story set.
     * @param difficulty The difficulty, whose levels may have a chain of their own.
     * @param stage The id of the stage of the options.
     * @return The key of the stage file of {@link #getStage(String, String, String)}.
     */
    public ResourceKey getStageFile(String story, String difficulty, String stage)
    {
        final StoryFile file = load(story, difficulty);
        return file.getStage(getStage(story, difficulty, stage)).stage();
    }
}
