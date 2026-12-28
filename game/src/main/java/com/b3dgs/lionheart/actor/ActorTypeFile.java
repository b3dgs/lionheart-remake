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
 * An actor type file, {@code worlds/<world>/sprites/<actor>-type.json}, next to the sprite sheet of the actor: its type
 * (the behaviour of docs/architecture.md, "Actors"), its sheet, its hit points, its box and the values of its
 * behaviour.
 * 
 * <p>
 * Units: the box is written in pixels of the specs, its offset from the pivot of the sprite with y downwards
 * ({@code original/objects.tsv}, {@code box_x} to {@code box_height}); the reader gives meters, y upwards, through
 * {@link Scale}. The base line is the distance from the position to the feet ({@code base_line} of
 * {@code original/enemies.tsv}, objects.md "Objects on the ground"), written in pixels, read in meters. The values of
 * the behaviour are kept as written, for the type to read with its own schema.
 * 
 * <pre>
 * {"format": "lionheart.actor", "version": 1, "type": 3, "sheet": "worlds/swamp/sprites/frog.json", "hits": 2,
 *  "box": {"x": -8, "y": -16, "width": 16, "height": 16}, "baseLine": 24, "values": {}}
 * </pre>
 * 
 * @param type The type: the column {@code tactic} of {@code original/enemies.tsv}.
 * @param sheet The key of the sprite sheet file.
 * @param hits The hit points, {@link Actor#CANNOT_BE_HIT} if the actor counts no hit.
 * @param box The box, {@code null} if the actor has none.
 * @param boxes The boxes of the pictures whose box is not {@code box}, empty for none.
 * @param baseLine The distance from the position to the feet, meters, 0 if none.
 * @param values The values of the behaviour, {@code null} if none.
 */
public record ActorTypeFile(int type,
                            ResourceKey sheet,
                            int hits,
                            ActorBox box,
                            List<CellBox> boxes,
                            double baseLine,
                            JsonValue values)
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "actor";
    /** Newest version of the format. */
    public static final int VERSION = 1;

    /** Name of the member of a box. */
    private static final String MEMBER_BOX = "box";

    /** Members of the box. */
    private static final Schema BOX_SCHEMA = new Schema();
    /** Horizontal offset of the box. */
    private static final Parameter<Integer> BOX_X = BOX_SCHEMA.integer("x")
                                                       .description("Left of the box from the pivot, pixels.")
                                                       .defaultValue(Integer.valueOf(0));
    /** Vertical offset of the box. */
    private static final Parameter<Integer> BOX_Y = BOX_SCHEMA.integer("y")
                                                       .description("Top of the box from the pivot, pixels, down.")
                                                       .defaultValue(Integer.valueOf(0));
    /** Width of the box. */
    private static final Parameter<Integer> BOX_WIDTH = BOX_SCHEMA.integer("width")
                                                           .description("Width of the box, pixels.")
                                                           .min(Integer.valueOf(1))
                                                           .required();
    /** Height of the box. */
    private static final Parameter<Integer> BOX_HEIGHT = BOX_SCHEMA.integer("height")
                                                            .description("Height of the box, pixels.")
                                                            .min(Integer.valueOf(1))
                                                            .required();
    /** Members of the box of some pictures. */
    private static final Schema CELLS_SCHEMA = new Schema();
    /** First cell. */
    private static final Parameter<Integer> CELLS_FIRST = CELLS_SCHEMA.integer("first")
                                                             .description("First cell of the sheet with this box.")
                                                             .min(Integer.valueOf(0))
                                                             .required();
    /** Last cell. */
    private static final Parameter<Integer> CELLS_LAST = CELLS_SCHEMA.integer("last")
                                                            .description("Last cell of the sheet with this box.")
                                                            .min(Integer.valueOf(0))
                                                            .required();
    /** Box of the cells. */
    private static final Parameter<Configuration> CELLS_BOX = CELLS_SCHEMA.object(MEMBER_BOX, BOX_SCHEMA)
                                                                 .description("Box of these cells.")
                                                                 .required();
    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Type. */
    private static final Parameter<Integer> TYPE_MEMBER = SCHEMA.integer("type")
                                                         .description("Type: column tactic of enemies.tsv.")
                                                         .min(Integer.valueOf(0))
                                                         .required();
    /** Sheet. */
    private static final Parameter<String> SHEET_MEMBER = SCHEMA.resourceKey("sheet")
                                                         .description("Sprite sheet file.")
                                                         .minLength(1)
                                                         .required();
    /** Hit points. */
    private static final Parameter<Integer> HITS_MEMBER = SCHEMA.integer("hits")
                                                         .description("Hit points, -1 if it counts no hit.")
                                                         .min(Integer.valueOf(Actor.CANNOT_BE_HIT))
                                                         .defaultValue(Integer.valueOf(Actor.CANNOT_BE_HIT));
    /** Box. */
    private static final Parameter<Configuration> BOX_MEMBER = SCHEMA.object(MEMBER_BOX, BOX_SCHEMA)
                                                                    .description("Box of the actor.")
                                                                    .optional();
    /** Boxes of some pictures. */
    private static final Parameter<List<Configuration>> BOXES_MEMBER = SCHEMA.object("boxes", CELLS_SCHEMA)
                                                                          .description("Boxes of the pictures whose "
                                                                                       + "box is another one.")
                                                                          .list()
                                                                          .optional();
    /** Base line. */
    private static final Parameter<Integer> BASE_LINE = SCHEMA.integer("baseLine")
                                                              .description("Distance from the position to the feet, "
                                                                           + "pixels.")
                                                              .min(Integer.valueOf(0))
                                                              .defaultValue(Integer.valueOf(0));
    /** Values of the behaviour. */
    private static final Parameter<JsonValue> VALUES_MEMBER = SCHEMA.value("values")
                                                             .description("Values of the behaviour of the type.")
                                                             .optional();

    static
    {
        BOX_SCHEMA.close();
        CELLS_SCHEMA.close();
        SCHEMA.close();
    }

    /**
     * Create an actor type.
     */
    public ActorTypeFile
    {
        boxes = List.copyOf(boxes);
    }

    /**
     * Create an actor type whose pictures have the same box.
     * 
     * @param type The type: the column {@code tactic} of {@code original/enemies.tsv}.
     * @param sheet The key of the sprite sheet file.
     * @param hits The hit points, {@link Actor#CANNOT_BE_HIT} if the actor counts no hit.
     * @param box The box, {@code null} if the actor has none.
     * @param baseLine The distance from the position to the feet, meters, 0 if none.
     * @param values The values of the behaviour, {@code null} if none.
     */
    public ActorTypeFile(int type, ResourceKey sheet, int hits, ActorBox box, double baseLine, JsonValue values)
    {
        this(type, sheet, hits, box, List.of(), baseLine, values);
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
     * Load an actor type file, or its override.
     * 
     * @param resources The resources of the game.
     * @param key The key of the file.
     * @return The actor type.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static ActorTypeFile load(Resources resources, ResourceKey key)
    {
        return read(DataFiles.read(resources, key));
    }

    /**
     * Read the root of an actor type file.
     * 
     * @param root The root of the document.
     * @return The actor type.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static ActorTypeFile read(JsonValue root)
    {
        final Configuration configuration = DataFiles.open(root, FORMAT, VERSION);
        final int type = TYPE_MEMBER.readInt(configuration);
        final ResourceKey sheet = new ResourceKey(SHEET_MEMBER.read(configuration));
        final int hits = HITS_MEMBER.readInt(configuration);
        final ActorBox box;
        if (BOX_MEMBER.isPresent(configuration))
        {
            box = readBox(BOX_MEMBER.read(configuration));
        }
        else
        {
            box = null;
        }
        final List<CellBox> boxes = new ArrayList<>();
        if (BOXES_MEMBER.isPresent(configuration))
        {
            for (final Configuration read : BOXES_MEMBER.read(configuration))
            {
                boxes.add(new CellBox(CELLS_FIRST.readInt(read),
                                      CELLS_LAST.readInt(read),
                                      readBox(CELLS_BOX.read(read))));
            }
        }
        final double baseLine = Scale.toMeters(BASE_LINE.readInt(configuration));
        final JsonValue values = VALUES_MEMBER.isPresent(configuration) ? VALUES_MEMBER.read(configuration) : null;
        configuration.checkAllRead();
        return new ActorTypeFile(type, sheet, hits, box, boxes, baseLine, values);
    }

    /**
     * Read a box.
     * 
     * @param read The box, pixels, y downwards.
     * @return The box, meters, y upwards.
     */
    private static ActorBox readBox(Configuration read)
    {
        return new ActorBox(Scale.toMeters(BOX_X.readInt(read)),
                            -Scale.toMeters(BOX_Y.readInt(read)),
                            Scale.toMeters(BOX_WIDTH.readInt(read)),
                            Scale.toMeters(BOX_HEIGHT.readInt(read)));
    }

    /**
     * Get the box of a picture.
     * 
     * @param cell The cell of the sheet, -1 for none.
     * @return The one of {@link #boxes()} that has the cell, else {@link #box()}.
     */
    public ActorBox getBox(int cell)
    {
        for (int i = 0; i < boxes.size(); i++)
        {
            if (boxes.get(i).has(cell))
            {
                return boxes.get(i).box();
            }
        }
        return box;
    }
}
