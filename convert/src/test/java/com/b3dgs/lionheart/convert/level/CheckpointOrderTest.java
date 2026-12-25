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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.level.LevelCheckpoint;

/**
 * Test {@link CheckpointOrder}: the records listed first in their order, then the others by x, then y, then record.
 */
final class CheckpointOrderTest
{
    /** Height of the made up map, pixels. */
    private static final double HEIGHT = 1024.0;

    /**
     * Make a revive point.
     *
     * @param number The record.
     * @param x The x, pixels.
     * @param y The y, pixels, down.
     * @return The point.
     */
    private static Placement point(int number, int x, int y)
    {
        return new Placement(number, 15, x, y, x, y, 0, 0, 0, new int[]
        {
            0
        });
    }

    /**
     * Find a stage by its identifier.
     *
     * @param id The identifier, as {@code 1_1}.
     * @return The stage.
     */
    private static Stage stage(String id)
    {
        return Stage.ALL.stream().filter(stage -> id.equals(stage.id())).findFirst().orElseThrow();
    }

    /**
     * Make the checkpoints of the made up points in an order, and get their names by their order.
     *
     * @param order The order.
     * @return The names, by order.
     */
    private static List<String> names(CheckpointOrder order)
    {
        final List<Placement> points = new ArrayList<>(List.of(point(1, 160, 80),
                                                               point(2, 80, 80),
                                                               point(3, 80, 32),
                                                               point(4, 320, 0),
                                                               point(5, 80, 32)));
        final List<LevelCheckpoint> checkpoints = Levels.checkpoints(points, order, HEIGHT);
        for (int i = 0; i < checkpoints.size(); i++)
        {
            assertEquals(i, checkpoints.get(i).order());
        }
        return checkpoints.stream().map(LevelCheckpoint::name).toList();
    }

    /**
     * Test that without a list the points are by x, then y, then record.
     */
    @Test
    void testByPlace()
    {
        assertEquals(List.of("checkpoint-3", "checkpoint-5", "checkpoint-2", "checkpoint-1", "checkpoint-4"),
                     names(CheckpointOrder.NONE));
    }

    /**
     * Test that the listed points come first in their order, then the others by place.
     */
    @Test
    void testListedFirst()
    {
        assertEquals(List.of("checkpoint-4", "checkpoint-1", "checkpoint-3", "checkpoint-5", "checkpoint-2"),
                     names(new CheckpointOrder(List.of(Integer.valueOf(4), Integer.valueOf(1)))));
    }

    /**
     * Test that a list with a record that is no revive point of the level is refused.
     */
    @Test
    void testUnknownRecord()
    {
        final CheckpointOrder order = new CheckpointOrder(List.of(Integer.valueOf(4), Integer.valueOf(99)));

        assertThrows(IllegalArgumentException.class, () -> names(order));
    }

    /**
     * Test that a record listed twice is refused.
     */
    @Test
    void testTwice()
    {
        final List<Integer> twice = List.of(Integer.valueOf(1), Integer.valueOf(1));

        assertThrows(IllegalArgumentException.class, () -> new CheckpointOrder(twice));
    }

    /**
     * Test the reading of an order file.
     */
    @Test
    void testRead()
    {
        final byte[] file = "{\"format\": \"lionheart.checkpoint-order\", \"version\": 1, \"records\": [7, 3]}"
                                                                                                             .getBytes(StandardCharsets.UTF_8);

        assertEquals(List.of(Integer.valueOf(7), Integer.valueOf(3)), CheckpointOrder.read(file, "test").records());

        final byte[] other = "{\"format\": \"other\", \"records\": []}".getBytes(StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> CheckpointOrder.read(other, "other"));
    }

    /**
     * Test that a stage without a file is ordered by place, and that the files of the normal and of the hard level of a
     * stage are found.
     */
    @Test
    void testLoad()
    {
        assertSame(CheckpointOrder.NONE, CheckpointOrder.load(stage("7_1")));
        assertEquals(6, CheckpointOrder.load(stage("1_1")).records().size());
        assertSame(CheckpointOrder.NONE, CheckpointOrder.loadHard(stage("7_1")));
        assertEquals(6, CheckpointOrder.loadHard(stage("1_1")).records().size());
    }
}
