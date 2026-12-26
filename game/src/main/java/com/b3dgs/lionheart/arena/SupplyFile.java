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
package com.b3dgs.lionheart.arena;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;

/**
 * The supply of an arena, {@code supply.json} ({@code lionheart.supply}; docs/remake/versus.md, "Potion"): an object
 * that comes from time to time at a place drawn between two sides.
 * 
 * <pre>
 * {"format": "lionheart.supply", "version": 1, "every": 20.0, "left": 16.0, "right": 46.0,
 *  "object": {"record": 1, "enemy": 5, "type": 38, "area": [31.0, 32.0, 1.0, 1.0], "flags": 128}}
 * </pre>
 * 
 * @param every The steps without the object before it comes.
 * @param left The least left of its area, meters.
 * @param right The greatest left of its area, meters.
 * @param object The record of the object; its left is drawn.
 */
public record SupplyFile(int every, double left, double right, Placed object)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "supply";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Time between two objects. */
    private static final Parameter<Double> EVERY_SECONDS = SCHEMA.real("every")
                                                         .description("Time without the object before it comes, "
                                                                      + "seconds.")
                                                         .min(Double.valueOf(1.0))
                                                         .required();
    /** Left side. */
    private static final Parameter<Double> LEFT_SIDE = SCHEMA.real("left")
                                                        .description("Least left of the object, meters.")
                                                        .min(Double.valueOf(0.0))
                                                        .required();
    /** Right side. */
    private static final Parameter<Double> RIGHT_SIDE = SCHEMA.real("right")
                                                         .description("Greatest left of the object, meters, over the "
                                                                      + "least one.")
                                                         .min(Double.valueOf(0.0))
                                                         .required();
    /** Object. */
    private static final Parameter<Configuration> RECORD = SCHEMA.object("object", PlacementFile.getRecordSchema())
                                                                 .description("Record of the object, its left drawn.")
                                                                 .required();

    static
    {
        SCHEMA.close();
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
     * Load a supply file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The supply.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static SupplyFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a supply file.
     * 
     * @param root The root of the document.
     * @return The supply.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field, or
     *             if the right side is not over the left one.
     */
    public static SupplyFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final double left = LEFT_SIDE.readDouble(configuration);
        final double right = RIGHT_SIDE.readDouble(configuration);
        if (right <= left)
        {
            throw configuration.createError(RIGHT_SIDE.getName(), "Not over the left side");
        }
        final SupplyFile file = new SupplyFile((int) Scale.toSteps(EVERY_SECONDS.readDouble(configuration)),
                                               left,
                                               right,
                                               PlacementFile.readRecord(RECORD.read(configuration)));
        configuration.checkAllRead();
        return file;
    }
}
