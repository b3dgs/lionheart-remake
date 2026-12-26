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
package com.b3dgs.lionheart.gallery;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The list of the files a converter wrote, {@code gallery/<converter>.json} in the resources of the game: written
 * whole by the command line of the module {@code convert} after each run of the converter, read by the gallery to
 * know what to show, and by {@code --check} to find the files the converter no longer writes. The resources of a
 * class path cannot be listed, hence the list.
 * 
 * <pre>
 * {"format": "lionheart.gallery", "version": 1, "converter": "level", "files": ["worlds/swamp/levels/one/stage.json"]}
 * </pre>
 * 
 * @param converter The name of the converter.
 * @param files The keys of the files it wrote, sorted.
 */
public record Contents(String converter, List<ResourceKey> files)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "gallery";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Folder of the lists in the resources. */
    public static final String FOLDER = "gallery/";
    /**
     * Names of the converters, in the order of the gallery: levels, pictures, themes and sounds, texts, the third
     * cave, the other stages of the remake. The command line of {@code convert} registers one converter of each name.
     */
    public static final List<String> CONVERTERS = List.of("level",
                                                            "picture",
                                                            "theme",
                                                            "sound",
                                                            "text",
                                                            "menu",
                                                            "cinematic",
                                                            "cave",
                                                            "underworld",
                                                            "desert",
                                                            "beginner",
                                                            "arena");

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** The names of the converters, as an array. */
    private static final String[] NAMES = CONVERTERS.toArray(new String[0]);
    /** Converter. */
    private static final Parameter<String> CONVERTER_MEMBER = SCHEMA.choice("converter", NAMES)
                                                                    .description("Name of the converter.")
                                                                    .required();
    /** Files. */
    private static final Parameter<List<String>> FILES_MEMBER = SCHEMA.resourceKey("files")
                                                                      .description("Files the converter wrote, sorted.")
                                                                      .minLength(1)
                                                                      .list()
                                                                      .required();

    static
    {
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param converter The name of the converter.
     * @param files The keys of the files it wrote.
     */
    public Contents
    {
        files = List.copyOf(files);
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
     * Get the key of the list of a converter.
     * 
     * @param converter The name of the converter.
     * @return The key, {@code gallery/<converter>.json}.
     */
    public static ResourceKey key(String converter)
    {
        return new ResourceKey(FOLDER + converter + ".json");
    }

    /**
     * Load the list of a converter.
     * 
     * @param resources The resources of the game.
     * @param converter The name of the converter.
     * @return The list.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static Contents load(Resources resources, String converter)
    {
        return read(DataFiles.read(resources, key(converter)));
    }

    /**
     * Read the root of a list.
     * 
     * @param root The root of the document.
     * @return The list.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static Contents read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final String converter = CONVERTER_MEMBER.read(configuration);
        final List<ResourceKey> files = new ArrayList<>();
        for (final String file : FILES_MEMBER.read(configuration))
        {
            files.add(new ResourceKey(file));
        }
        configuration.checkAllRead();
        return new Contents(converter, files);
    }

    /**
     * Write the list as the bytes of its file, the files sorted.
     * 
     * @return The bytes of the file.
     */
    public byte[] write()
    {
        final List<String> paths = new ArrayList<>();
        for (final ResourceKey file : files)
        {
            paths.add(file.path());
        }
        paths.sort(null);
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(Configuration.FORMAT).value(FORMAT);
        writer.name(Configuration.VERSION).value(VERSION);
        writer.name(CONVERTER_MEMBER.getName()).value(converter);
        writer.name(FILES_MEMBER.getName()).beginArray();
        for (final String path : paths)
        {
            writer.value(path);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }
}
