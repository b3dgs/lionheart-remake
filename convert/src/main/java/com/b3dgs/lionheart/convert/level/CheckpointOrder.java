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

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;

/**
 * The order of the checkpoints of a stage (docs/game.md, "Order of the checkpoints"): the order in which the playtest
 * of the stage first touches them. A file written by hand, {@code checkpoint-order/<stage>.json} next to this class
 * ({@code 1-1.json}), lists the record numbers of the revive points in that order ({@code records}); the points not
 * listed follow by x, then y, then record; a stage without a file is ordered by x, then y, then record. The list
 * applies to a level of the stage only if each listed record is a revive point of it: the hard level of its own of a
 * stage (1_1, 2_1, 2_2, 3_1, 3_2) has other records, some numbers the same at other places, and stays by x, then y.
 */
final class CheckpointOrder
{
    /** Name of the format of an order file. */
    static final String FORMAT = "lionheart.checkpoint-order";
    /** The order of a stage without a file: by x, then y. */
    static final CheckpointOrder NONE = new CheckpointOrder(List.of());

    /** Key of the format in a file. */
    private static final String KEY_FORMAT = "format";
    /** Folder of the order files, next to this class. */
    private static final String FOLDER = "checkpoint-order/";
    /** Extension of an order file. */
    private static final String JSON = ".json";
    /** The order of the points not listed. */
    private static final Comparator<Placement> BY_PLACE = Comparator.comparingInt(Placement::x)
                                                                    .thenComparingInt(Placement::y)
                                                                    .thenComparingInt(Placement::number);

    /** The records listed first, in their order. */
    private final List<Integer> records;

    /**
     * Create an order.
     *
     * @param records The records listed first, in their order.
     * @throws IllegalArgumentException If a record is listed twice.
     */
    CheckpointOrder(List<Integer> records)
    {
        super();

        if (records.stream().distinct().count() != records.size())
        {
            throw new IllegalArgumentException("A record listed twice in " + records);
        }
        this.records = List.copyOf(records);
    }

    /**
     * Load the order of a stage from its file, {@link #NONE} without a file.
     *
     * @param stage The stage.
     * @return The order.
     * @throws UncheckedIOException If the file cannot be read.
     */
    static CheckpointOrder load(Stage stage)
    {
        final String name = FOLDER + stage.getName() + JSON;
        try (InputStream input = CheckpointOrder.class.getResourceAsStream(name))
        {
            if (input == null)
            {
                return NONE;
            }
            return read(input.readAllBytes(), name);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Read an order file.
     *
     * @param bytes The bytes of the file.
     * @param source The name of the file, for the errors.
     * @return The order.
     * @throws IllegalArgumentException If the file is not an order file.
     */
    static CheckpointOrder read(byte[] bytes, String source)
    {
        final JsonObject root = new JsonReader().read(bytes, source).asObject();
        if (!root.has(KEY_FORMAT) || !FORMAT.equals(root.get(KEY_FORMAT).asString()))
        {
            throw new IllegalArgumentException("Not a " + FORMAT + ": " + source);
        }
        final JsonArray array = root.get("records").asArray();
        final List<Integer> records = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++)
        {
            records.add(Integer.valueOf(array.get(i).asInt()));
        }
        return new CheckpointOrder(records);
    }

    /**
     * Get the records listed first.
     *
     * @return The records, in their order.
     */
    List<Integer> getRecords()
    {
        return records;
    }

    /**
     * Sort the revive points of a level: the listed ones in their order, then the others by x, then y, then record; all
     * by x, then y, then record if a listed record is not among them (another level of the stage).
     *
     * @param points The revive points, sorted in place.
     */
    void sort(List<Placement> points)
    {
        final List<Integer> numbers = points.stream().map(point -> Integer.valueOf(point.number())).toList();
        if (numbers.containsAll(records))
        {
            points.sort(Comparator.comparingInt(this::rank).thenComparing(BY_PLACE));
        }
        else
        {
            points.sort(BY_PLACE);
        }
    }

    /**
     * Get the rank of a point: its index in the list, after them if not listed.
     *
     * @param point The point.
     * @return The rank.
     */
    private int rank(Placement point)
    {
        final int index = records.indexOf(Integer.valueOf(point.number()));
        return index < 0 ? records.size() : index;
    }
}
