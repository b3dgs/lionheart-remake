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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;

/**
 * Test {@link DuskStage} and {@link DuskTheme}: the files of the short stage are the ones they make.
 */
final class DuskStageTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The resources of the data folder. */
    private static final Resources RESOURCES = new Resources(new FileProvider(DATA));
    /** Cells of the stage the brush leaves without a solution (docs/editor.md). */
    private static final int REPORTED = 59;

    /**
     * Test that the level is the one the brush makes from the shape, with its cells without a solution.
     * 
     * @throws IOException If the level cannot be read.
     */
    @Test
    void testLevel() throws IOException
    {
        final DuskStage.Made made = DuskStage.makeLevel(RESOURCES);

        assertEquals(REPORTED, made.reported());
        assertArrayEquals(Files.readAllBytes(new File(DATA, DuskStage.LEVEL.path()).toPath()), made.bytes());
        final Level level = LevelReader.load(RESOURCES, DuskStage.LEVEL, null, null);
        assertEquals(DuskStage.WIDTH, level.width());
        assertEquals(DuskStage.HEIGHT, level.height());
        assertTrue(StageChecks.hasStart(level));
    }

    /**
     * Test that the theme is the one the generator makes from the theme of 1-1.
     * 
     * @throws IOException If the theme cannot be read.
     */
    @Test
    void testTheme() throws IOException
    {
        final byte[] theme = DuskTheme.generate(RESOURCES, DuskStage.BASE_THEME, DuskStage.PICTURES);

        assertArrayEquals(Files.readAllBytes(new File(DATA, DuskStage.THEME.path()).toPath()), theme);
    }

    /**
     * Test the colours of the generator: three digits of the Amiga, 4 bits per component.
     */
    @Test
    void testColors()
    {
        assertEquals(0x112233, DuskTheme.parse("123"));
        assertEquals(0x102030, DuskTheme.parse("#102030"));
        assertEquals("123", DuskTheme.amiga(0x112233));
        assertEquals(0x221144, DuskTheme.mix(DuskTheme.SKY_TOP, DuskTheme.SKY_HORIZON, 0.0));
        assertEquals(0xEE7733, DuskTheme.mix(DuskTheme.SKY_TOP, DuskTheme.SKY_HORIZON, 1.0));
        assertEquals(0x884444, DuskTheme.mix(DuskTheme.SKY_TOP, DuskTheme.SKY_HORIZON, 0.5));
    }
}
