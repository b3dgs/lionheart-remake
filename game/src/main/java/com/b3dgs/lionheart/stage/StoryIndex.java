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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The story sets of the game, {@code stories/stories.json}: the story files the launcher menu offers, in its order,
 * the story of the original first. A story set is a folder of {@code stories/} named in this file: the game cannot
 * list a folder of its resources, on any platform.
 * 
 * <pre>
 * {"format": "lionheart.stories", "version": 1, "stories": ["stories/lionheart/story.json"]}
 * </pre>
 * 
 * @param stories The keys of the story files, {@code stories/<name>/story.json}, in the order of the menu, at least
 *            one.
 */
public record StoryIndex(List<ResourceKey> stories)
{
    /** Name of the member of the story files, and of the format after its prefix. */
    private static final String STORIES = "stories";
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + STORIES;
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** The key of the file. */
    public static final ResourceKey KEY = new ResourceKey("stories/stories.json");
    /** Folder of the stories. */
    private static final String FOLDER = "stories/";
    /** The file of a story in its folder. */
    private static final String FILE = "/story.json";
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Stories of the game. */
    private static final Parameter<List<String>> STORIES_MEMBER = SCHEMA.resourceKey(STORIES)
                                                                        .description(
                                                                            "Story files offered, in order.")
                                                                        .minLength(1)
                                                                        .list()
                                                                        .minCount(1)
                                                                        .required();

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param stories The keys of the story files, in the order of the menu.
     */
    public StoryIndex
    {
        stories = List.copyOf(stories);
    }

    /**
     * Get the schema of the root of the file, for the editor.
     * 
     * @return The closed schema.
     */
    public static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Load the story sets of the game, or their override.
     * 
     * @param resources The resources of the game.
     * @return The story sets.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static StoryIndex load(Resources resources)
    {
        return read(DataFiles.read(resources, KEY));
    }

    /**
     * Read the root of the file of the story sets.
     * 
     * @param root The root of the document.
     * @return The story sets.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static StoryIndex read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final List<ResourceKey> stories = new ArrayList<>();
        for (final String story : STORIES_MEMBER.read(configuration))
        {
            stories.add(new ResourceKey(story));
        }
        configuration.checkAllRead();
        return new StoryIndex(stories);
    }

    /**
     * Get the key of the file of a story set.
     * 
     * @param name The name of the story set, its folder in {@code stories/}.
     * @return The key of its story file.
     */
    public static ResourceKey getKey(String name)
    {
        return new ResourceKey(FOLDER + name + FILE);
    }

    /**
     * Get the name of a story set: the folder of its file, as the options and the saves name it.
     * 
     * @param story The key of the story file, {@code stories/<name>/story.json}.
     * @return The name.
     */
    public static String getName(ResourceKey story)
    {
        final String path = story.path();
        final int end = path.lastIndexOf('/');
        return path.substring(path.lastIndexOf('/', end - 1) + 1, end);
    }

    /**
     * Get the names of the story sets.
     * 
     * @return The names, in the order of the menu.
     */
    public List<String> getNames()
    {
        return stories.stream().map(StoryIndex::getName).toList();
    }
}
