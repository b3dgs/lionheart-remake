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
package com.b3dgs.lionheart.editor.ground;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.editor.ToolBench;

/**
 * Test the ground brush: {@link GroundBrush} on empty maps with the tiles of the worlds, and {@link GroundTool} on a
 * level of the game, without a window.
 */
final class GroundToolTest
{
    /** The level. */
    private static final String LEVEL = "worlds/world-1/levels/1-1/level.json";
    /** The size of an empty map. */
    private static final int SIZE = 40;
    /** The columns of a side, which can lean as a cliff does. */
    private static final int SIDE = 2;
    /** The height of a line, half tiles. */
    private static final int LOW = 30;
    /** The height of a higher line. */
    private static final int HIGH = 38;

    /** The tab. */
    private static ToolBench bench;
    /** The grounds learned. */
    private static GroundLibrary library;

    /**
     * Open the level.
     * 
     * @throws IOException If it cannot be read.
     */
    @BeforeAll
    static void open() throws IOException
    {
        bench = new ToolBench(ToolBench.DATA, LEVEL);
        library = new GroundLibrary();
    }

    /**
     * Learn the grounds of a level.
     * 
     * @param level The key of the level.
     * @return The grounds.
     * @throws IOException If a map cannot be read.
     */
    private static GroundSet learn(String level) throws IOException
    {
        final ResourceKey tileset = new ToolBench(ToolBench.DATA, level).getLevel()
                                                                        .layers()
                                                                        .stream()
                                                                        .filter(TileLayer.class::isInstance)
                                                                        .map(layer -> ((TileLayer) layer).tileset())
                                                                        .findFirst()
                                                                        .orElseThrow();
        return library.learn(GroundLibrary.getSources(bench.getWorkspace()), tileset);
    }

    /**
     * Get the surface of a map from a column to another one.
     * 
     * @param set The grounds.
     * @param map The map.
     * @param from The first column.
     * @param to The column after the last one.
     * @param start The height of the first side, half tiles.
     * @return The height of each side, half tiles: one more than the columns; fails where a column does not join the
     *         next one.
     */
    private static int[] read(GroundSet set, GroundMap map, int from, int to, int start)
    {
        final List<GroundScan.Found> found = new GroundScan(set.pairs(), map).getFound();
        final int[] heights = new int[to - from + 1];
        heights[0] = start;
        for (int i = from; i < to; i++)
        {
            final int x = i;
            final List<GroundScan.Found> here = found.stream().filter(one -> one.x() == x).toList();
            final int left = heights[x - from];
            final GroundScan.Found next = here.stream().filter(one -> one.left() == left).findFirst().orElse(null);
            assertNotNull(next, () -> "Joined at " + x + ": " + left + " in " + here);
            heights[x - from + 1] = next.right();
        }
        return heights;
    }

    /**
     * Draw on a map.
     * 
     * @param set The grounds.
     * @param map The map.
     * @param stroke The line.
     * @param filled {@code true} to fill it.
     * @return The map with the line.
     */
    private static GroundMap draw(GroundSet set, GroundMap map, GroundStroke stroke, boolean filled)
    {
        return new GroundBrush(set.pairs(), set.walls(), map).draw(set.examples().get(0).style(),
                                                                   stroke,
                                                                   new GroundOptions(filled, false, 1L));
    }

    /**
     * Test a flat line, a slope linked to its end, another line linked to the top, in each world that has slopes: the
     * surface goes from one to another without a hole nor a step.
     * 
     * @param level The level.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        LEVEL, "worlds/world-3/levels/3-1/level.json"
    })
    void testLineSlopeLink(String level) throws IOException
    {
        final GroundSet set = learn(level);
        final GroundMap empty = new GroundMap(SIZE, SIZE, set.pairs().getOutside());

        final GroundMap flat = draw(set, empty, new GroundStroke(4, LOW, 12, LOW), false);
        assertArrayEquals(IntStream.generate(() -> LOW).limit(9).toArray(), read(set, flat, 4, 12, LOW));
        assertEquals(0, GroundChange.of(set.pairs(), empty, flat).unseen(), "Only joins of the original");

        final GroundMap slope = draw(set, flat, new GroundStroke(12, LOW, 24, HIGH), false);
        final GroundMap all = draw(set, slope, new GroundStroke(24, HIGH, 34, HIGH), false);
        final int[] heights = read(set, all, 4, 34, LOW);
        assertEquals(LOW, heights[0]);
        assertEquals(HIGH, heights[heights.length - 1]);
        for (int i = 1; i < heights.length; i++)
        {
            assertTrue(heights[i] >= heights[i - 1], "Never down on the way up");
        }
    }

    /**
     * Test that a filled line holds ground down to the bottom of the map, without a hole.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testFill() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundMap empty = new GroundMap(SIZE, SIZE, set.pairs().getOutside());

        final GroundMap filled = draw(set, empty, new GroundStroke(4, LOW, 20, LOW), true);

        for (int x = 4 + SIDE; x < 20 - SIDE; x++)
        {
            for (int y = 0; y < LOW / 2; y++)
            {
                assertNotEquals(set.pairs().getOutside(), filled.get(x, y), "Hole at " + x + ", " + y);
            }
        }
        for (int y = 0; y < SIZE; y++)
        {
            assertEquals(set.pairs().getOutside(), filled.get(1, y));
            assertEquals(set.pairs().getOutside(), filled.get(SIZE - 1, y));
        }
    }

    /**
     * Test that a line drawn across trunks, too steep to be walked, covers them without cutting them.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testTrunk() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundMap map = new GroundMap(getMap(), set.pairs().getTiles().getNone());
        final List<GroundScan.Found> trunks = new GroundScan(set.pairs(), map).getFound()
                                                                              .stream()
                                                                              .filter(GroundToolTest::isTrunk)
                                                                              .toList();
        assertFalse(trunks.isEmpty());
        for (final GroundScan.Found crossed : trunks)
        {
            final int height = Math.max(crossed.left(), crossed.right()) + 2;
            final GroundMap drawn = draw(set,
                                         map,
                                         new GroundStroke(crossed.x() - 2, height, crossed.x() + 3, height),
                                         false);
            for (final GroundScan.Found trunk : trunks)
            {
                assertTrue(set.pairs().isBody(drawn.get(trunk.x(), trunk.y())), () -> trunk + " cut at " + crossed);
            }
        }
    }

    /**
     * Tell whether a surface is the one of a trunk.
     * 
     * @param found The surface.
     * @return {@code true} if it is.
     */
    private static boolean isTrunk(GroundScan.Found found)
    {
        return Math.abs(found.left() - found.right()) > 2;
    }

