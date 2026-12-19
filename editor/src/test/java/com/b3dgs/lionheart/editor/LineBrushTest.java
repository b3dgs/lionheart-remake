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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.edit.live.LevelEdits;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileClasses;

/**
 * Test the line tool ({@link Line}, {@link LineSet}, {@link LineBrush}, {@link LineCut}) on the maps of the swamp
 * (batch F6): a flat line, each slope angle, the fill, the cut.
 */
final class LineBrushTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** Width of the grid. */
    private static final int WIDTH = 36;
    /** Height of the grid. */
    private static final int HEIGHT = 24;
    /** Height of the ground of the lines. */
    private static final int LOW = 14;
    /** Height of the top of the slopes. */
    private static final int HIGH = 16;
    /** Seed of the lines. */
    private static final long SEED = 1993L;
    /** The sky of the swamp: tile 12. */
    private static final int SKY = TileClasses.valueOf(12, 0);
    /** The fill of the inside of the ground of the swamp: tile 13. */
    private static final int INSIDE = TileClasses.valueOf(13, 0);
    /** Lines drawn after the cut. */
    private static final int LINES = 20;

    /** The columns of the swamp. */
    private static LineSet set;

    /**
     * Learn the columns of the swamp.
     * 
     * @throws IOException If the data cannot be read.
     */
    @BeforeAll
    static void learn() throws IOException
    {
        final Resources resources = new Resources(new FileProvider(DATA));
        set = LineMeasure.learn(resources,
                                BrushMeasure.SWAMP,
                                BrushMeasure.readGroups(DATA, resources).get(BrushMeasure.SWAMP))
                         .set();
    }

    /**
     * Draw a line on a blank grid of sky.
     * 
     * @param line The line.
     * @param fill The fill.
     * @return The line drawn.
     */
    private static LineBrush.Drawn draw(Line line, int fill)
    {
        return LineBrush.draw(set, fill, LineBrush.Grid.filled(WIDTH, HEIGHT, SKY), line, 0, SEED);
    }

    /**
     * Get the class of a cell after.
     * 
     * @param drawn The line drawn.
     * @param tx The column.
     * @param ty The row.
     * @return The class.
     */
    private static int classAt(LineBrush.Drawn drawn, int tx, int ty)
    {
        return set.getClasses().classOf(drawn.getAfter().get(tx, ty));
    }

    /**
     * Check the surface cells of a line drawn: the classes of its columns at their rows.
     * 
     * @param line The line.
     * @param drawn The line drawn.
     */
    private static void assertSurface(Line line, LineBrush.Drawn drawn)
    {
        for (final LineSet.Column column : set.columns(line))
        {
            assertNotNull(column.kind(), column.toString());
            for (int i = 0; i < column.cells(); i++)
            {
                assertEquals(column.kind().classes().get(i).intValue(), classAt(drawn, column.tx(), column.top() - i));
                assertTrue(drawn.isWritten(column.tx(), column.top() - i));
            }
            assertFalse(set.isSurface(drawn.getAfter().get(column.tx(), column.top() - column.cells())));
        }
    }

    /**
     * The points of a line must be on half cells at each column edge, at least two, their columns increasing.
     */
    @Test
    void testLine()
    {
        assertThrows(IllegalArgumentException.class, () -> Line.of(1, LOW));
        assertThrows(IllegalArgumentException.class, () -> Line.of(1, LOW, 1, LOW));
        assertThrows(IllegalArgumentException.class, () -> Line.of(1, LOW, 4, LOW + 1));
        assertThrows(IllegalArgumentException.class, () -> Line.of(1, LOW, 2));
        assertEquals(4, set.columns(Line.of(1, LOW, 5, HIGH)).size());
        assertNull(set.columns(Line.of(1, LOW, 2, LOW + 1)).get(0).kind(), "No slope of 45 degrees in the swamp");
        assertEquals(List.of(Integer.valueOf(-4), Integer.valueOf(-1), Integer.valueOf(1), Integer.valueOf(4)),
                     LineMeasure.slopes(set, SKY));
    }

    /**
     * A flat line: floors at its row, ends on both sides, every pair seen.
     */
    @Test
    void testFlat()
    {
        final Line line = Line.of(1, LOW, 34, LOW);
        final LineBrush.Drawn drawn = draw(line, SKY);

        assertSurface(line, drawn);
        assertTrue(drawn.isWritten(0, LOW - 1), "Left end");
        assertTrue(drawn.isWritten(34, LOW - 1), "Right end");
        assertFalse(drawn.isWritten(35, LOW - 1));
        assertEquals(185, drawn.getDrawn());
        assertEquals(0, drawn.getReported());
        final List<LevelEdits.Cell> cells = drawn.cells();
        assertEquals(528, cells.size());
        assertEquals(drawn, drawn);
        assertEquals(LineBrush.draw(set, SKY, LineBrush.Grid.filled(WIDTH, HEIGHT, SKY), line, 0, SEED)
                              .getAfter()
                              .getValues()[LOW * WIDTH + 2],
                     drawn.getAfter().getValues()[LOW * WIDTH + 2]);
    }

    /**
     * Each slope angle of the swamp: the gentle slopes of two cells per row, the steep slopes of two rows per cell,
     * up and down; the best columns leave a few pairs unseen at the joins.
     */
    @Test
    void testSlopes()
    {
        final Line gentleUp = Line.of(1, LOW, 6, LOW, 10, HIGH, 14, HIGH);
        final Line gentleDown = Line.of(1, HIGH, 6, HIGH, 10, LOW, 14, LOW);
        final Line steepUp = Line.of(1, LOW, 6, LOW, 7, HIGH, 14, HIGH);
        final Line steepDown = Line.of(1, HIGH, 6, HIGH, 7, LOW, 14, LOW);
        final int[][] counts =
        {
            {
                75, 8
            },
            {
                76, 6
            },
            {
                83, 10
            },
            {
                86, 12
            }
        };
        final List<Line> lines = List.of(gentleUp, gentleDown, steepUp, steepDown);
        for (int i = 0; i < lines.size(); i++)
        {
            final LineBrush.Drawn drawn = draw(lines.get(i), SKY);
            assertSurface(lines.get(i), drawn);
            assertEquals(counts[i][0], drawn.getDrawn(), lines.get(i).toString());
            assertEquals(counts[i][1], drawn.getReported(), lines.get(i).toString());
        }
        assertEquals(2, set.columns(steepUp).get(5).cells());
        assertEquals(1, set.columns(gentleUp).get(5).cells());
    }

    /**
     * The fill goes from under each column learnt down to the bottom of the area: the sky under a floating ground,
     * the inside of the ground.
     */
    @Test
    void testFill()
    {
        assertEquals(List.of(Integer.valueOf(SKY), Integer.valueOf(INSIDE)), set.getFills().subList(0, 2));
        final Line line = Line.of(1, LOW, 20, LOW);
        final int bottom = 2;
        final LineBrush.Drawn drawn = LineBrush.draw(set,
                                                     INSIDE,
                                                     LineBrush.Grid.filled(WIDTH, HEIGHT, SKY),
                                                     line,
                                                     bottom,
                                                     SEED);
        for (int tx = 1; tx < 20; tx++)
        {
            assertTrue(drawn.isWritten(tx, bottom));
            assertEquals(INSIDE, drawn.getAfter().get(tx, bottom));
            assertEquals(SKY, drawn.getAfter().get(tx, bottom - 1), "Under the area");
            assertFalse(drawn.isWritten(tx, bottom - 1));
            for (int ty = bottom; ty < LOW - LineSet.MAX_LENGTH; ty++)
            {
                assertEquals(INSIDE, drawn.getAfter().get(tx, ty));
            }
        }
        assertSurface(line, drawn);
        assertThrows(IllegalArgumentException.class,
                     () -> LineBrush.draw(set, SKY, LineBrush.Grid.filled(WIDTH, HEIGHT, SKY), line, HEIGHT, SEED));
        assertThrows(IllegalArgumentException.class,
                     () -> LineBrush.draw(set, SKY, LineBrush.Grid.filled(4, HEIGHT, SKY), line, 0, SEED));
    }

    /**
     * A column without a class for its slope or too deep for the area is drawn and reported.
     */
    @Test
    void testUnsolved()
    {
        final LineBrush.Drawn steep = draw(Line.of(1, LOW, 4, LOW, 5, LOW + 1, 8, LOW + 1), SKY);
        assertTrue(steep.isReported(4, LOW));
        assertFalse(steep.isWritten(4, LOW));

        final LineBrush.Drawn low = draw(Line.of(1, 1, 8, 1), SKY);
        assertEquals(7, low.getReported(), "Floors too low for any column");
    }

    /**
     * The cut keeps the flat lines of the swamp, and every line it allows is drawn with every pair seen.
     */
    @Test
    void testCut()
    {
        final LineCut cut = LineCut.cut(set, SKY);
        assertTrue(cut.isProven());
        final LineSet.Kind floor = set.columns(Line.of(1, LOW, 2, LOW)).get(0).kind();
        assertEquals(List.of(List.of(floor, floor)), cut.getJoins());
        assertTrue(cut.getStarts().contains(floor));
        assertEquals(27, cut.getJoinsBefore());
        assertEquals(6, cut.getFailed().size());
        assertTrue(cut.allows(set.columns(Line.of(1, LOW, 34, LOW))));
        assertFalse(cut.allows(set.columns(LineMeasure.PICTURE)));
        assertFalse(cut.allows(set.columns(Line.of(1, LOW, 2, LOW + 1))));
        assertEquals(434, set.getStackCount(SKY, LineSet.Part.LINE));
        assertEquals(185, cut.getKept().getStackCount(SKY, LineSet.Part.LINE));

        final Random random = new Random(SEED);
        for (int i = 0; i < LINES; i++)
        {
            final Line line = LineMeasure.walk(cut.getKept(), SKY, cut, random);
            assertNotNull(line);
            final LineBrush.Drawn drawn = LineBrush.draw(cut.getKept(),
                                                         SKY,
                                                         LineBrush.Grid.filled(WIDTH + LineMeasure.MAX_COLUMNS,
                                                                               HEIGHT + LineMeasure.RISE,
                                                                               SKY),
                                                         line,
                                                         0,
                                                         SEED + i);
            assertEquals(0, drawn.getReported(), line.toString());
        }
        final LineCut inside = LineCut.cut(set, INSIDE);
        assertTrue(inside.getStarts().isEmpty(), "The inside has no end beside the sky");
        assertFalse(inside.allows(set.columns(Line.of(1, LOW, 34, LOW))));
    }
}
