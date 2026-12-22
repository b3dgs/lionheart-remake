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
import com.b3dgs.lionheart.actor.PlacedArea;

/**
 * A pickup of a block, as a record of a placement file without what a pickup does not use.
 * 
 * @param enemy The index of the object in the actors of the stage.
 * @param type The type of the object.
 * @param area The area, meters from the bottom left of the block, y upwards.
 */
public record BlockPickup(int enemy, int type, PlacedArea area)
{
    /** Member of the index of the object. */
    static final String ENEMY_NAME = "enemy";
    /** Member of the type. */
    static final String TYPE_NAME = "type";
    /** Member of the area. */
    static final String AREA_NAME = "area";
    /** Values of an area: left, bottom, width, height. */
    private static final int AREA_VALUES = 4;
    /** Index of the height in an area. */
    private static final int AREA_HEIGHT = 3;

    /** Members of a pickup. */
    private static final Schema SCHEMA = new Schema();
    /** Index of the object. */
    private static final Parameter<Integer> ENEMY = SCHEMA.integer(ENEMY_NAME)
                                                          .description("Index in the actors of the stage.")
                                                          .min(Integer.valueOf(0))
                                                          .required();
    /** Type of the object. */
    private static final Parameter<Integer> TYPE = SCHEMA.integer(TYPE_NAME)
                                                         .description("Type of the object.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Area. */
    private static final Parameter<List<Double>> AREA = SCHEMA.real(AREA_NAME)
                                                              .description("Left, bottom, width, height in the block, "
                                                                           + "meters, y up.")
                                                              .list()
                                                              .minCount(AREA_VALUES)
                                                              .maxCount(AREA_VALUES)
                                                              .required();

    /**
     * Get the schema of a pickup, for the schema of the file.
     * 
     * @return The schema.
     */
    static Schema getSchema()
    {
        return SCHEMA;
    }

    /**
     * Read a pickup.
     * 
     * @param configuration The object of the pickup.
     * @return The pickup.
     */
    static BlockPickup read(Configuration configuration)
    {
        final List<Double> area = AREA.read(configuration);
        return new BlockPickup(ENEMY.readInt(configuration),
                               TYPE.readInt(configuration),
                               new PlacedArea(area.get(0).doubleValue(),
                                              area.get(1).doubleValue(),
                                              area.get(2).doubleValue(),
                                              area.get(AREA_HEIGHT).doubleValue()));
    }

    /**
     * Write the members of the pickup in the object being written, moved: in its block, or in a level.
     * 
     * @param json The writer, inside an object.
     * @param x The columns to the right.
     * @param y The rows upwards.
     */
    void write(JsonWriter json, int x, int y)
    {
        json.name(ENEMY_NAME).value(enemy).name(TYPE_NAME).value(type).name(AREA_NAME).beginArray();
        json.value(area.x() + x).value(area.y() + y).value(area.width()).value(area.height()).endArray();
    }
}
