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
package com.b3dgs.lionheart.editor.object;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionengine.edit.Operation;
import com.b3dgs.lionengine.edit.OperationGroup;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.core.Scale;

/**
 * The changes of a placement file, each one group of its document: a record added, moved, changed or removed. A record
 * keeps its number, by which the others name it.
 */
final class PlacementEdits
{
    /** Member: the records. */
    static final String OBJECTS = "objects";
    /** Name of the change of a value. */
    private static final String CHANGE = "Change an object";
    /** Member: the place and the size. */
    private static final String AREA = "area";
    /** Member: the record brought along. */
    private static final String ATTACHED = "attached";
    /** Member: the delay. */
    private static final String DELAY = "delay";
    /** Member: the flags. */
    private static final String FLAGS = "flags";
    /** Member: the parameters. */
    private static final String PARAMS = "params";
    /** Name of the source of the values. */
    private static final String SOURCE = "editor";

    /**
     * Get an empty placement file.
     * 
     * @param width The width of the level, tiles.
     * @param height The height of the level, tiles.
     * @return Its bytes.
     */
    static byte[] createFile(int width, int height)
    {
        return new JsonWriter().beginObject()
                               .name("format")
                               .value(PlacementFile.FORMAT)
                               .name("version")
                               .value(PlacementFile.VERSION)
                               .name("camera")
                               .beginObject()
                               .name("x")
                               .value(0.0)
                               .name("y")
                               .value(0.0)
                               .name("width")
                               .value((double) width)
                               .name("height")
                               .value((double) height)
                               .endObject()
                               .name(OBJECTS)
                               .beginArray()
                               .endArray()
                               .endObject()
                               .toBytes();
    }

    /** The records, in the order of the file. */
    private final List<Placed> records;

    /**
     * Create the changes of a placement.
     * 
     * @param records The records, in the order of the file.
     */
    PlacementEdits(List<Placed> records)
    {
        super();
        this.records = records;
    }

    /**
     * Get the number of the next record.
     * 
     * @return The number after the highest one.
     */
    int getNextNumber()
    {
        int last = Placed.NO_RECORD;
        for (final Placed placed : records)
        {
            last = Math.max(last, placed.getRecord());
        }
        return last + 1;
    }

    /**
     * Add an object, with the first values of its type.
     * 
     * @param object The object.
     * @param left The left of its area, tiles.
     * @param bottom The bottom of its area, tiles.
     * @return The change.
     */
    OperationGroup add(StageObject object, double left, double bottom)
    {
        final List<Integer> values = object.kind().parameters().getInitial();
        final Placed placed = new Placed(getNextNumber(),
                                         object.enemy(),
                                         object.kind().type(),
                                         new PlacedArea(left, bottom, object.width(), object.height()),
                                         Placed.NO_RECORD,
                                         0,
                                         0,
                                         values.stream().mapToInt(Integer::intValue).toArray());
        return add(placed, placed.getRecord(), left, bottom);
    }

    /**
     * Add a copy of a record, which brings no other along.
     * 
     * @param placed The record.
     * @param left The left of the copy, tiles.
     * @param bottom The bottom of the copy, tiles.
     * @return The change.
     */
    OperationGroup copy(Placed placed, double left, double bottom)
    {
        return add(placed, getNextNumber(), left, bottom);
    }

    /**
     * Add a record like another one.
     * 
     * @param placed The record.
     * @param number The number of the new one.
     * @param left The left of the new one, tiles.
     * @param bottom The bottom of the new one, tiles.
     * @return The change.
     */
    private static OperationGroup add(Placed placed, int number, double left, double bottom)
    {
        final JsonWriter writer = new JsonWriter().beginObject()
                                                  .name("record")
                                                  .value(number)
                                                  .name("enemy")
                                                  .value(placed.getEnemy())
                                                  .name("type")
                                                  .value(placed.getType())
                                                  .name(AREA)
                                                  .beginArray()
                                                  .value(left)
                                                  .value(bottom)
                                                  .value(placed.getWidth())
                                                  .value(placed.getHeight())
                                                  .endArray()
                                                  .name(ATTACHED)
                                                  .value(Placed.NO_RECORD)
                                                  .name(DELAY)
                                                  .value(toSeconds(placed.getDelay()))
                                                  .name(FLAGS)
                                                  .value(placed.getFlags())
                                                  .name(PARAMS);
        writer.beginArray();
        for (int i = 1; i <= placed.getParamCount(); i++)
        {
            writer.value(placed.getParam(i));
        }
        writer.endArray().endObject();
        return group("Add an object", Operation.add('/' + OBJECTS + "/-", read(writer)));
    }

