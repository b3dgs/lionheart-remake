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
package com.b3dgs.lionheart.core;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The reading of the data files of the game: strict JSON whose root object starts with {@code format}, named
 * {@code lionheart.<name>}, and an integer {@code version}, read by the engine reader and the schema of its format.
 * 
 * <p>
 * A reader refuses, with a {@link DefinitionException} naming the file, its line and the field: a file of another
 * format, a version newer than its own, a missing required field, a value of a wrong kind or range, an unknown field.
 * 
 * <p>
 * Override (docs/decisions/0008-converted-files.md): a converted file is never edited. A file written by hand to
 * replace it lies next to it, with {@value #OVERRIDE} before the extension ({@code stage-override.json} for
 * {@code stage.json}), and the game reads it instead of the converted one. The files of the player
 * ({@link DataFolder}) come before both: a file of the data folder, or its override there, wins over a packaged
 * override.
 */
public final class DataFiles
{
    /** Prefix of the format names of the game. */
    public static final String PREFIX = "lionheart.";
    /** Mark of an override file, before the extension of the name of the file it replaces. */
    public static final String OVERRIDE = "-override";
    /** Largest data file read, in bytes. */
    public static final int MAX_BYTES = JsonReader.DEFAULT_MAX_DOCUMENT_SIZE;

    /**
     * Get the key of the override of a file: the same folder and name, {@value #OVERRIDE} before the extension.
     * 
     * @param key The key of the file.
     * @return The key of its override.
     */
    public static ResourceKey getOverride(ResourceKey key)
    {
        final String path = key.path();
        final int slash = path.lastIndexOf('/');
        final int dot = path.lastIndexOf('.');
        if (dot > slash + 1)
        {
            return new ResourceKey(path.substring(0, dot) + OVERRIDE + path.substring(dot));
        }
        return new ResourceKey(path + OVERRIDE);
    }

    /**
     * Get the key of the file an override replaces.
     * 
     * @param key A key.
     * @return The key of the file replaced, {@code null} if the key is not one of an override.
     */
    public static ResourceKey getReplaced(ResourceKey key)
    {
        final String path = key.path();
        final int slash = path.lastIndexOf('/');
        final int dot = path.lastIndexOf('.');
        final int end = dot > slash + 1 ? dot : path.length();
        final int start = end - OVERRIDE.length();
        if (start > slash + 1 && path.startsWith(OVERRIDE, start))
        {
            return new ResourceKey(path.substring(0, start) + path.substring(end));
        }
        return null;
    }

    /**
     * Get the key the game reads for a file: its override when there is one, else the file. The data folder of the
     * player comes first: its override, else its file, else the packaged override, else the packaged file.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The key to read.
     */
    public static ResourceKey resolve(Resources resources, ResourceKey key)
    {
        final ResourceKey override = getOverride(key);
        if (resources.exists(DataFolder.own(override))
            || !resources.exists(DataFolder.own(key)) && resources.exists(override))
        {
            return override;
        }
        return key;
    }

    /**
     * Read the root of a data file, or of its override when there is one.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The root of the document, its source the key read.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file is missing or cannot be read.
     * @throws DefinitionException If the file is not strict JSON or is too large.
     */
    public static JsonValue read(Resources resources, ResourceKey key)
    {
        final ResourceKey read = resolve(resources, key);
        final byte[] bytes = resources.readBytes(read, MAX_BYTES);
        if (bytes.length > MAX_BYTES)
        {
            throw new DefinitionException("Above " + MAX_BYTES + " bytes", read.path(), DefinitionException.UNKNOWN,
                                          DefinitionException.UNKNOWN, "$");
        }
        return new JsonReader().read(bytes, read.path());
    }

    /**
     * Open the root of a document of a format: an object of this format and of a version it knows.
     * 
     * @param root The root of the document.
     * @param format The name of the format.
     * @param version The newest version the reader knows.
     * @return The configuration of the root, {@code format} and {@code version} read.
     * @throws DefinitionException If the root is not an object, is of another format or of a newer version.
     */
    public static Configuration open(JsonValue root, String format, int version)
    {
        final Configuration configuration = new Configuration(root.asObject());
        configuration.checkFormat(format, version);
        return configuration;
    }

    /**
     * Private constructor.
     */
    private DataFiles()
    {
        throw new UnsupportedOperationException();
    }
}
