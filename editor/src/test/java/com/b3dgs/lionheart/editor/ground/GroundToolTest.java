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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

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
    /** The first column of a slope. */
    private static final int LEFT = 14;
    /** The columns of a slope. */
    private static final int LENGTH = 8;

    /** The joins never seen in the maps a slope between two floors has at most. */
    private static final int UNSEEN = 70;
    /** The slopes of the main ground of the first world: two columns for a tile, and the slide. */
    private static final List<Integer> SLOPES = List.of(-4, -1, 1, 4);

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
     * Draw on a map with a style, solid if the style is.
     * 
     * @param set The grounds.
     * @param example The style.
     * @param map The map.
     * @param stroke The line.
     * @return The map with the line.
     */
    private static GroundMap draw(GroundSet set, GroundSet.Example example, GroundMap map, GroundStroke stroke)
    {
        final GroundStyle style = example.style();
        return new GroundBrush(set.pairs(), set.walls(), map).draw(style,
                                                                   stroke,
                                                                   new GroundOptions(style.isFilled(), false, 1L));
    }

    /**
     * Test each slope of each style between two floors, in each world that has slopes: the surface goes from one to
     * another without a hole nor a step, and the slope is the same from an end to the other.
     * 
     * @param level The level.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        LEVEL, "worlds/world-3/levels/3-1/level.json", "worlds/world-4/levels/4-1/level.json",
        "worlds/world-5/levels/5-e/level.json", "worlds/world-8/levels/8-1/level.json",
        "worlds/desert/levels/d-1/level.json", "worlds/underworld/levels/u-1/level.json"
    })
    void testSlopes(String level) throws IOException
    {
        final GroundSet set = learn(level);
        for (final GroundSet.Example example : set.examples())
        {
            for (final Integer slope : example.style().getSlopes())
            {
                final int half = example.style().isEnd(slope.intValue(), LOW) ? 0 : 1;
                final int low = half + (slope.intValue() > 0 ? LOW : LOW - LENGTH * slope.intValue());
                final int high = low + LENGTH * slope.intValue();
                final int top = LEFT + LENGTH;
                final boolean joined = example.style().isFollowed(0, slope.intValue())
                                       && example.style().isFollowed(slope.intValue(), 0);
                GroundMap map = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
                if (joined)
                {
                    map = draw(set, example, map, new GroundStroke(2, low, LEFT, low));
                    map = draw(set, example, map, new GroundStroke(top, high, SIZE - 2, high));
                }
                map = draw(set, example, map, new GroundStroke(LEFT, low, top, high));
                final int first = joined ? 2 : LEFT;
                final int last = joined ? SIZE - 2 : top;
                final int[] heights = read(set, map, first, last, low);
                for (int x = first; x < last; x++)
                {
                    final int wanted = x < LEFT || x >= top ? 0 : slope.intValue();
                    assertEquals(wanted,
                                 heights[x + 1 - first] - heights[x - first],
                                 level + " slope " + slope + " at " + x);
                }
                final GroundMap empty = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
                final int unseen = GroundChange.of(set.pairs(), empty, map).unseen();
                assertTrue(unseen <= UNSEEN, level + " slope " + slope + ": " + unseen + " joins never seen");
            }
        }
    }

    /**
     * Test that the line follows the pointer to the nearest slope of the ground, and that there is none between two
     * slopes: nothing goes straight up, nor between the gentle slope and the slide.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testTrail() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundStyle style = set.examples().get(0).style();
        final GroundMap empty = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
        final GroundTrail trail = new GroundTrail(style, new GroundBrush(set.pairs(), set.walls(), empty), empty);

        assertEquals(SLOPES, List.copyOf(style.getSlopes()));
        assertEquals(0, trail.find(LEFT, LOW, LEFT + 0.3, 15.2).width());
        assertEquals(new GroundStroke(LEFT, LOW, LEFT + LENGTH, LOW),
                     trail.find(LEFT, LOW, LEFT + LENGTH, LOW / 2.0 + 0.4));
        for (final Integer slope : SLOPES)
        {
            final int height = LOW + LENGTH * slope.intValue();
            assertEquals(slope.intValue(), trail.find(LEFT, LOW, LEFT + LENGTH, height / 2.0 + 0.3).slope());
            assertEquals(-slope.intValue(), trail.find(LEFT, LOW, LEFT - LENGTH, height / 2.0 + 0.3).slope());
        }
        assertNull(trail.find(LEFT, LOW, LEFT, LOW / 2.0 + LENGTH));
        assertNull(trail.find(LEFT, LOW, LEFT + LENGTH, LOW / 2.0 + LENGTH));
        assertNull(trail.find(LEFT, LOW, LEFT - LENGTH, LOW / 2.0 + LENGTH));
        assertEquals("floors, slopes 2x y, x 2y", GroundTrail.describe(style));
    }

    /**
     * Test that the brush draws nothing for a slope the style has not, or whose columns do not go up by the same height.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testImpossible() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundMap empty = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
        for (final int height : new int[]
        {
            LOW + 2 * LENGTH, LOW + 3 * LENGTH, LOW + 1, LOW + 6 * LENGTH
        })
        {
            final GroundMap drawn = draw(set, empty, new GroundStroke(LEFT, LOW, LEFT + LENGTH, height), false);

            assertTrue(GroundChange.of(set.pairs(), empty, drawn).isEmpty(), () -> "Height " + height);
        }
    }

    /**
     * Test that a rope is a style of its own: it has no floor, and it is drawn over a ground without changing it.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testRope() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundMap empty = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
        final GroundMap floor = draw(set, empty, new GroundStroke(2, LOW, SIZE - 2, LOW), false);
        final List<GroundSet.Example> ropes = set.examples().stream().filter(one -> !one.style().hasSlope(0)).toList();

        assertEquals(List.of(List.of(2), List.of(-1)),
                     ropes.stream().map(one -> List.copyOf(one.style().getSlopes())).toList());
        for (final GroundSet.Example rope : ropes)
        {
            final int slope = rope.style().getSlopes().first().intValue();
            final int low = LOW + LENGTH;
            final int start = rope.style().isEnd(slope, low) ? low : low + 1;
            final GroundTrail trail = new GroundTrail(rope.style(),
                                                      new GroundBrush(set.pairs(), set.walls(), floor),
                                                      floor);
            assertNull(trail.find(LEFT, start, LEFT + LENGTH, start / 2.0));

            final GroundStroke line = new GroundStroke(LEFT, start, LEFT + LENGTH, start + LENGTH * slope);
            final GroundMap drawn = draw(set, rope, floor, line);

            assertFalse(GroundChange.of(set.pairs(), floor, drawn).isEmpty());
            read(set, drawn, 2, SIZE - 2, LOW);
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
            final int slope = example.style().hasSlope(0) ? 0 : example.style().getSlopes().last().intValue();
            final int start = example.style().isEnd(slope, LOW) ? LOW : LOW + 1;
            final GroundStroke line = new GroundStroke(5, start, 25, start + 20 * slope);
            final GroundMap drawn = new GroundBrush(set.pairs(), set.walls(), empty).draw(example.style(),
                                                                                          line,
                                                                                          new GroundOptions(false,
                                                                                                            true,
                                                                                                            1L));
            assertFalse(GroundChange.of(set.pairs(), empty, drawn).isEmpty(), () -> GroundTrail.describe(example.style()));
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
     * Test that the tool changes nothing and says what the ground has when the mouse goes where it cannot, then that
     * another look of nothing changes nothing.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testRefused() throws IOException
    {
        learn(LEVEL);
        final GroundTool tool = new GroundTool(bench, library);
        bench.show(tool);
        final TileLayer before = getMap();

        bench.drag(false, 30.0, 45.0, 30.0, 52.0);
        assertEquals("This ground does not go that way. It has: floors, slopes 2x y, x 2y", bench.getMessage());
        bench.drag(false, 30.0, 45.0, 37.0, 52.0);
        assertEquals("This ground does not go that way. It has: floors, slopes 2x y, x 2y", bench.getMessage());
        tool.redraw();

        assertEquals(0, bench.getChanges());
        assertEquals(before, getMap());
    }

    /**
     * Test that a ground is cut beside a rope, which has no end to change.
     * 
     * @throws IOException If a map cannot be read.
     */
    @Test
    void testCutBesideRope() throws IOException
    {
        final GroundSet set = learn(LEVEL);
        final GroundMap empty = new GroundMap(SIZE, 2 * SIZE, set.pairs().getOutside());
        final GroundSet.Example rope = set.examples()
                                          .stream()
                                          .filter(one -> !one.style().hasSlope(0))
                                          .findFirst()
                                          .orElseThrow();
        final int slope = rope.style().getSlopes().first().intValue();
        final int start = rope.style().isEnd(slope, LOW) ? LOW : LOW + 1;
        final GroundStroke line = new GroundStroke(LEFT, start, LEFT + LENGTH, start + LENGTH * slope);
        final GroundMap drawn = draw(set, rope, empty, line);

        final GroundStroke half = new GroundStroke(LEFT, start, LEFT + 4, start + 4 * slope);
        final GroundMap cut = new GroundBrush(set.pairs(), set.walls(), drawn).erase(set.examples().get(0).style(),
                                                                                     half,
                                                                                     1L);

        final List<GroundScan.Found> left = new GroundScan(set.pairs(), cut).getFound();
        assertFalse(left.isEmpty());
        assertTrue(left.stream().allMatch(found -> found.x() >= LEFT + 4), left::toString);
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
