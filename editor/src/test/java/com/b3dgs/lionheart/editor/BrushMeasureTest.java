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
 * Test {@link BrushMeasure} on the original maps: the numbers of docs/editor.md, "Measure of the brush".
 */
final class BrushMeasureTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** Cells painted per set of tiles: 20 areas of 24 x 16 cells (batch G14). */
    private static final int PAINTED = 20 * 24 * 16;
    /** Cells of the swamp without a solution, the stage left out (docs/editor.md). */
    private static final int SWAMP_REPORTED = 1609;
    /** Cells of the swamp whose class has no tile in the other stages (docs/editor.md). */
    private static final int SWAMP_UNFILLED = 18;
    /** Cells of the swamp that got their tile again, the stage left out (docs/editor.md). */
    private static final int SWAMP_SAME = 3967;
    /** Sets of tiles of the original worlds. */
    private static final int SETS = 12;

    /**
     * Test the measure: every set of tiles, every cell filled when its own maps are learnt, the share of the swamp
     * when its stage is left out, the same numbers on a second run, and the pictures of the swamp.
     * 
     * @param folder The folder of the pictures.
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testMeasure(@TempDir Path folder) throws IOException
    {
        final List<BrushMeasure.Measure> measures = BrushMeasure.measure(DATA, folder.toFile());

        assertEquals(SETS, measures.size());
        for (final BrushMeasure.Measure measure : measures)
        {
            assertEquals(PAINTED, measure.all().painted(), measure.tileset().path());
            assertEquals(0, measure.all().reported(), measure.tileset().path());
        }
        final BrushMeasure.Measure swamp = measures.get(0);
        assertEquals(BrushMeasure.SWAMP, swamp.tileset());
        assertEquals(List.of("1-1h", "1-1", "1-2", "1-3"), swamp.levels());
        assertEquals(new BrushMeasure.Outcome(PAINTED, SWAMP_REPORTED, SWAMP_UNFILLED, SWAMP_SAME), swamp.others());
        assertNull(measures.get(1).others());
        for (int i = 1; i <= BrushMeasure.PICTURES; i++)
        {
            assertTrue(Files.size(folder.resolve("swamp-area-" + i + ".png")) > 0);
        }
        assertEquals(BrushMeasure.table(measures), BrushMeasure.table(BrushMeasure.measure(DATA, null)));
        assertTrue(BrushMeasure.table(measures).contains("| 1-1 | 1-1h 1-1 1-2 1-3 | 7680 | 0.0 % (0) |"));
    }
}
