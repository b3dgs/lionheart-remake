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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.GroundProbe;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test the cells of a level once a ground is removed: the queries keep the other cells, also for a caller that asks
 * the count first with a buffer too small.
 */
final class StageCellsTest
{
    /** Seed of the play. */
    private static final long SEED = 7L;
    /** Middle of the hero at the top of the bridge of stage 3-3, m. */
    private static final double BRIDGE_X = 441.75;
    /** Feet of the hero at the top of the bridge of stage 3-3, m. */
    private static final double BRIDGE_FEET = 25.0;
    /** Column of the stone broken before the bridge. */
    private static final int BROKEN_X = 366;
    /** Row of the stone broken before the bridge. */
    private static final int BROKEN_Y = 38;
    /** Distance of the feet, m (hero contacts). */
    private static final double FEET = 7.0 / 16.0;
    /** Highest step, m. */
    private static final double STEP_UP = 15.0 / 16.0;
    /** Lowest ground under a foot, m. */
    private static final double DROP = 1.0;
    /** Area of the queries, around the floor of the test stage at 3 meters. */
    private static final Box AREA = new Box(6.0, 3.0, 4.0, 2.0);

    /**
     * Load the cells of a test stage.
     *
     * @param stage The name of the stage of {@code worlds/test}.
     * @return The cells.
     */
    private static StageCells load(String stage)
    {
        return loadStage("worlds/test/levels/" + stage + "/stage.json");
    }

    /**
     * Load the cells of a stage.
     * 
     * @param stage The stage file.
     * @return The cells.
     */
    private static StageCells loadStage(String stage)
    {
        final Resources resources = DataExamples.resources();
        final StageFile file = StageFile.load(resources, new ResourceKey(stage));
        final Level level = LevelReader.load(resources, file.level(), null, null);
        final LevelMaps maps = LevelMaps.create(level,
                                                new SheetGroup(new ImageCache(resources, new RecordingBackend())),
                                                resources);
        final TileMap map = maps.getMap("ground");
        final TileMarks marks = maps.getMarks("ground") == null ? new TileMarks(map) : maps.getMarks("ground");
        return new StageCells(map, marks);
    }

    /**
     * Test the queries with a buffer too small once a cell far away has no ground: the count is the one of the cells
     * kept, as before the removal.
     */
    @Test
    void testCountBeyondBuffer()
    {
        final StageCells cells = load("moves");
        final int solids = cells.query(AREA, new Box[0]);
        final int platforms = cells.queryPlatforms(AREA, new Box[0]);
        final int sides = cells.querySides(AREA, new SidedBox[0]);
        assertTrue(solids + platforms + sides > 0, "The floor is found");

        cells.clearGround(0, 0);

        assertEquals(solids, cells.query(AREA, new Box[0]));
        assertEquals(platforms, cells.queryPlatforms(AREA, new Box[0]));
        assertEquals(sides, cells.querySides(AREA, new SidedBox[0]));
        assertEquals(cells.querySlopes(AREA, new Slope[0]), cells.querySlopes(AREA, new Slope[] {new Slope()}));
    }

    /**
     * Test the slopes kept once a cell far away has no ground, and the copy of their heights.
     */
    @Test
    void testSlopesKept()
    {
        final StageCells cells = load("slopes");
        final Box area = new Box(16.0, 4.0, 32.0, 4.0);
        final Slope[] before = {new Slope(), new Slope()};
        final int count = cells.querySlopes(area, before);
        assertTrue(count > 0, "The slopes are found");

        cells.clearGround(0, 0);

        final Slope[] after = {new Slope(), new Slope()};
        assertEquals(count, cells.querySlopes(area, after));
        assertEquals(before[0].toString(), after[0].toString());
    }

    /**
     * Test the ground probe once a cell far away has no ground: the floor is still found at the top of the bridge of
     * stage 3-3, after the stone broken at x 366, by a probe that sizes its buffers from the counts of the queries.
     */
    @Test
    void testProbeAfterClear()
    {
        final StageCells cells = loadStage("worlds/world-3/levels/3-3/stage.json");
        final Simulation simulation = new Simulation(SEED, Actions.createPlayers(1));
        cells.setCollision(simulation.getCollision());
        final GroundProbe probe = new GroundProbe(simulation.getCollision());
        final GroundContact before = new GroundContact();
        probe.probe(BRIDGE_X, BRIDGE_FEET, FEET, STEP_UP, DROP, before);
        assertTrue(before.isFound(GroundContact.LEFT), before.toString());

        cells.clearGround(BROKEN_X, BROKEN_Y);

        final GroundContact after = new GroundContact();
        new GroundProbe(simulation.getCollision()).probe(BRIDGE_X, BRIDGE_FEET, FEET, STEP_UP, DROP, after);
        assertEquals(before.toString(), after.toString());
    }
    /**
     * Get the area of the queries inside a cell.
     * 
     * @param column The column.
     * @param row The row, from the bottom.
     * @return The area, half a cell around the middle of the cell (the middle of a box is its x and y).
     */
    private static Box inside(int column, int row)
    {
        return new Box(column + 0.5, row + 0.5, 0.5, 0.5);
    }

