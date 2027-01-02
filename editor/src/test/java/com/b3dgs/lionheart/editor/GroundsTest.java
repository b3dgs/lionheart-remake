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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.editor.swing.GameTool;
import com.b3dgs.lionengine.editor.swing.ground.GroundLibrary;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * Test what the ground tools of the engine learn from the maps of the game, in each world, without a window.
 */
final class GroundsTest
{
    /** The brush in the tools of the game. */
    private static final int BRUSH = 0;
    /** The decorations in the tools of the game. */
    private static final int DECORATIONS = 1;

    /** The grounds, learned once for each tileset. */
    private static final GroundLibrary GROUNDS = Editor.createGrounds();

    /** The tab. */
    private ToolBench bench;

    /**
     * Open a level and learn its grounds.
     * 
     * @param level The level in the worlds.
     * @return What the brush can draw.
     * @throws IOException If it cannot be read.
     */
    private List<String> learn(String level) throws IOException
    {
        bench = new ToolBench(ToolBench.DATA, "worlds/" + level + "/level.json");
        return GROUNDS.learn(bench.getWorkspace(), getMap().tileset());
    }

    /**
     * Get the ground of the level.
     * 
     * @return The layer.
     */
    private TileLayer getMap()
    {
        return bench.getLevel()
                    .layers()
                    .stream()
                    .filter(TileLayer.class::isInstance)
                    .map(TileLayer.class::cast)
                    .findFirst()
                    .orElseThrow();
    }

    /**
     * Use a tool of the game.
     * 
     * @param index Its index.
     * @return The tool.
     */
    private GameTool use(int index)
    {
        final GameTool tool = Editor.getTools(GROUNDS).get(index).create(bench);
        bench.show(tool);
        return tool;
    }

    /**
     * Test how many grounds and decorations each world has.
     * 
     * @param level The level.
     * @param styles The grounds of the brush.
     * @param things The decorations.
     * @param main What a ground draws.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value =
    {
        "world-1/levels/1-1 | 6 | 33 | floors, slopes 2x y, x 2y",
        "world-2/levels/2-1 | 3 | 0 | floors only",
        "world-3/levels/3-1 | 8 | 28 | floors, slopes 2x y (up to the left), x y",
        "world-4/levels/4-1 | 1 | 11 | floors, slopes 2x y, x y",
        "world-5/levels/5-1 | 1 | 0 | a skyline whose height follows the hand",
        "world-5/levels/5-e | 5 | 1 | slopes 2x y",
        "world-6/levels/6-1 | 1 | 0 | a skyline whose height follows the hand",
        "world-7/levels/7-1 | 2 | 0 | floors only",
        "world-8/levels/8-1 | 5 | 7 | floors, slopes 2x y (up to the right)",
        "desert/levels/d-1 | 1 | 15 | floors, slopes 2x y",
        "underworld/levels/u-1 | 4 | 0 | floors, slopes x y"
    })
    void testWorlds(String level, int styles, int things, String main) throws IOException
    {
        final List<String> learned = learn(level);

        assertEquals(styles, learned.size(), learned::toString);
        assertTrue(learned.contains(main), learned::toString);
        final JComponent palette = use(DECORATIONS).getPalette();
        assertEquals(things, ToolBench.findAll(palette, JList.class).get(0).getModel().getSize());
    }

    /**
     * Test that the lianas of the swamp, level or hanging to either side, are a single choice.
     * 
     * @throws IOException If it cannot be read.
     */
    @Test
    void testLianas() throws IOException
    {
        final List<String> learned = learn("world-1/levels/1-1");

        assertEquals("floors, slopes 2x y (up to the left), x y (up to the right)", learned.get(learned.size() - 1));
    }

    /**
     * Test that the last area, a fight against a boss, has nothing to draw: the brush and the decorations change nothing.
     * 
     * @throws IOException If it cannot be read.
     */
    @Test
    void testBoss() throws IOException
    {
        assertEquals(List.of(), learn("world-7/levels/7-2"));
        final TileLayer before = getMap();
        for (final int index : new int[]
        {
            BRUSH, DECORATIONS
        })
        {
            use(index);
            bench.drag(false, 5.0, 5.0, 15.0, 5.0);
            bench.click(8.0, 6.0);
            assertNotNull(bench.getMessage());
        }
        assertEquals(0, bench.getChanges());
        assertEquals(before, getMap());
    }

    /**
     * Test that the ride and the ship of the fifth world share no tile: no brush mixes them.
     * 
     * @throws IOException If it cannot be read.
     */
    @Test
    void testRide() throws IOException
    {
        learn("world-5/levels/5-1");
        final ResourceKey ride = getMap().tileset();
        learn("world-5/levels/5-e");

        assertNotEquals(ride, getMap().tileset());
    }

    /**
     * Test the brush with the mouse in the sky of the first world: a floor and the steep slope go on from each other,
     * nothing between two slopes is drawn, and the map comes back.
     * 
     * @throws IOException If it cannot be read.
     */
    @Test
    void testBrush() throws IOException
    {
        learn("world-1/levels/1-1");
        use(BRUSH);
        final TileLayer before = getMap();

        bench.drag(false, 30.0, 45.0, 37.0, 52.0);
        assertEquals("This ground does not go that way. It has: floors, slopes 2x y, x 2y", bench.getMessage());
        assertEquals(0, bench.getChanges());
        bench.drag(false, 30.0, 45.0, 36.0, 45.0);
        bench.drag(false, 36.0, 45.0, 39.0, 39.0);
        bench.drag(false, 39.0, 39.0, 46.0, 39.0);
        assertEquals(3, bench.getChanges(), bench.getMessage());

        while (bench.getChanges() > 0)
        {
            bench.undo();
        }
        assertEquals(before, getMap());
    }
}
