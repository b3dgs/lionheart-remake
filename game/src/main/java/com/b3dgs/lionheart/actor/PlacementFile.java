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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.core.Scale;

/**
 * A placement file, {@code worlds/<world>/levels/<stage>/placement.json}, written by the level converter
 * (docs/levels.md): the limits of the camera and every record of the objects of the stage, in the order of the file of
 * the original ({@code original/entities.tsv}), read as {@link Placed}.
 * 
 * <p>
 * Units: meters from the bottom left of the level, y upwards; the area of a record is its bottom left corner and its
 * size; the delay in seconds, read in steps through {@link Scale}.
 * 
 * <pre>
 * {"format": "lionheart.placement", "version": 1, "camera": {"x": 0.0, "y": 0.0, "width": 344.0, "height": 72.0},
 *  "objects": [{"record": 1, "enemy": 35, "type": 11, "area": [52.375, 67.4375, 1.0, 1.0], "attached": 0,
 *               "delay": 0.0, "flags": 0, "params": [0]}]}
 * </pre>
 * 
 * @param cameraX The left of the limits of the camera, meters.
 * @param cameraY The bottom of the limits of the camera, meters.
 * @param cameraWidth The width of the limits of the camera, meters.
 * @param cameraHeight The height of the limits of the camera, meters.
 * @param records The records, in the order of the file, unmodifiable.
 */