    /**
     * Test that erasing the middle of a line leaves its two ends and that erasing all of it leaves nothing.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testErase() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundStyle style = set.examples().get(0).style();
        final GroundMap empty = new GroundMap(SIZE, SIZE, set.pairs().getOutside());
        final GroundMap line = draw(set, empty, new GroundStroke(4, LOW, 30, LOW), false);

        final GroundBrush brush = new GroundBrush(set.pairs(), set.walls(), line);
        final GroundMap cut = brush.erase(style, new GroundStroke(14, LOW, 20, LOW), 1L);
        final GroundMap none = brush.erase(style, new GroundStroke(2, LOW, 32, LOW), 1L);

        read(set, cut, 4, 14, LOW);
        read(set, cut, 20, 30, LOW);
        for (int x = 15; x < 19; x++)
        {
            assertEquals(set.pairs().getOutside(), cut.get(x, LOW / 2 - 1));
        }
        assertTrue(GroundChange.of(set.pairs(), empty, none).isEmpty());
    }

    /**
     * Test that every world that has grounds draws a line with each of its styles.
     * 
     * @param level The level.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "worlds/world-2/levels/2-1/level.json", "worlds/world-4/levels/4-1/level.json",
        "worlds/world-7/levels/7-1/level.json", "worlds/world-8/levels/8-1/level.json",
        "worlds/desert/levels/d-1/level.json", "worlds/underworld/levels/u-1/level.json"
    })
    void testStyles(String level) throws IOException
    {
        final GroundSet set = learn(level);
        assertFalse(set.examples().isEmpty());
        final GroundMap empty = new GroundMap(SIZE, SIZE, set.pairs().getOutside());
        for (final GroundSet.Example example : set.examples())
        {
            final GroundMap drawn = new GroundBrush(set.pairs(), set.walls(), empty).draw(example.style(),
                                                                                          new GroundStroke(5,
                                                                                                           LOW,
                                                                                                           25,
                                                                                                           LOW),
                                                                                          new GroundOptions(false,
                                                                                                            true,
                                                                                                            1L));
            assertFalse(GroundChange.of(set.pairs(), empty, drawn).isEmpty());
        }
    }

    /**
     * Test the tool with the mouse: a line, another look, the eraser, then back to the map of the game.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testMouse() throws IOException
    {
        learn(LEVEL);
        final GroundTool tool = new GroundTool(bench, library);
        bench.show(tool);
        final TileLayer before = getMap();

        bench.drag(false, 30.0, 45.0, 36.0, 45.0, 44.0, 45.2);
        assertEquals(1, bench.getChanges(), bench.getMessage());
        assertNotEquals(before, getMap());

        tool.redraw();
        assertTrue(bench.getChanges() >= 1);

        tool.getControls().setErasing(true);
        bench.drag(false, 28.0, 45.0, 46.0, 45.0);
        tool.getControls().setErasing(false);
        tool.press(new com.b3dgs.lionengine.editor.swing.GameToolPress(3.0, 45.0, 0.1, 1, false));
        tool.cancel();
        while (bench.getChanges() > 0)
        {
            bench.undo();
        }
        assertEquals(before, getMap());
    }

    /**
     * Get the ground of the level.
     * 
     * @return The layer.
     */
    private static TileLayer getMap()
    {
        return bench.getLevel()
                    .layers()
                    .stream()
                    .filter(TileLayer.class::isInstance)
                    .map(TileLayer.class::cast)
                    .findFirst()
                    .orElseThrow();
    }
}
