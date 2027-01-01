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
package com.b3dgs.lionheart.editor.scenery;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.editor.Problem;
import com.b3dgs.lionengine.editor.inspector.InspectorModel;
import com.b3dgs.lionengine.editor.inspector.InspectorRow;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * A theme file being edited, its values by path ({@code layers/list/0/place/offset}): a change writes the part of the
 * file that holds the value as one step of the undo, a part the game refuses changes nothing and tells why.
 */
final class ThemeDraft
{
    /** Between the names of a path. */
    private static final String SEPARATOR = "/";

    /** The document. */
    private final InspectorModel model;
    /** The values. */
    private Map<String, Object> root;
    /** The revision of the values. */
    private int revision = -1;
    /** {@code true} while a handle is dragged. */
    private boolean held;
    /** Why the last change was refused, empty if it was not. */
    private String refusal = "";

    /**
     * Create a draft.
     * 
     * @param model The document.
     */
    ThemeDraft(InspectorModel model)
    {
        super();
        this.model = model;
        read();
    }

    /**
     * Read the document again if it changed.
     * 
     * @return {@code true} if it did.
     */
    boolean read()
    {
        final boolean changed = revision != model.getRevision();
        if (changed)
        {
            revision = model.getRevision();
            root = new LinkedHashMap<>();
            for (final InspectorRow row : model.getRows())
            {
                if (row.getValue() != null)
                {
                    root.put(row.getName(), copy(row.getValue()));
                }
            }
        }
        return changed;
    }

    /**
     * Copy a value.
     * 
     * @param value The value.
     * @return A map, a list, a text, a number or a truth value.
     */
    private static Object copy(JsonValue value)
    {
        return switch (value.getKind())
        {
            case OBJECT -> copy(value.asObject());
            case ARRAY -> copy(value.asArray());
            case STRING -> value.asString();
            case BOOLEAN -> Boolean.valueOf(value.asBoolean());
            case LONG, DOUBLE -> copyNumber(value.asDouble());
            default -> throw new IllegalArgumentException("Not a value of a theme: " + value.getPath());
        };
    }

    /**
     * Copy a number.
     * 
     * @param number The number.
     * @return An integer if it is one.
     */
    static Number copyNumber(double number)
    {
        final int whole = (int) Math.rint(number);
        if (Double.compare(whole, number) == 0)
        {
            return Integer.valueOf(whole);
        }
        return Double.valueOf(number);
    }

    /**
     * Copy an object.
     * 
     * @param object The object.
     * @return The map of its members, in order.
     */
    static Map<String, Object> copy(JsonObject object)
    {
        final Map<String, Object> copy = new LinkedHashMap<>();
        for (int i = 0; i < object.size(); i++)
        {
            copy.put(object.getKey(i), copy(object.getValue(i)));
        }
        return copy;
    }

    /**
     * Copy a list.
     * 
     * @param array The list.
     * @return The list of its values.
     */
    private static List<Object> copy(JsonArray array)
    {
        final List<Object> copy = new ArrayList<>();
        for (int i = 0; i < array.size(); i++)
        {
            copy.add(copy(array.get(i)));
        }
        return copy;
    }

    /**
     * Get a value.
     * 
     * @param path Its path.
     * @return The value, {@code null} if the file has none.
     */
    Object get(String path)
    {
        Object value = root;
        for (final String name : path.split(SEPARATOR))
        {
            value = child(value, name);
        }
        return value;
    }

    /**
     * Get a value of a map or a list.
     * 
     * @param parent The map or the list, {@code null} for none.
     * @param name The name of a member, or an index.
     * @return The value, {@code null} if there is none.
     */
    private static Object child(Object parent, String name)
    {
        Object child = null;
        if (parent instanceof final Map<?, ?> map)
        {
            child = map.get(name);
        }
        else if (parent instanceof final List<?> list && Integer.parseInt(name) < list.size())
        {
            child = list.get(Integer.parseInt(name));
        }
        return child;
    }

    /**
     * Get a number.
     * 
     * @param path Its path.
     * @param value The value if the file has none.
     * @return The number.
     */
    double getNumber(String path, double value)
    {
        return get(path) instanceof final Number number ? number.doubleValue() : value;
    }

    /**
     * Get a text.
     * 
     * @param path Its path.
     * @param value The value if the file has none.
     * @return The text.
     */
    String getText(String path, String value)
    {
        return get(path) instanceof final String text ? text : value;
    }

    /**
     * Get a colour.
     * 
     * @param path Its path.
     * @return The colour, {@code 0xRRGGBB}, black if the file has none.
     */
    int getColor(String path)
    {
        return ThemeColor.parse(getText(path, "000"));
    }

    /**
     * Get the number of values of a list.
     * 
     * @param path Its path.
     * @return The number, 0 if the file has no such list.
     */
    int getSize(String path)
    {
        return get(path) instanceof final List<?> list ? list.size() : 0;
    }

    /**
     * Get an object to change, then give to {@link #set(String, Object)}.
     * 
     * @param path Its path.
     * @return A copy of its members, empty if the file has none.
     */
    Map<String, Object> getObject(String path)
    {
        final Map<String, Object> copy = new LinkedHashMap<>();
        if (get(path) instanceof final Map<?, ?> map)
        {
            map.forEach((name, value) -> copy.put((String) name, value));
        }
        return copy;
    }

