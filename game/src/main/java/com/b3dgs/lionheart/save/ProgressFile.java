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
package com.b3dgs.lionheart.save;

import java.util.List;
import java.util.function.UnaryOperator;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The file of the progress of a story in a difficulty, {@code saves/<story>-<difficulty>.json} in the user data
 * folder: strict JSON of the format {@value #FORMAT}, every member required but {@code returned}, {@code false} by
 * default.
 * 
 * <pre>
 * {"format": "lionheart.save", "version": 1, "stage": "two", "checkpoint": -1, "hearts": 4, "maxHearts": 4,
 *  "tries": 3, "continues": 6, "crystals": 12, "sword": 1, "points": 2500, "amulet": false,
 *  "returned": false}
 * </pre>
 */
public final class ProgressFile
{
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + "save";
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** The steps from each older version to the next ({@link Migrations}): none yet. */
    public static final List<UnaryOperator<JsonObject>> MIGRATIONS = List.of();

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Stage reached. */
    private static final Parameter<String> STAGE = SCHEMA.text("stage")
                                                         .description("Id of the stage reached in its story.")
                                                         .minLength(1)
                                                         .required();
    /** Farthest checkpoint. */
    private static final Parameter<Integer> CHECKPOINT = SCHEMA.integer("checkpoint")
                                                               .description("Farthest checkpoint, -1 for none (P3).")
                                                               .min(Integer.valueOf(Progress.NO_CHECKPOINT))
                                                               .required();
    /** Hearts. */
    private static final Parameter<Integer> HEARTS = SCHEMA.integer("hearts")
                                                           .description("Hearts of the hero.")
                                                           .min(Integer.valueOf(0))
                                                           .required();
    /** Most hearts. */
    private static final Parameter<Integer> MAX_HEARTS = SCHEMA.integer("maxHearts")
                                                               .description("Most hearts of the hero.")
                                                               .min(Integer.valueOf(1))
                                                               .required();
    /** Tries. */
    private static final Parameter<Integer> TRIES = SCHEMA.integer("tries")
                                                          .description("Tries left.")
                                                          .min(Integer.valueOf(0))
                                                          .required();
    /** Continues. */
    private static final Parameter<Integer> CONTINUES = SCHEMA.integer("continues")
                                                              .description("Continues left.")
                                                              .min(Integer.valueOf(0))
                                                              .required();
    /** Crystals. */
    private static final Parameter<Integer> CRYSTALS = SCHEMA.integer("crystals")
                                                             .description("Crystals.")
                                                             .min(Integer.valueOf(0))
                                                             .required();
    /** Sword level. */
    private static final Parameter<Integer> SWORD = SCHEMA.integer("sword")
                                                          .description("Sword level, from 1.")
                                                          .min(Integer.valueOf(1))
                                                          .required();
    /** Points. */
    private static final Parameter<Long> POINTS = SCHEMA.longInteger("points")
                                                        .description("Points.")
                                                        .min(Long.valueOf(0L))
                                                        .required();
    /** Amulet. */
    private static final Parameter<Boolean> AMULET = SCHEMA.bool("amulet")
                                                           .description("The hero has the amulet.")
                                                           .required();
    /** Way back of a secret stage. */
    private static final Parameter<Boolean> RETURNED = SCHEMA.bool("returned")
                                                             .description("The stage was entered by the way back of "
                                                                          + "a secret stage.")
                                                             .defaultValue(Boolean.FALSE);
    /** What the players after the first one keep: absent for a game of one player. */
    private static final Parameter<List<Configuration>> OTHERS = SCHEMA.object("others", OtherPlayers.SCHEMA)
                                                                       .description("What each player after the "
                                                                                    + "first one keeps, in a co-op.")
                                                                       .list()
                                                                       .optional();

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
     * Decode the bytes of the file, as the save store reads them.
     * 
     * @param key The key of the file.
     * @param data The bytes of the file.
     * @return The progress.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static Progress decode(ResourceKey key, byte[] data)
    {
        return read(new JsonReader().read(data, key.path()));
    }

    /**
     * Read the root of the file, an older version brought to the current one.
     * 
     * @param root The root of the document.
     * @return The progress.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static Progress read(JsonValue root)
    {
        final JsonObject object = root.asObject();
        final int version = new Configuration(object).checkFormat(FORMAT, VERSION);
        final Configuration configuration = DataFiles.open(Migrations.upgrade(object, version, MIGRATIONS),
                                                           FORMAT,
                                                           VERSION);
        final Progress progress = new Progress(STAGE.read(configuration),
                                               CHECKPOINT.readInt(configuration),
                                               HEARTS.readInt(configuration),
                                               MAX_HEARTS.readInt(configuration),
                                               TRIES.readInt(configuration),
                                               CONTINUES.readInt(configuration),
                                               CRYSTALS.readInt(configuration),
                                               SWORD.readInt(configuration),
                                               POINTS.readLong(configuration),
                                               AMULET.readBoolean(configuration),
                                               RETURNED.readBoolean(configuration),
                                               OTHERS.isPresent(configuration)
                                               ? OtherPlayers.read(OTHERS.read(configuration))
                                               : List.of());
        configuration.checkAllRead();
        return progress;
    }

    /**
     * Write the progress as the bytes of the file.
     * 
     * @param progress The progress.
     * @return The bytes of the file.
     */
    public static byte[] write(Progress progress)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(Configuration.FORMAT).value(FORMAT);
        writer.name(Configuration.VERSION).value(VERSION);
        writer.name(STAGE.getName()).value(progress.stage());
        writer.name(CHECKPOINT.getName()).value(progress.checkpoint());
        writer.name(HEARTS.getName()).value(progress.hearts());
        writer.name(MAX_HEARTS.getName()).value(progress.maxHearts());
        writer.name(TRIES.getName()).value(progress.tries());
        writer.name(CONTINUES.getName()).value(progress.continues());
        writer.name(CRYSTALS.getName()).value(progress.crystals());
        writer.name(SWORD.getName()).value(progress.sword());
        writer.name(POINTS.getName()).value(progress.points());
        writer.name(AMULET.getName()).value(progress.amulet());
        writer.name(RETURNED.getName()).value(progress.returned());
        if (!progress.others().isEmpty())
        {
            writer.name(OTHERS.getName());
            OtherPlayers.write(writer, progress.others());
        }
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Private constructor.
     */
    private ProgressFile()
    {
        throw new UnsupportedOperationException();
    }
}
