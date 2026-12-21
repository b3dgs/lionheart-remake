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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test {@link LineMeasure} on the original maps: the numbers of docs/editor.md, "The line tool".
 */
final class LineMeasureTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** Tilesets of the original. */
    private static final int SETS = 12;

    /**
     * Measure every tileset and write the pictures of the swamp.
     * 
     * @param folder The folder of the pictures.
     * @throws IOException If the data cannot be read.
     */
    @Test
    void testMeasure(@TempDir Path folder) throws IOException
    {
        final List<LineMeasure.Measure> measures = LineMeasure.measure(DATA, folder.toFile());

        assertEquals(SETS, measures.size());
        final LineMeasure.Measure swamp = measures.get(0);
        assertEquals(BrushMeasure.SWAMP, swamp.tileset());
        assertEquals(new LineMeasure.Columns(1081, 430, 185, 7, 27, 1), swamp.columns());
        assertEquals(new LineMeasure.Outcome(100, 17_898, 2_890, 0), swamp.before());
        assertEquals(new LineMeasure.Outcome(1, 68, 0, 0), swamp.same());
        assertEquals(0, swamp.after().reported());
        assertEquals(LineMeasure.LINES, swamp.after().lines());
        assertNull(measures.get(1).columns(), "The end of world 1 has no line");
        for (final LineMeasure.Measure measure : measures)
        {
            if (measure.same() != null)
            {
                assertEquals(0, measure.same().reported(), measure.tileset().path());
                assertEquals(0, measure.after().reported(), measure.tileset().path());
            }
        }
        for (int i = 1; i <= LineMeasure.PICTURE_FILLS; i++)
        {
            assertTrue(Files.size(folder.resolve("swamp-line-" + i + ".png")) > 0);
        }
        final String table = LineMeasure.table(measures);
        assertEquals(table, LineMeasure.table(LineMeasure.measure(DATA, null)));
        assertTrue(table.contains("| 1-1 | 12 | 1081 | 430 | 185 | 7 | 1 of 27 | 83.9 % (17898) | 1 of 100 |"), table);
    }

    /**
     * The measure judged by the edges (batch F9): the swamp solves more before the cut and keeps its gentle slopes, the
     * pictures written twice are the same bytes.
     * 
     * @param folder The folder of the pictures.
     * @throws IOException If the data cannot be read.
     */
    @Test
    void testMeasureEdges(@TempDir Path folder) throws IOException
    {
        final File first = folder.resolve("first").toFile();
        final File second = folder.resolve("second").toFile();
        final List<LineMeasure.Measure> measures = LineMeasure.measure(DATA, first, LineMeasure.Joins.EDGES);
        assertEquals(SETS, measures.size());
        final LineMeasure.Measure swamp = measures.get(0);
        assertEquals(new LineMeasure.Columns(1081, 430, 385, 7, 27, 11), swamp.columns());
        assertEquals(new LineMeasure.Outcome(100, 18_836, 422, 12_641), swamp.before());
        assertEquals(24, swamp.same().lines());
        assertTrue(swamp.after().joined() > 0);
        for (final LineMeasure.Measure measure : measures)
        {
            assertNotNull(measure.edges(), measure.tileset().path());
            if (measure.same() != null)
            {
                assertEquals(0, measure.same().reported(), measure.tileset().path());
                assertEquals(0, measure.after().reported(), measure.tileset().path());
            }
        }
        assertEquals(LineMeasure.Joins.EDGES, LineMeasure.Joins.DEFAULT);
        final String table = LineMeasure.tableEdges(measures);
        assertTrue(table.contains("| 1-1 | 0.313, 0.161 |"), table);
        assertTrue(LineMeasure.joins(measures).contains("floor > up 1:2 a; "), LineMeasure.joins(measures));

        LineMeasure.measure(DATA, second, LineMeasure.Joins.EDGES);
        for (int i = 1; i <= LineMeasure.PICTURE_FILLS; i++)
        {
            final String name = "swamp-line-edges-" + i + ".png";
            assertArrayEquals(Files.readAllBytes(first.toPath().resolve(name)),
                              Files.readAllBytes(second.toPath().resolve(name)),
                              name);
        }
        assertTrue(LineMeasure.sweepTable(DATA, LineEdges.QUANTILE).startsWith("| 0.96 | 1-1 | 0.313, 0.161 |"));
    }
}
