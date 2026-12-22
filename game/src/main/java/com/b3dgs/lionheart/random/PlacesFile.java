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
package com.b3dgs.lionheart.random;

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
 * The file beside a blocks file of the engine, with what the blocks of tiles do not hold: the ground on the two sides
 * of each block, its pickups, and the tile of the sky that fills a level around the blocks. Written by a tool of the
 * editor with the blocks file, never by hand.
 * 
 * <pre>
 * {"format": "lionheart.blocks", "version": 1, "sky": 12, "places": [{"name": "hole", "entry": 6, "exit": 6,
 *  "pickups": [{"enemy": 0, "type": 5, "area": [4.0, 8.0, 1.0, 1.0]}]}]}
 * </pre>
 * 
 * @param sky The tile that fills a level around the blocks.
 * @param places The places, in the order of the blocks.
 */
public record PlacesFile(int sky, List<BlockPlace> places)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "blocks";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Tile of the sky. */
    private static final Parameter<Integer> SKY = SCHEMA.integer("sky")
                                                        .description("Tile that fills a level around the blocks.")
                                                        .min(Integer.valueOf(0))
                                                        .required();
    /** Places. */
    private static final Parameter<List<Configuration>> PLACES = SCHEMA.object("places", BlockPlace.getSchema())
                                                                       .description("Sides and pickups of each block.")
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
     * @param sky The tile that fills a level around the blocks.
     * @param places The places, in the order of the blocks.
     */
    public PlacesFile
    {
        places = List.copyOf(places);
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
     * Load the file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The places.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static PlacesFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of the file.
     * 
     * @param root The root of the document.
     * @return The places.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static PlacesFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final int sky = SKY.readInt(configuration);
        final List<BlockPlace> places = new ArrayList<>();
        for (final Configuration place : PLACES.read(configuration))
        {
            places.add(BlockPlace.read(place));
        }
        configuration.checkAllRead();
        return new PlacesFile(sky, places);
    }

    /**
     * Write the file.
     * 
     * @return The bytes of the file.
     */
    public byte[] write()
    {
        final JsonWriter json = new JsonWriter();
        json.beginObject().name(Configuration.FORMAT).value(FORMAT).name(Configuration.VERSION).value(VERSION);
        json.name(SKY.getName()).value(sky).name(PLACES.getName()).beginArray();
        for (final BlockPlace place : places)
        {
            place.write(json);
        }
        json.endArray().endObject();
        return json.toBytes();
    }
}
