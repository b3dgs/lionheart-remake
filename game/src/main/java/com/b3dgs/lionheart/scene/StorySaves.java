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

import java.util.Optional;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;

/**
 * The game of a story in a difficulty and its save (requirement P2): {@code saves/<story>-<difficulty>.json}, the
 * story named by its folder in {@code stories/}, the difficulty by its file in {@code difficulties/}.
 */
final class StorySaves
{
    /**
     * Get the name of a story: the folder of its file.
     * 
     * @param story The key of the story file, {@code stories/<story>/story.json}.
     * @return The name.
     */
    static String getStoryName(ResourceKey story)
    {
        final String path = story.path();
        final int end = path.lastIndexOf('/');
        return path.substring(path.lastIndexOf('/', end - 1) + 1, end);
    }

    /**
     * Get the name of a difficulty: its file without extension.
     * 
     * @param difficulty The key of the difficulty file, {@code difficulties/<difficulty>.json}.
     * @return The name.
     */
    static String getDifficultyName(ResourceKey difficulty)
    {
        final String path = difficulty.path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        final int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /**
     * Start the game of the story of a setup: from its saved progress, else a new game.
     * 
     * @param services The services of the launcher, with the saves if any.
     * @param setup The story played and its difficulty.
     * @return The game.
     */
    static StoryRun start(PlayServices services, PlaySetup setup)
    {
        final StoryFile story = StoryFile.load(services.resources(), setup.story());
        final DifficultyFile difficulty = DifficultyFile.load(services.resources(), setup.difficulty());
        final Optional<Progress> progress = services.saves() == null
                                            ? Optional.empty()
                                            : services.saves()
                                                      .loadProgress(getStoryName(setup.story()),
                                                                    getDifficultyName(setup.difficulty()));
        return start(story, difficulty, progress);
    }

    /**
     * Start the game of a story: from its saved progress, else a new game.
     * 
     * @param story The story.
     * @param difficulty The difficulty.
     * @param progress The saved progress, empty for a new game.
     * @return The game.
     */
    static StoryRun start(StoryFile story, DifficultyFile difficulty, Optional<Progress> progress)
    {
        if (progress.isEmpty())
        {
            return new StoryRun(story, difficulty);
        }
        final Progress saved = progress.get();
        final Stock stock = new Stock(saved.maxHearts(), saved.hearts(), saved.tries() - 1, saved.sword());
        stock.setCrystals(saved.crystals());
        stock.setAmulet(saved.amulet());
        final StoryRun run = StoryRun.resume(story,
                                             difficulty,
                                             saved.stage(),
                                             saved.checkpoint(),
                                             stock,
                                             saved.tries(),
                                             saved.continues(),
                                             saved.points());
        run.setReturned(saved.returned() && run.getStage().id().equals(saved.stage()));
        return run;
    }

    /**
     * Get the progress of a game, its hit points full as at each start of a stage.
     * 
     * @param run The game.
     * @return The progress.
     */
    static Progress toProgress(StoryRun run)
    {
        return new Progress(run.getStage().id(),
                            run.getCheckpoint(),
                            run.getHearts(),
                            run.getHearts(),
                            run.getTries(),
                            run.getContinues(),
                            run.getCrystals(),
                            run.getSword(),
                            run.getPoints(),
                            run.hasAmulet(),
                            run.isReturned());
    }

    /**
     * Get what the player chose to play: the story in the difficulty of the options.
     * 
     * @param options The options.
     * @return The setup.
     */
    static PlaySetup setupOf(Options options)
    {
        return new PlaySetup(null,
                             new ResourceKey("stories/" + options.story() + "/story.json"),
                             new ResourceKey("difficulties/" + options.difficulty() + ".json"));
    }

    /**
     * Forget the saved progress of a story in a difficulty: a new game is saved in its place.
     * 
     * @param services The services of the launcher.
     * @param setup The story and the difficulty.
     */
    static void reset(PlayServices services, PlaySetup setup)
    {
        final StoryFile story = StoryFile.load(services.resources(), setup.story());
        final DifficultyFile difficulty = DifficultyFile.load(services.resources(), setup.difficulty());
        keep(services.saves(), setup, new StoryRun(story, difficulty), true);
    }

    /**
     * Keep the progress of a game in the saves, written now or at the next background.
     * 
     * @param saves The saves, {@code null} for none.
     * @param setup The story played.
     * @param run The game.
     * @param write {@code true} to write it now: at the end of a stage.
     */
    static void keep(Saves saves, PlaySetup setup, StoryRun run, boolean write)
    {
        if (saves != null)
        {
            saves.setProgress(getStoryName(setup.story()), getDifficultyName(setup.difficulty()), toProgress(run));
            if (write)
            {
                saves.write();
            }
        }
    }

    /**
     * Private constructor.
     */
    private StorySaves()
    {
        throw new UnsupportedOperationException();
    }
}
