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

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * What a play scene plays: one stage, or a story in a difficulty (requirement P1).
 * 
 * @param stage The key of the stage file played alone, {@code null} for a story.
 * @param story The key of the story file, {@code null} for a stage alone.
 * @param difficulty The key of the difficulty file of the story, {@code null} for a stage alone.
 */
public record PlaySetup(ResourceKey stage, ResourceKey story, ResourceKey difficulty)
{
    /** Folder of the test stage of the hero. */
    private static final String TEST_STAGE = "worlds/test/levels/moves/";
    /** The test stage of the hero, played alone: its objects and music are in its stage file. */
    public static final PlaySetup TEST = new PlaySetup(new ResourceKey(TEST_STAGE + "stage.json"), null, null);
    /** The story of the original game in its normal difficulty, the start of the launchers. */
    public static final PlaySetup ORIGINAL_STORY = new PlaySetup(null,
                                                        new ResourceKey("stories/lionheart/story.json"),
                                                        new ResourceKey("difficulties/normal.json"));

    /** Separator of the world in the name of a theme file. */
    private static final char SEPARATOR = '-';
    /** Extension of the theme files. */
    private static final String EXTENSION = ".json";

    /**
     * Check the setup.
     * 
     * @param stage The key of the stage file played alone, {@code null} for a story.
     * @param story The key of the story file, {@code null} for a stage alone.
     * @param difficulty The key of the difficulty file of the story, {@code null} for a stage alone.
     * @throws IllegalArgumentException If it is neither a stage alone nor a story with its difficulty.
     */
    public PlaySetup
    {
        if (stage == null == (story == null) || story == null != (difficulty == null))
        {
            throw new IllegalArgumentException("A stage alone, or a story with its difficulty");
        }
    }

    /**
     * Tell if a story is played.
     * 
     * @return {@code true} for a story, {@code false} for a stage alone.
     */
    public boolean isStory()
    {
        return story != null;
    }

    /**
     * Get the music of a stage: the one its rules name, else the stage music of the world of its theme, read from
     * the name of the theme file ({@code <world>-<stage>.json}).
     * 
     * @param file The stage file.
     * @return The song, {@code null} if none is named and the theme file is not named after a world.
     */
    public static Track getMusic(StageFile file)
    {
        if (file.rules().music() != null)
        {
            return new Track(file.rules().music(), file.rules().song());
        }
        final String path = file.theme().path();
        final String name = path.substring(path.lastIndexOf('/') + 1);
        final int separator = name.indexOf(SEPARATOR);
        Track track = null;
        if (separator > 0 && name.endsWith(EXTENSION) && isNumber(name.substring(0, separator)))
        {
            final int world = Integer.parseInt(name.substring(0, separator));
            track = Tracks.stage(world, name.substring(0, name.length() - EXTENSION.length()), false);
        }
        return track;
    }

    /**
     * Tell if a text is a number.
     * 
     * @param text The text.
     * @return {@code true} if it has only digits.
     */
    private static boolean isNumber(String text)
    {
        return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
    }
}