    /**
     * Remove a record, and what named it.
     * 
     * @param placed The record.
     * @return The change.
     */
    OperationGroup remove(Placed placed)
    {
        final List<Operation> operations = new ArrayList<>();
        for (final Placed other : records)
        {
            if (other.getAttached() == placed.getRecord())
            {
                operations.add(Operation.add(getPath(other, ATTACHED), Placed.NO_RECORD));
            }
        }
        operations.add(Operation.remove('/' + OBJECTS + '/' + getIndex(placed)));
        return new OperationGroup(operations, "Remove an object");
    }

    /**
     * Change the place and the size of a record.
     * 
     * @param placed The record.
     * @param area The left, the bottom, the width and the height, tiles.
     * @return The change.
     */
    OperationGroup setArea(Placed placed, double... area)
    {
        final JsonWriter writer = new JsonWriter().beginArray();
        Arrays.stream(area).forEach(writer::value);
        return group("Move an object", Operation.replace(getPath(placed, AREA), read(writer.endArray())));
    }

    /**
     * Change the parameters of a record.
     * 
     * @param placed The record.
     * @param values The values.
     * @return The change.
     */
    OperationGroup setParameters(Placed placed, List<Integer> values)
    {
        final JsonWriter writer = new JsonWriter().beginArray();
        values.forEach(value -> writer.value(value.intValue()));
        return group(CHANGE, Operation.add(getPath(placed, PARAMS), read(writer.endArray())));
    }

    /**
     * Change the flags of a record.
     * 
     * @param placed The record.
     * @param flags The flags.
     * @return The change.
     */
    OperationGroup setFlags(Placed placed, int flags)
    {
        return group(CHANGE, Operation.add(getPath(placed, FLAGS), flags));
    }

    /**
     * Change the record another one brings along.
     * 
     * @param placed The record.
     * @param number The number of the record it brings, {@link Placed#NO_RECORD} for none.
     * @return The change.
     */
    OperationGroup setAttached(Placed placed, int number)
    {
        return group("Link an object", Operation.add(getPath(placed, ATTACHED), number));
    }

    /**
     * Change the delay of a record.
     * 
     * @param placed The record.
     * @param steps The delay, steps.
     * @return The change.
     */
    OperationGroup setDelay(Placed placed, int steps)
    {
        return group(CHANGE, Operation.add(getPath(placed, DELAY), toSeconds(steps)));
    }

    /**
     * Get the parameters of a record with some of them changed.
     * 
     * @param placed The record.
     * @param number The number of the parameter, from 1.
     * @param value Its value.
     * @return The values, with 0 for those the record does not have before it.
     */
    static List<Integer> with(Placed placed, int number, int value)
    {
        final List<Integer> values = getParameters(placed);
        while (values.size() < number)
        {
            values.add(Integer.valueOf(0));
        }
        values.set(number - 1, Integer.valueOf(value));
        return values;
    }

    /**
     * Get the parameters of a record.
     * 
     * @param placed The record.
     * @return The values.
     */
    static List<Integer> getParameters(Placed placed)
    {
        final List<Integer> values = new ArrayList<>();
        for (int i = 1; i <= placed.getParamCount(); i++)
        {
            values.add(Integer.valueOf(placed.getParam(i)));
        }
        return values;
    }

    /**
     * Get a delay in seconds, written short.
     * 
     * @param steps The steps.
     * @return The seconds.
     */
    private static double toSeconds(int steps)
    {
        return steps / (double) Scale.RATE;
    }

    /**
     * Create a change of one operation.
     * 
     * @param label Its name in the history.
     * @param operation The operation.
     * @return The change.
     */
    private static OperationGroup group(String label, Operation operation)
    {
        return new OperationGroup(List.of(operation), label);
    }

    /**
     * Get a value from its text.
     * 
     * @param writer What wrote the text.
     * @return The value.
     */
    private static JsonValue read(JsonWriter writer)
    {
        return new JsonReader().read(writer.toBytes(), SOURCE);
    }

    /**
     * Get the place of a record in the file.
     * 
     * @param placed The record.
     * @return Its index, from 0.
     * @throws IllegalArgumentException If the placement has no such record.
     */
    private int getIndex(Placed placed)
    {
        for (int i = 0; i < records.size(); i++)
        {
            if (records.get(i).getRecord() == placed.getRecord())
            {
                return i;
            }
        }
        throw new IllegalArgumentException("No record " + placed.getRecord());
    }

    /**
     * Get the pointer of a member of a record.
     * 
     * @param placed The record.
     * @param member The member.
     * @return The pointer.
     */
    private String getPath(Placed placed, String member)
    {
        return '/' + OBJECTS + '/' + getIndex(placed) + '/' + member;
    }
}
