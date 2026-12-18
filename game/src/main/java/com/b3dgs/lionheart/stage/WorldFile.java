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
 * A world file, {@code worlds/<world>/world.json}: a world is a folder (requirement W1) of stages, tiles, theme and
 * sprites; its file gives its name and its stages.
 * 
 * <pre>
 * {"format": "lionheart.world", "version": 1, "title": "world.swamp", "stages": ["worlds/swamp/levels/one/stage.json"]}
 * </pre>
 * 
 * @param title The key of the name of the world in the strings files.
 * @param stages The keys of the stage files of the world, in the order of play, at least one.
 */
public record WorldFile(String title, List<ResourceKey> stages)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "world";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Name of the world. */
    private static final Parameter<String> TITLE_MEMBER = SCHEMA.text("title")
                                                                .description(
                                                                    "Key of the name of the world in the strings.")
                                                                .minLength(1)
                                                                .required();
    /** Stages of the world. */
    private static final Parameter<List<String>> STAGES_MEMBER = SCHEMA.resourceKey("stages")
                                                                       .description(
                                                                           "Stage files of the world, in order.")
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
     * @param title The key of the name of the world in the strings files.
     * @param stages The keys of the stage files of the world, in the order of play.
     */
    public WorldFile
    {
        stages = List.copyOf(stages);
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
     * Load a world file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The world.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static WorldFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a world file.
     * 
     * @param root The root of the document.
     * @return The world.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static WorldFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final String title = TITLE_MEMBER.read(configuration);
        final List<ResourceKey> stages = new ArrayList<>();
        for (final String stage : STAGES_MEMBER.read(configuration))
        {
            stages.add(new ResourceKey(stage));
        }
        configuration.checkAllRead();
        return new WorldFile(title, stages);
    }
}
