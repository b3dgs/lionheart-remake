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
package com.b3dgs.lionheart.convert.level;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;

/**
 * The differences of a hard level to the normal one, as a JSON Patch (RFC 6902, the operations {@code add},
 * {@code remove} and {@code replace}) of the level file and of its placement file, in a file of the format
 * {@value #FORMAT}.
 * 
 * <p>
 * Objects are compared by name, arrays of the same size by index, so that a changed row of tiles is one operation;
 * an array of another size is replaced as a whole.
 */
public final class Differences
{
    /** Name of the format of a differences file. */
    public static final String FORMAT = "lionheart.differences";
    /** Version of the format. */
    public static final int VERSION = 1;

    /** Reader of the documents. */
    private static final JsonReader READER = new JsonReader(8 * 1024 * 1024, JsonReader.DEFAULT_MAX_DEPTH,
                                                            JsonReader.DEFAULT_MAX_STRING_LENGTH);

    /** Separator of the steps of a path. */
    private static final String SLASH = "/";
    /** The operations found, as documents. */
    private final List<byte[]> operations = new ArrayList<>();

    /**
     * Compare two documents.
     * 
     * @param normal The normal document.
     * @param hard The hard document.
     * @return The operations that make the hard document from the normal one, as documents of an array element.
     */
    public static List<byte[]> compare(byte[] normal, byte[] hard)
    {
        final Differences differences = new Differences();
        differences.compare("", READER.read(normal, "normal"), READER.read(hard, "hard"));
        return differences.operations;
    }

    /**
     * Write a differences file.
     * 
     * @param level The operations on the level file.
     * @param placement The operations on the placement file.
     * @return The bytes of the file.
     */
    public static byte[] write(List<byte[]> level, List<byte[]> placement)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value(FORMAT);
        writer.name("version").value(VERSION);
        writer.name("level").beginArray();
        copy(writer, level);
        writer.endArray();
        writer.name("placement").beginArray();
        copy(writer, placement);
        writer.endArray();
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Write the operations again in a document.
     * 
     * @param writer The writer, in an array.
     * @param list The operations.
     */
    private static void copy(JsonWriter writer, List<byte[]> list)
    {
        for (final byte[] operation : list)
        {
            put(writer, READER.read(operation, "operation"));
        }
    }

    /**
     * Compare two values at a path.
     * 
     * @param path The path in the document, a JSON Pointer.
     * @param normal The normal value.
     * @param hard The hard value.
     */
    private void compare(String path, JsonValue normal, JsonValue hard)
    {
        if (normal.getKind() == JsonValue.Kind.OBJECT && hard.getKind() == JsonValue.Kind.OBJECT)
        {
            compareObjects(path, normal.asObject(), hard.asObject());
        }
        else if (normal.getKind() == JsonValue.Kind.ARRAY && hard.getKind() == JsonValue.Kind.ARRAY
                 && normal.asArray().size() == hard.asArray().size())
        {
            compareArrays(path, normal.asArray(), hard.asArray());
        }
        else if (!same(normal, hard))
        {
            operation("replace", path, hard);
        }
    }

    /**
     * Compare two objects at a path.
     * 
     * @param path The path in the document, a JSON Pointer.
     * @param a The normal object.
     * @param b The hard object.
     */
    private void compareObjects(String path, JsonObject a, JsonObject b)
    {
        for (int i = 0; i < a.size(); i++)
        {
            final String key = a.getKey(i);
            if (b.has(key))
            {
                compare(path + SLASH + escape(key), a.getValue(i), b.get(key));
            }
            else
            {
                operation("remove", path + SLASH + escape(key), null);
            }
        }
        for (int i = 0; i < b.size(); i++)
        {
            if (!a.has(b.getKey(i)))
            {
                operation("add", path + SLASH + escape(b.getKey(i)), b.getValue(i));
            }
        }
    }

    /**
     * Compare two arrays of the same size at a path.
     * 
     * @param path The path in the document, a JSON Pointer.
     * @param a The normal array.
     * @param b The hard array.
     */
    private void compareArrays(String path, JsonArray a, JsonArray b)
    {
        for (int i = 0; i < a.size(); i++)
        {
            compare(path + SLASH + i, a.get(i), b.get(i));
        }
    }

    /**
     * Check if two values are the same.
     * 
     * @param a The first value.
     * @param b The second value.
     * @return {@code true} if they write the same bytes.
     */
    private static boolean same(JsonValue a, JsonValue b)
    {
        final JsonWriter first = new JsonWriter();
        put(first, a);
        final JsonWriter second = new JsonWriter();
        put(second, b);
        return java.util.Arrays.equals(first.toBytes(), second.toBytes());
    }

    /**
     * Add an operation.
     * 
     * @param name The name of the operation.
     * @param path The path.
     * @param value The value, {@code null} for none.
     */
    private void operation(String name, String path, JsonValue value)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("op").value(name);
        writer.name("path").value(path);
        if (value != null)
        {
            put(writer.name("value"), value);
        }
        writer.endObject();
        operations.add(writer.toBytes());
    }

    /**
     * Escape a name for a JSON Pointer.
     * 
     * @param name The name.
     * @return The name with {@code ~} and {@code /} escaped.
     */
    private static String escape(String name)
    {
        return name.replace("~", "~0").replace(SLASH, "~1");
    }

    /**
     * Write a value.
     * 
     * @param writer The writer.
     * @param value The value.
     */
    private static void put(JsonWriter writer, JsonValue value)
    {
        switch (value.getKind())
        {
            case OBJECT:
                putObject(writer, value.asObject());
                break;
            case ARRAY:
                putArray(writer, value.asArray());
                break;
            case STRING:
                writer.value(value.asString());
                break;
            case LONG:
                writer.value(value.asLong());
                break;
            case DOUBLE:
                writer.value(value.asDouble());
                break;
            case BOOLEAN:
                writer.value(value.asBoolean());
                break;
            default:
                writer.nullValue();
                break;
        }
    }

    /**
     * Write an object.
     * 
     * @param writer The writer.
     * @param object The object.
     */
    private static void putObject(JsonWriter writer, JsonObject object)
    {
        writer.beginObject();
        for (int i = 0; i < object.size(); i++)
        {
            put(writer.name(object.getKey(i)), object.getValue(i));
        }
        writer.endObject();
    }

    /**
     * Write an array.
     * 
     * @param writer The writer.
     * @param array The array.
     */
    private static void putArray(JsonWriter writer, JsonArray array)
    {
        writer.beginArray();
        for (int i = 0; i < array.size(); i++)
        {
            put(writer, array.get(i));
        }
        writer.endArray();
    }

    /**
     * Private constructor, use {@link #compare(byte[], byte[])}.
     */
    private Differences()
    {
        super();
    }
}
