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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link StoryIndex} on its example, {@code data/stories.json}, and on the story sets of the game.
 */
final class StoryIndexTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();

    /**
     * Read a document.
     * 
     * @param text The text of the document.
     * @return Its root.
     */
    private static JsonValue root(String text)
    {
        return new JsonReader().read(text.getBytes(StandardCharsets.UTF_8), "stories.json");
    }

    /**
     * Test the example: the story files in their order, and their names, the folders of the files.
     */
    @Test
    void testExample()
    {
        final StoryIndex index = StoryIndex.read(DataFiles.read(RESOURCES, new ResourceKey("data/stories.json")));

        assertEquals(List.of(new ResourceKey("data/story.json"), new ResourceKey("data/other/story.json")),
                     index.stories());
        assertEquals(List.of("data", "other"), index.getNames());
        assertEquals("lionheart.stories", StoryIndex.FORMAT);
        assertEquals("lionheart", StoryIndex.getName(new ResourceKey("stories/lionheart/story.json")));
        assertEquals(new ResourceKey("stories/custom/story.json"), StoryIndex.getKey("custom"));
        assertNotNull(StoryIndex.getSchema());
    }

    /**
     * Test the story sets of the game: the story of the original first, each file a story that reads, in its folder
     * of {@code stories/}.
     */
    @Test
    void testGame()
    {
        final StoryIndex index = StoryIndex.load(RESOURCES);

        assertEquals("lionheart", index.getNames().get(0));
        for (final ResourceKey story : index.stories())
        {
            assertEquals(story, StoryIndex.getKey(StoryIndex.getName(story)));
            final StoryFile file = StoryFile.load(RESOURCES, story);
            assertNotNull(file.getStage(file.start()), story.path());
        }
    }

    /**
     * Test the documents refused: no story, another format, an unknown member.
     */
    @Test
    void testRefused()
    {
        final JsonValue empty = root("{\"format\": \"lionheart.stories\", \"version\": 1, \"stories\": []}");
        final JsonValue other = root("{\"format\": \"lionheart.story\", \"version\": 1, \"stories\": [\"a\"]}");
        final JsonValue none = root("{\"format\": \"lionheart.stories\", \"version\": 1}");
        final JsonValue unknown = root("{\"format\": \"lionheart.stories\", \"version\": 1,"
                                       + " \"stories\": [\"a/story.json\"], \"other\": 1}");

        assertThrows(DefinitionException.class, () -> StoryIndex.read(empty));
        assertThrows(DefinitionException.class, () -> StoryIndex.read(other));
        assertThrows(DefinitionException.class, () -> StoryIndex.read(none));
        assertThrows(DefinitionException.class, () -> StoryIndex.read(unknown));
    }
}