    /**
     * Test the heights of a kept slope with the numbers of the conversion of the ground bytes (docs/levels.md,
     * "Collision, in the form of the engine"): 0x25 from 1 to 0.5, 0x0A from 0 to 1, 0x22 from 0.5 to -0.5, 0x2B from
     * -1 to 1, 0x03 from 2 to 0, and the sides: the top of a flat floor, the walls and the ceiling of the tile, only
     * its ceiling under a slope.
     */
    @Test
    void testKeptFloorShapes()
    {
        final int slope30 = Marks.FLOOR | Marks.FLOOR_SLOPE_LOW | Marks.FLOOR_HALF;
        assertEquals(1.0, StageCells.getSlopeLeft(slope30));
        assertEquals(0.5, StageCells.getSlopeRight(slope30));
        final int slope45 = Marks.FLOOR | Marks.FLOOR_SLOPE_HIGH | Marks.FLOOR_TO_LEFT;
        assertEquals(0.0, StageCells.getSlopeLeft(slope45));
        assertEquals(1.0, StageCells.getSlopeRight(slope45));
        final int below = Marks.FLOOR | Marks.FLOOR_SLOPE_HIGH | Marks.FLOOR_HALF;
        assertEquals(0.5, StageCells.getSlopeLeft(below));
        assertEquals(-0.5, StageCells.getSlopeRight(below));
        final int steep = Marks.FLOOR | Marks.FLOOR_SLOPE_LOW | Marks.FLOOR_SLOPE_HIGH;
        assertEquals(2.0, StageCells.getSlopeLeft(steep));
        assertEquals(0.0, StageCells.getSlopeRight(steep));
        final int top = steep | Marks.FLOOR_HALF | Marks.FLOOR_TO_LEFT;
        assertEquals(-1.0, StageCells.getSlopeLeft(top));
        assertEquals(1.0, StageCells.getSlopeRight(top));

        final int walls = TileSides.LEFT | TileSides.RIGHT | TileSides.BOTTOM;
        assertFalse(StageCells.isSlope(Marks.FLOOR | Marks.FLOOR_HALF));
        assertEquals(walls | TileSides.TOP, StageCells.getSides(Marks.FLOOR | Marks.FLOOR_HALF, walls));
        assertEquals(walls, StageCells.getSides(Marks.FLOOR, walls | TileSides.TOP));
        assertEquals(TileSides.BOTTOM, StageCells.getSides(slope30, walls));
    }

    /**
     * Test the floors of the original kept by the cells of the owner's playtest of 2026-12-20, cells from the bottom
     * left: the flat ground of 1-2 at 27, 51 before the slide, where the tile 11 is usually a slope of 30 degrees,
     * and the top of the spikes on the slope at 18, 56 (tile 877, usually walls without floor).
     */
    @Test
    void testKeptFloors()
    {
        final StageCells cells = loadStage("worlds/world-1/levels/1-2/stage.json");
        final SidedBox[] sided = {new SidedBox(), new SidedBox()};

        assertEquals(0, cells.querySlopes(inside(27, 51), new Slope[1]));
        assertEquals(1, cells.querySides(inside(27, 51), sided));
        assertEquals(TileSides.TOP, sided[0].getSides());

        assertEquals(1, cells.querySides(inside(18, 56), sided));
        assertEquals(TileSides.LEFT | TileSides.RIGHT | TileSides.TOP, sided[0].getSides());
        assertEquals(new Box(18.5, 56.5, 1.0, 1.0).toString(), toBox(sided[0]).toString());

        cells.clearGround(18, 56);
        assertEquals(0, cells.querySides(inside(18, 56), sided));
    }

    /**
     * Test the floor that hurts in the red pit of 3-3 at 19, 38 (tile 131, usually without floor): kept, so the hero
     * stands on it and is hurt.
     */
    @Test
    void testKeptFloorThatHurts()
    {
        final StageCells cells = loadStage("worlds/world-3/levels/3-3/stage.json");
        final SidedBox[] sided = {new SidedBox()};

        assertEquals(1, cells.querySides(inside(19, 38), sided));
        assertTrue(sided[0].has(TileSides.TOP), sided[0].toString());
    }

    /**
     * Test the walls of the red pit of 3-3 kept from the original (ground bytes {@code 0x24} and {@code 0x04} at the
     * column 15, {@code 0x28} and {@code 0x08} at the column 22, rows 41 and 40 from the bottom; their tiles 18, 47, 1
     * and 41 usually have none): the right of the column 15 and the left of the column 22 block the hero, so he can no
     * longer walk out of the pit through the ground (owner's playtest of 2026-12-21), and the floor of the column 15
     * stays the top of its tile.
     */
    @Test
    void testKeptWallsOfThePit()
    {
        final StageCells cells = loadStage("worlds/world-3/levels/3-3/stage.json");
        final SidedBox[] sided = {new SidedBox(), new SidedBox()};

        assertEquals(1, cells.querySides(inside(15, 41), sided));
        assertEquals(TileSides.TOP | TileSides.RIGHT, sided[0].getSides());
        assertEquals(1, cells.querySides(inside(15, 40), sided));
        assertEquals(TileSides.RIGHT, sided[0].getSides());
        assertEquals(1, cells.querySides(inside(22, 41), sided));
        assertEquals(TileSides.TOP | TileSides.LEFT, sided[0].getSides());
        assertEquals(1, cells.querySides(inside(22, 40), sided));
        assertEquals(TileSides.LEFT, sided[0].getSides());
        assertEquals(TileSides.LEFT | TileSides.RIGHT, StageCells.getWalls(Marks.WALLS));
        assertEquals(TileSides.NONE, StageCells.getWalls(Marks.FLOOR | Marks.DAMAGING));

        cells.clearGround(15, 40);
        assertEquals(0, cells.querySides(inside(15, 40), sided));
    }

    /**
     * Get the box of a sided cell.
     * 
     * @param sided The sided cell.
     * @return Its box.
     */
    private static Box toBox(SidedBox sided)
    {
        final Box box = new Box();
        sided.toBox(box);
        return box;
    }
}
