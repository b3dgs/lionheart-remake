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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link SeamLinks} apart from {@link BossLinks}: the stages that meet of the custom story, none in the original
 * one, whose links without interruption lead to boss parts.
 */
final class SeamLinksTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = new Resources(new ClassPathProvider(SeamLinksTest.class.getClassLoader(),
                                                                                   ""));

    /**
     * Test the custom story: {@code meet-1} meets {@code meet-2}, which is no boss part.
     */
    @Test
    void testCustom()
    {
        final StoryFile story = StoryFile.load(RESOURCES, new ResourceKey("stories/custom/story.json"));
        final StoryStage first = story.getStage("meet-1");

        assertEquals("meet-2", SeamLinks.getSeam(story, first).to());
        assertNull(SeamLinks.getSeam(story, story.getStage("dusk")));
        assertNull(SeamLinks.getSeam(story, story.getStage("meet-2")));
        assertNull(BossLinks.getBossPart(story, first.stage()));
        assertNull(BossLinks.getHost(story, story.getStage("meet-2").stage()));
    }

    /**
     * Test the original story: no stage meets another one.
     */
    @Test
    void testOriginal()
    {
        final StoryFile story = StoryFile.load(RESOURCES, new ResourceKey("stories/lionheart/story.json"));
        for (final StoryStage stage : story.stages())
        {
            assertNull(SeamLinks.getSeam(story, stage), stage.id());
        }
    }
}