public record PlacementFile(double cameraX, double cameraY, double cameraWidth, double cameraHeight,
                            List<Placed> records)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "placement";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** Values of an area: left, bottom, width, height. */
    private static final int AREA_VALUES = 4;
    /** Index of the height in an area. */
    private static final int AREA_HEIGHT = 3;

    /** Members of the limits of the camera. */
    private static final Schema CAMERA = new Schema();
    /** Left of the limits. */
    private static final Parameter<Double> CAMERA_X = CAMERA.real("x")
                                                            .description("Left of the limits, meters.")
                                                            .required();
    /** Bottom of the limits. */
    private static final Parameter<Double> CAMERA_Y = CAMERA.real("y")
                                                            .description("Bottom of the limits, meters, y up.")
                                                            .required();
    /** Width of the limits. */
    private static final Parameter<Double> CAMERA_WIDTH = CAMERA.real("width")
                                                                .description("Width of the limits, meters.")
                                                                .min(Double.valueOf(0.0))
                                                                .required();
    /** Height of the limits. */
    private static final Parameter<Double> CAMERA_HEIGHT = CAMERA.real("height")
                                                                 .description("Height of the limits, meters.")
                                                                 .min(Double.valueOf(0.0))
                                                                 .required();
    /** Members of a record. */
    private static final Schema RECORD = new Schema();
    /** Number of the record. */
    private static final Parameter<Integer> NUMBER = RECORD.integer("record")
                                                           .description("Number of the record in its file, from 1.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Index of the object in the set. */
    private static final Parameter<Integer> ENEMY = RECORD.integer("enemy")
                                                          .description("Index of the object in the set of the stage, "
                                                                       + "negative for a place without an object.")
                                                          .required();
    /** Type of the object. */
    private static final Parameter<Integer> TYPE = RECORD.integer("type")
                                                         .description("Type: tactic of enemies.tsv, -1: none.")
                                                         .min(Integer.valueOf(Placed.NO_TYPE))
                                                         .required();
    /** Area of the record. */
    private static final Parameter<List<Double>> AREA = RECORD.real("area")
                                                              .description("Left, bottom, width, height, meters, y up.")
                                                              .list()
                                                              .minCount(AREA_VALUES)
                                                              .maxCount(AREA_VALUES)
                                                              .required();
    /** Attached record. */
    private static final Parameter<Integer> ATTACHED = RECORD.integer("attached")
                                                             .description("Number of the record attached, 0 for none.")
                                                             .min(Integer.valueOf(Placed.NO_RECORD))
                                                             .defaultValue(Integer.valueOf(Placed.NO_RECORD));
    /** Initial delay. */
    private static final Parameter<Double> DELAY = RECORD.real("delay")
                                                         .description("Initial delay, seconds.")
                                                         .min(Double.valueOf(0.0))
                                                         .defaultValue(Double.valueOf(0.0));
    /** Flags. */
    private static final Parameter<Integer> FLAGS = RECORD.integer("flags")
                                                          .description("Flags of the record (objects.md, Record).")
                                                          .min(Integer.valueOf(0))
                                                          .defaultValue(Integer.valueOf(0));
    /** Parameters. */
    private static final Parameter<List<Integer>> PARAMS = RECORD.integer("params")
                                                                 .description("Parameters of the type.")
                                                                 .list()
                                                                 .defaultValue(List.of());
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Limits of the camera. */
    private static final Parameter<Configuration> CAMERA_MEMBER = SCHEMA.object("camera", CAMERA)
                                                                       .description("Limits of the camera.")
                                                                       .required();
    /** Records. */
    private static final Parameter<List<Configuration>> OBJECTS = SCHEMA.object("objects", RECORD)
                                                                        .description("Records of the objects.")
                                                                        .list()
                                                                        .defaultValue(List.of());

    static
    {
        CAMERA.close();
        RECORD.close();
        SCHEMA.close();
    }

    /**
     * Keep the values.
     * 
     * @param cameraX The left of the limits of the camera, meters.
     * @param cameraY The bottom of the limits of the camera, meters.
     * @param cameraWidth The width of the limits of the camera, meters.
     * @param cameraHeight The height of the limits of the camera, meters.
     * @param records The records, in the order of the file.
     */
    public PlacementFile
    {
        records = Collections.unmodifiableList(new ArrayList<>(records));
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
     * Get the schema of a record, for the files that hold records too (the waves of an arena).
     * 
     * @return The closed schema.
     */
    public static Schema getRecordSchema()
    {
        return RECORD;
    }

    /**
     * Load a placement file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The placement.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static PlacementFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of a placement file.
     * 
     * @param root The root of the document.
     * @return The placement.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static PlacementFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final Configuration camera = CAMERA_MEMBER.read(configuration);
        final double x = CAMERA_X.readDouble(camera);
        final double y = CAMERA_Y.readDouble(camera);
        final double width = CAMERA_WIDTH.readDouble(camera);
        final double height = CAMERA_HEIGHT.readDouble(camera);
        final List<Placed> records = new ArrayList<>();
        for (final Configuration object : OBJECTS.read(configuration))
        {
            records.add(readRecord(object));
        }
        configuration.checkAllRead();
        return new PlacementFile(x, y, width, height, records);
    }

    /**
     * Read a record.
     * 
     * @param object The record, read with {@link #getRecordSchema()}.
     * @return The record read.
     * @throws com.b3dgs.lionengine.DefinitionException If the record is refused.
     */
    public static Placed readRecord(Configuration object)
    {
        final List<Double> area = AREA.read(object);
        final List<Integer> params = PARAMS.read(object);
        final int[] values = new int[params.size()];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = params.get(i).intValue();
        }
        final Placed placed = new Placed(NUMBER.readInt(object),
                                         ENEMY.readInt(object),
                                         TYPE.readInt(object),
                                         new PlacedArea(area.get(0).doubleValue(),
                                                        area.get(1).doubleValue(),
                                                        area.get(2).doubleValue(),
                                                        area.get(AREA_HEIGHT).doubleValue()),
                                         ATTACHED.readInt(object),
                                         (int) Scale.toSteps(DELAY.readDouble(object)),
                                         FLAGS.readInt(object),
                                         values);
        object.checkAllRead();
        return placed;
    }

    /**
     * Find a record by its number.
     * 
     * @param number The number of the record, from 1.
     * @return The record, {@code null} if none.
     */
    Placed find(int number)
    {
        for (int i = 0; i < records.size(); i++)
        {
            final Placed placed = records.get(i);
            if (placed.getRecord() == number)
            {
                return placed;
            }
        }
        return null;
    }
}
