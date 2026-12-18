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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * A type of actor ready to create objects: its type file ({@link ActorTypeFile}), the animations of its sheet
 * ({@link ActorSheet}) and the factory of its behaviour ({@link ActorFactory}).
 */
public final class ActorKind
{
    /**
     * Load a kind from its type file and its sheet.
     * 
     * @param resources The resources of the game.
     * @param key The key of the actor type file.
     * @param factory The factory of the behaviour of its type.
     * @return The kind.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public static ActorKind load(Resources resources, ResourceKey key, ActorFactory factory)
    {
        final ActorTypeFile file = ActorTypeFile.load(resources, key);
        return new ActorKind(key, file, ActorSheet.load(resources, file.sheet()), factory);
    }

    /** The key of the actor type file. */
    private final ResourceKey key;
    /** The type file. */
    private final ActorTypeFile file;
    /** The sheet. */
    private final ActorSheet sheet;
    /** The factory of the behaviour. */
    private final ActorFactory factory;
    /** The values of the behaviour, {@code null} for none. */
    private final Configuration values;

    /**
     * Create a kind.
     * 
     * @param key The key of the actor type file.
     * @param file The type file.
     * @param sheet The sheet.
     * @param factory The factory of the behaviour of its type.
     */
    public ActorKind(ResourceKey key, ActorTypeFile file, ActorSheet sheet, ActorFactory factory)
    {
        super();

        this.key = key;
        this.file = file;
        this.sheet = sheet;
        this.factory = factory;
        final JsonValue read = file.values();
        values = read != null ? new Configuration(read.asObject()) : null;
    }

    /**
     * Get the key of the actor type file.
     * 
     * @return The key.
     */
    public ResourceKey getKey()
    {
        return key;
    }

    /**
     * Get the type file.
     * 
     * @return The type file.
     */
    public ActorTypeFile getFile()
    {
        return file;
    }

    /**
     * Get the type.
     * 
     * @return The type: the column {@code tactic} of {@code original/enemies.tsv}.
     */
    public int getType()
    {
        return file.type();
    }

    /**
     * Get the sheet.
     * 
     * @return The sheet.
     */
    public ActorSheet getSheet()
    {
        return sheet;
    }

    /**
     * Get the factory of the behaviour.
     * 
     * @return The factory.
     */
    public ActorFactory getFactory()
    {
        return factory;
    }

    /**
     * Get an integer of the values of the behaviour.
     * 
     * @param name The name of the value.
     * @param defaultValue The value when the file has none.
     * @return The value.
     */
    public int getInt(String name, int defaultValue)
    {
        if (values == null)
        {
            return defaultValue;
        }
        return values.getInt(name, defaultValue);
    }

    /**
     * Get a boolean of the values of the behaviour.
     * 
     * @param name The name of the value.
     * @param defaultValue The value when the file has none.
     * @return The value.
     */
    public boolean getBoolean(String name, boolean defaultValue)
    {
        if (values == null)
        {
            return defaultValue;
        }
        return values.getBoolean(name, defaultValue);
    }

    /**
     * Get a list of integers of the values of the behaviour.
     * 
     * @param name The name of the value.
     * @return The values, empty when the file has none.
     */
    public int[] getInts(String name)
    {
        final JsonArray array = values != null ? values.getArray(name, null) : null;
        final int[] read = new int[array != null ? array.size() : 0];
        for (int i = 0; i < read.length; i++)
        {
            read[i] = array.get(i).asInt();
        }
        return read;
    }

    @Override
    public String toString()
    {
        return key.path();
    }
}
