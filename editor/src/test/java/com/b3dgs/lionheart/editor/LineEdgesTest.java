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

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileOrientation;

/**
 * Test the joins judged by the pixels of the touching edges ({@link LineEdges}, batch F9): the distance of two known
 * tiles, the threshold from a small set, and on the swamp a seen pair, a pair accepted by its edges only, a pair
 * refused, and the cut that keeps the gentle slopes.
 */
final class LineEdgesTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** Tolerance of the distances. */
    private static final double EPSILON = 1e-9;
    /** Red, opaque. */
    private static final int RED = 0xFFFF0000;
    /** Blue, opaque. */
    private static final int BLUE = 0xFF0000FF;
    /** Transparent. */
    private static final int CLEAR = 0x00000000;
    /** Distance of red and blue: the square root of two thirds. */
    private static final double RED_BLUE = Math.sqrt(2.0 / 3.0);
    /** The sky of the swamp: tile 12. */
    private static final int SKY = TileClasses.valueOf(12, 0);
    /** A floor of the swamp: tile 0. */
    private static final int FLOOR = TileClasses.valueOf(0, 0);
    /** A ground of the swamp: tile 1. */
    private static final int GROUND = TileClasses.valueOf(1, 0);
    /** A ground of the swamp: tile 40. */
    private static final int OTHER = TileClasses.valueOf(40, 0);
    /** The threshold of the pairs side by side of the swamp. */
    private static final double SWAMP_SIDE = 0.3125;
    /** Width of the grids. */
    private static final int WIDTH = 36 + LineMeasure.MAX_COLUMNS;
    /** Height of the grids. */
    private static final int HEIGHT = 24 + LineMeasure.RISE;
    /** Lines drawn after the cut. */
    private static final int LINES = 20;

    /** The columns of the swamp, the pairs seen only. */
    private static LineSet seen;
    /** The edges of the swamp. */
    private static LineEdges edges;

    /**
     * Learn the columns and the edges of the swamp.
     * 
     * @throws IOException If the data cannot be read.
     */
    @BeforeAll
    static void learn() throws IOException
    {
        final Resources resources = new Resources(new FileProvider(DATA));
        final LineMeasure.Learnt learnt = LineMeasure.learn(resources,
                                                            BrushMeasure.SWAMP,
                                                            BrushMeasure.readGroups(DATA, resources)
                                                                        .get(BrushMeasure.SWAMP));
        seen = learnt.set();
        edges = learnt.edges();
    }

    /**
     * Two tiles of 2 by 2 pixels: the first red but its bottom right pixel transparent, the second red then
     * transparent on its left column, blue on its right column.
     * 
     * @return The picture, two cells in a row.
     */
    private static PixelBuffer tiles()
    {
        final PixelBuffer tiles = new PixelBuffer(4, 2);
        tiles.setPixels(new int[]
        {
            RED, RED, RED, BLUE, RED, CLEAR, CLEAR, BLUE
        });
        return tiles;
    }

    /**
     * The distance of two known tiles: the touching pixels compared, transparent only against transparent, the
     * orientation applied.
     */
    @Test
    void testDistance()
    {
        final LineEdges known = new LineEdges(tiles(), 2, 2, 0.5, 0.5);
        final int first = TileClasses.valueOf(0, 0);
        final int second = TileClasses.valueOf(1, 0);
        assertEquals(0.0, known.distance(TileAdjacency.HORIZONTAL, first, second), EPSILON, "Red and clear both");
        assertEquals(RED_BLUE, known.distance(TileAdjacency.HORIZONTAL, second, first), EPSILON);
        assertEquals((1.0 + RED_BLUE) / 2.0,
                     known.distance(TileAdjacency.VERTICAL, first, second),
                     EPSILON,
                     "Red against clear, red against blue");
        final int flipped = TileClasses.valueOf(1, TileOrientation.FLIP_HORIZONTAL);
        assertEquals((RED_BLUE + 1.0) / 2.0, known.distance(TileAdjacency.HORIZONTAL, first, flipped), EPSILON);
        assertEquals(0.0,
                     known.distance(TileAdjacency.HORIZONTAL, TileClasses.EMPTY_VALUE, TileClasses.EMPTY_VALUE),
                     EPSILON);
        assertEquals(1.0, LineEdges.distance(RED, CLEAR), EPSILON);
        assertEquals(1.0, LineEdges.distance(0xFF000000, 0xFFFFFFFF), EPSILON);

        assertTrue(known.accepts(TileAdjacency.HORIZONTAL, first, second));
        assertFalse(known.accepts(TileAdjacency.HORIZONTAL, second, first));
        final var sheet = tiles();
        assertThrows(IllegalArgumentException.class, () -> new LineEdges(sheet, 0, 2, 0.5, 0.5));
    }

    /**
     * The threshold from a small set: the least distance that accepts the share of the pairs, each counted as seen.
     */
    @Test
    void testThreshold()
    {
        final double[] distances =
        {
            0.4, 0.1, 0.3, 0.2
        };
        final int[] once =
        {
            1, 1, 1, 1
        };
        assertEquals(0.3, LineEdges.threshold(distances, once, 0.75), EPSILON);
        assertEquals(0.4, LineEdges.threshold(distances, once, 0.76), EPSILON);
        assertEquals(0.4, LineEdges.threshold(distances, once, 1.0), EPSILON);
        assertEquals(0.1, LineEdges.threshold(distances, once, 0.0), EPSILON);
        assertEquals(0.4,
                     LineEdges.threshold(distances, new int[]
                     {
                         7, 1, 1, 1
                     }, 0.5),
                     EPSILON,
                     "The pair seen 7 times of 10");
        assertEquals(0.0, LineEdges.threshold(new double[0], new int[0], LineEdges.QUANTILE), EPSILON);
        assertThrows(IllegalArgumentException.class, () -> LineEdges.threshold(distances, once, 1.5));
        assertThrows(IllegalArgumentException.class, () -> LineEdges.threshold(distances, new int[1], 0.5));
        assertThrows(IllegalArgumentException.class, () -> LineEdges.threshold(distances, new int[4], 0.5));
    }

    /**
     * On the swamp: a seen pair fits, a pair not seen fits by its edges only, a pair not seen whose edges differ is
     * refused; the set of the pairs seen only refuses both.
     */
    @Test
    void testSwampPairs()
    {
        final LineSet judged = seen.withEdges(edges);
        assertNull(seen.getEdges());
        assertNotNull(judged.getEdges());
        assertEquals(SWAMP_SIDE, edges.getThreshold(TileAdjacency.HORIZONTAL), EPSILON);

        assertTrue(seen.seen(TileAdjacency.HORIZONTAL, SKY, SKY));
        assertTrue(judged.fits(TileAdjacency.HORIZONTAL, SKY, SKY));

        assertFalse(seen.seen(TileAdjacency.HORIZONTAL, GROUND, OTHER));
        assertTrue(edges.distance(TileAdjacency.HORIZONTAL, GROUND, OTHER) <= SWAMP_SIDE);
        assertFalse(seen.fits(TileAdjacency.HORIZONTAL, GROUND, OTHER));
        assertTrue(judged.fits(TileAdjacency.HORIZONTAL, GROUND, OTHER), "By edges only");

        assertFalse(seen.seen(TileAdjacency.HORIZONTAL, SKY, FLOOR));
        assertEquals(1.0, edges.distance(TileAdjacency.HORIZONTAL, SKY, FLOOR), EPSILON, "Clear against opaque");
        assertFalse(judged.fits(TileAdjacency.HORIZONTAL, SKY, FLOOR));
    }

    /**
     * The cut of the swamp judged by the edges keeps the gentle slopes up and down, not the steep ones, and every line
     * it allows is drawn with every pair fitting.
     */
    @Test
    void testCut()
    {
        final LineSet judged = seen.withEdges(edges);
        final LineCut cut = LineCut.cut(judged, SKY);
        assertTrue(cut.isProven());
        final LineSet.Kind floor = judged.columns(Line.of(1, 14, 2, 14)).get(0).kind();
        final List<LineSet.Column> up = judged.columns(Line.of(1, 14, 3, 15));
        final List<LineSet.Column> down = judged.columns(Line.of(1, 15, 3, 14));
        final List<List<LineSet.Kind>> joins = cut.getJoins();
        assertTrue(joins.contains(List.of(floor, up.get(0).kind())), joins.toString());
        assertTrue(joins.contains(List.of(up.get(0).kind(), up.get(1).kind())), joins.toString());
        assertTrue(joins.contains(List.of(up.get(1).kind(), floor)), joins.toString());
        assertTrue(joins.contains(List.of(floor, down.get(0).kind())), joins.toString());
        assertTrue(joins.contains(List.of(down.get(0).kind(), down.get(1).kind())), joins.toString());
        assertTrue(joins.contains(List.of(down.get(1).kind(), floor)), joins.toString());
        assertEquals(11, joins.size());
        assertTrue(cut.allows(judged.columns(LineMeasure.PICTURE_EDGES)));
        assertFalse(cut.allows(judged.columns(LineMeasure.PICTURE)), "No steep slope");
        assertFalse(LineCut.cut(seen, SKY).allows(seen.columns(LineMeasure.PICTURE_EDGES)), "Seen only: floors");

        final List<Line> lines = LineMeasure.walks(cut.getKept(), SKY, cut, LineMeasure.SEED, LINES);
        int joined = 0;
        for (int i = 0; i < LINES; i++)
        {
            final Line line = lines.get(i);
            assertNotNull(line);
            final LineDrawn drawn = LineBrush.draw(cut.getKept(),
                                                         SKY,
                                                         LineGrid.filled(WIDTH, HEIGHT, SKY),
                                                         line,
                                                         0,
                                                         LineMeasure.SEED + i);
            assertEquals(0, drawn.getReported(), line.toString());
            joined += drawn.getJoinedByEdges();
        }
        assertTrue(joined > 0, "Some cells joined by edges only");
    }
}
