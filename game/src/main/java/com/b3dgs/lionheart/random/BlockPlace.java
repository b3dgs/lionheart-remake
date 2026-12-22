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

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What a block of tiles does not say: where the ground is on its two sides, and its pickups. The hero enters a block
 * from the last column of the block before it and leaves it on its own last column: the exit of a block is the entry of
 * the next one.
 * 
 * @param name The name of the block in the blocks file.
 * @param entry The row of the ground on its left side, from its bottom: the feet are on the top of this row.
 * @param exit The row of the ground on its right side, from its bottom.
 * @param pickups The pickups.
 */
public record BlockPlace(String name, int entry, int exit, List<BlockPickup> pickups)
{
    /** Members of a place. */
    private static final Schema SCHEMA = new Schema();
    /** Name of the block. */
    private static final Parameter<String> NAME = SCHEMA.text("name")
                                                        .description("Name of the block in the blocks file.")
                                                        .minLength(1)
                                                        .required();
    /** Row of the entry. */
    private static final Parameter<Integer> ENTRY = SCHEMA.integer("entry")
                                                          .description("Row of the ground on the left.")
                                                          .min(Integer.valueOf(0))
                                                          .required();
    /** Row of the exit. */
    private static final Parameter<Integer> EXIT = SCHEMA.integer("exit")
                                                         .description("Row of the ground on the right.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Pickups. */
    private static final Parameter<List<Configuration>> PICKUPS = SCHEMA.object("pickups", BlockPickup.getSchema())
                                                                        .description("Pickups of the block.")
                                                                        .list()
                                                                        .defaultValue(List.of());

    /**
     * Keep the values.
     * 
     * @param name The name of the block.
     * @param entry The row of the ground on its left side.
     * @param exit The row of the ground on its right side.
     * @param pickups The pickups.
     */
    public BlockPlace
    {
        pickups = List.copyOf(pickups);
    }

    /**
     * Get the schema of a place, for the schema of the file.
     * 
     * @return The schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a place.
     * 
     * @param configuration The object of the place.
     * @return The place.
     */
    static BlockPlace read(Configuration configuration)
    {
        return new BlockPlace(NAME.read(configuration),
                              ENTRY.readInt(configuration),
                              EXIT.readInt(configuration),
                              PICKUPS.read(configuration).stream().map(BlockPickup::read).toList());
    }

    /**
     * Write the place as an object.
     * 
     * @param json The writer.
     */
    void write(JsonWriter json)
    {
        json.beginObject().name(NAME.getName()).value(name).name(ENTRY.getName()).value(entry);
        json.name(EXIT.getName()).value(exit).name(PICKUPS.getName()).beginArray();
        for (final BlockPickup pickup : pickups)
        {
            json.beginObject();
            pickup.write(json, 0, 0);
            json.endObject();
        }
        json.endArray().endObject();
    }

    /**
     * Get how much the ground goes up from the left to the right.
     * 
     * @return The rows, negative when it goes down.
     */
    public int getRise()
    {
        return exit - entry;
    }
}
