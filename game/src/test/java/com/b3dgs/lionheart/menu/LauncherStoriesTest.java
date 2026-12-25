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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test {@link LauncherStories} on the story sets of the game.
 */
final class LauncherStoriesTest
{
    /** The normal difficulty. */
    private static final String NORMAL = "normal";

    /** The story sets. */
    private final LauncherStories stories = new LauncherStories(LauncherFixture.RESOURCES);

    /**
     * Test the story sets of the game: the story of the original first, the third cave, then the custom one.
     */
    @Test
    void testNames()
    {
        assertEquals(List.of("lionheart", "underworld", "desert", "third-cave", "custom"), stories.getNames());
        assertEquals("custom", stories.getName("custom"));
        assertEquals("lionheart", stories.getName("other"));
        assertEquals(new ResourceKey("stories/custom/story.json"), stories.getFile("custom"));
        assertEquals(new ResourceKey("stories/lionheart/story.json"), stories.getFile("other"));
    }

    /**
     * Test that each story set can be offered and played: its name is in the strings, its difficulties have their file
     * and their name, each of its stages has its stage file.
     */
    @Test
    void testEveryStorySet()
    {
        final StringTable strings = Strings.load(LauncherFixture.RESOURCES, Strings.REFERENCE);
        for (final String story : stories.getNames())
        {
            assertTrue(strings.has(stories.getTitle(story)), story);
            assertTrue(stories.getDifficulties(story).contains("normal"), story);
            for (final String difficulty : stories.getDifficulties(story))
            {
                assertTrue(strings.has(stories.getDifficultyTitle(difficulty)), difficulty);
            }
            assertTrue(!stories.getStages(story, NORMAL).isEmpty(), story);
            for (final String stage : stories.getStages(story, NORMAL))
            {
                assertEquals(stage, stories.getStage(story, NORMAL, stage));
                assertNotNull(StageFile.load(LauncherFixture.RESOURCES, stories.getStageFile(story, NORMAL, stage)), stage);
            }
            assertEquals(stories.getStages(story, NORMAL).get(0), stories.getStage(story, NORMAL, ""), "the first stage");
            assertEquals(stories.getStages(story, NORMAL).get(0), stories.getStage(story, NORMAL, "unknown"));
        }
        assertEquals(new ResourceKey("difficulties/hard.json"), LauncherStories.getDifficultyFile("hard"));
    }
}