    /**
     * Get a list to change, then give to {@link #set(String, Object)}.
     * 
     * @param path Its path.
     * @return A copy of it, empty if the file has none.
     */
    List<Object> getList(String path)
    {
        return get(path) instanceof final List<?> list ? new ArrayList<>(list) : new ArrayList<>();
    }

    /**
     * Change a value. The objects that hold it are created.
     * 
     * @param path Its path.
     * @param value The value: a map, a list, a text, a number or a truth value, {@code null} to remove it.
     * @return {@code true} if the value changed, {@code false} if it is refused.
     */
    boolean set(String path, Object value)
    {
        final int end = path.indexOf(SEPARATOR);
        final String part = end < 0 ? path : path.substring(0, end);
        final Object written = end < 0 ? value : with(root.get(part), path.substring(end + 1), value);
        try
        {
            post(part, written);
            refusal = "";
        }
        catch (final DefinitionException | IllegalArgumentException exception)
        {
            refusal = Problem.describe(exception);
        }
        return refusal.isEmpty();
    }

    /**
     * Write a part of the file.
     * 
     * @param part Its name.
     * @param value The value, {@code null} to remove it.
     */
    private void post(String part, Object value)
    {
        final InspectorRow row = model.getRows()
                                      .stream()
                                      .filter(one -> part.equals(one.getName()))
                                      .findFirst()
                                      .orElseThrow(() -> new IllegalArgumentException("No part " + part));
        if (value == null)
        {
            if (row.canReset())
            {
                model.reset(row);
            }
        }
        else if (!value.equals(root.get(part)))
        {
            final Object json = value instanceof Number ? value : toJson(value, part);
            if (held)
            {
                model.drag(row, json);
            }
            else
            {
                model.change(row, json);
            }
        }
        read();
    }

    /**
     * Get a value with a value inside changed.
     * 
     * @param parent The value, {@code null} for none.
     * @param path The path inside it.
     * @param value The new value, {@code null} to remove it.
     * @return A copy changed.
     */
    private static Object with(Object parent, String path, Object value)
    {
        final int end = path.indexOf(SEPARATOR);
        final String name = end < 0 ? path : path.substring(0, end);
        final Object written = end < 0 ? value : with(child(parent, name), path.substring(end + 1), value);
        if (parent instanceof final List<?> list)
        {
            final List<Object> copy = new ArrayList<>(list);
            final int index = Integer.parseInt(name);
            if (written == null)
            {
                copy.remove(index);
            }
            else if (index < copy.size())
            {
                copy.set(index, written);
            }
            else
            {
                copy.add(written);
            }
            return copy;
        }
        final Map<String, Object> copy = new LinkedHashMap<>();
        if (parent instanceof final Map<?, ?> map)
        {
            map.forEach((key, member) -> copy.put((String) key, member));
        }
        if (written == null)
        {
            copy.remove(name);
        }
        else
        {
            copy.put(name, written);
        }
        return copy;
    }

    /**
     * Get the value of a document.
     * 
     * @param value The value.
     * @param name What it is, for a refusal.
     * @return The value.
     */
    private static JsonValue toJson(Object value, String name)
    {
        final JsonWriter writer = new JsonWriter();
        write(writer, value);
        return new JsonReader().read(writer.toBytes(), name);
    }

    /**
     * Write a map.
     * 
     * @param writer The writer.
     * @param map The map, by name.
     */
    private static void writeObject(JsonWriter writer, Map<?, ?> map)
    {
        writer.beginObject();
        map.forEach((name, member) ->
        {
            writer.name((String) name);
            write(writer, member);
        });
        writer.endObject();
    }

    /**
     * Write a value.
     * 
     * @param writer The writer.
     * @param value The value.
     */
    private static void write(JsonWriter writer, Object value)
    {
        switch (value)
        {
            case final Map<?, ?> map -> writeObject(writer, map);
            case final List<?> list ->
            {
                writer.beginArray();
                list.forEach(one -> write(writer, one));
                writer.endArray();
            }
            case final Integer number -> writer.value(number.longValue());
            case final Number number -> writer.value(number.doubleValue());
            case final Boolean truth -> writer.value(truth.booleanValue());
            default -> writer.value(value.toString());
        }
    }

    /**
     * Get the whole file as it is now.
     * 
     * @param format The name of its format.
     * @param version The version of its format.
     * @return The bytes of the file.
     */
    byte[] toBytes(String format, int version)
    {
        final Map<String, Object> file = new LinkedHashMap<>();
        file.put("format", format);
        file.put("version", Integer.valueOf(version));
        file.putAll(root);
        final JsonWriter writer = new JsonWriter();
        write(writer, file);
        return writer.toBytes();
    }

    /**
     * Start or end a change that follows the mouse: one step of the undo.
     * 
     * @param hold {@code true} at its start.
     */
    void hold(boolean hold)
    {
        if (held && !hold)
        {
            model.endGesture();
        }
        held = hold;
    }

    /**
     * Get why the last change was refused.
     * 
     * @return The reason, empty if it was not.
     */
    String getRefusal()
    {
        return refusal;
    }
}
