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
 * ({@code 1-1.json}, {@code 1-1-hard.json} for its hard level, whose records have other numbers), lists the record
 * numbers of the revive points in that order ({@code records}); the points not listed follow by x, then y, then record;
 * a level without a file is ordered by x, then y, then record.
 *
 * @param records The records listed first, in their order.
 */
public record CheckpointOrder(List<Integer> records)
{
    /** Name of the format of an order file. */
    static final String FORMAT = "lionheart.checkpoint-order";
    /** The order of a stage without a file: by x, then y. */
    public static final CheckpointOrder NONE = new CheckpointOrder(List.of());

    /** Key of the format in a file. */
    private static final String KEY_FORMAT = "format";
    /** Folder of the order files, next to this class. */
    private static final String FOLDER = "checkpoint-order/";
    /** Extension of an order file. */
    private static final String JSON = ".json";
    /** End of the name of the order file of a hard level. */
    private static final String HARD = "-hard";
    /** The order of the points not listed. */
    private static final Comparator<Placement> BY_PLACE = Comparator.comparingInt(Placement::x)
                                                                    .thenComparingInt(Placement::y)
                                                                    .thenComparingInt(Placement::number);

    /**
     * Create an order.
     *
     * @param records The records listed first, in their order.
     * @throws IllegalArgumentException If a record is listed twice.
     */
    public CheckpointOrder
    {
        if (records.stream().distinct().count() != records.size())
        {
            throw new IllegalArgumentException("A record listed twice in " + records);
        }
        records = List.copyOf(records);
    }

    /**
     * Load the order of the normal level of a stage from its file, {@link #NONE} without a file.
     *
     * @param stage The stage.
     * @return The order.
     * @throws UncheckedIOException If the file cannot be read.
     */
    public static CheckpointOrder load(Stage stage)
    {
        return load(stage.getName());
    }

    /**
     * Load the order of the hard level of a stage from its file, {@link #NONE} without a file.
     *
     * @param stage The stage.
     * @return The order.
     * @throws UncheckedIOException If the file cannot be read.
     */
    public static CheckpointOrder loadHard(Stage stage)
    {
        return load(stage.getName() + HARD);
    }

    /**
     * Load an order from its file, {@link #NONE} without a file.
     *
     * @param file The name of the file, without extension.
     * @return The order.
     * @throws UncheckedIOException If the file cannot be read.
     */
    private static CheckpointOrder load(String file)
    {
        final String name = FOLDER + file + JSON;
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
     * Sort the revive points of a level: the listed ones in their order, then the others by x, then y, then record.
     *
     * @param points The revive points, sorted in place.
     * @throws IllegalArgumentException If a listed record is not among them.
     */
    void sort(List<Placement> points)
    {
        final List<Integer> numbers = points.stream().map(point -> Integer.valueOf(point.number())).toList();
        if (!numbers.containsAll(records))
        {
            throw new IllegalArgumentException("A record listed is no revive point: " + records + " in " + numbers);
        }
        points.sort(Comparator.comparingInt(this::rank).thenComparing(BY_PLACE));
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
