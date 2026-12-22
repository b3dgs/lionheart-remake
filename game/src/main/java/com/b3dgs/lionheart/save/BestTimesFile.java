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
 * The file of the best times, {@code times.json} in the user data folder: strict JSON of the format {@value #FORMAT}.
 * A stage found twice in the same story set and difficulty has its shortest time.
 * 
 * <pre>
 * {"format": "lionheart.times", "version": 1, "times": [
 *   {"story": "custom", "stage": "dusk", "difficulty": "normal", "steps": 642}]}
 * </pre>
 */
public final class BestTimesFile
{
    /** Name of the member of the times, and of the format after its prefix. */
    private static final String MEMBER = "times";
    /** Name of the format. */
    public static final String FORMAT = DataFiles.PREFIX + MEMBER;
    /** Newest version of the format. */
    public static final int VERSION = 1;
    /** The steps from each older version to the next ({@link Migrations}): none yet. */
    public static final List<UnaryOperator<JsonObject>> MIGRATIONS = List.of();

    /** Members of the root. */
    private static final Schema SCHEMA = new Schema();
    /** Times. */
    private static final Parameter<List<Configuration>> TIMES = SCHEMA.object(MEMBER, BestTime.getSchema())
                                                                      .description("Best time of each stage ended.")
                                                                      .list()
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
     * Decode the bytes of the file, as the save store reads them.
     * 
     * @param key The key of the file.
     * @param data The bytes of the file.
     * @return The times.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused, with its name and the field.
     */
    public static BestTimes decode(ResourceKey key, byte[] data)
    {
        return read(new JsonReader().read(data, key.path()));
    }

    /**
     * Read the root of the file, an older version brought to the current one.
     * 
     * @param root The root of the document.
     * @return The times.
     * @throws com.b3dgs.lionengine.DefinitionException If the document is refused, with its source and the field.
     */
    public static BestTimes read(JsonValue root)
    {
        final JsonObject object = root.asObject();
        final int version = new Configuration(object).checkFormat(FORMAT, VERSION);
        final Configuration configuration = DataFiles.open(Migrations.upgrade(object, version, MIGRATIONS),
                                                           FORMAT,
                                                           VERSION);
        BestTimes times = BestTimes.NONE;
        for (final Configuration time : TIMES.read(configuration))
        {
            times = times.with(BestTime.read(time));
        }
        configuration.checkAllRead();
        return times;
    }

    /**
     * Write the times as the bytes of the file.
     * 
     * @param times The times.
     * @return The bytes of the file.
     */
    public static byte[] write(BestTimes times)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(Configuration.FORMAT).value(FORMAT);
        writer.name(Configuration.VERSION).value(VERSION);
        writer.name(TIMES.getName()).beginArray();
        for (final BestTime time : times.times())
        {
            time.write(writer);
        }
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Private constructor.
     */
    private BestTimesFile()
    {
        throw new UnsupportedOperationException();
    }
}
