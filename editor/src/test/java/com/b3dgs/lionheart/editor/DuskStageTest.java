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
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link DuskStage}: the level of the short stage is the one it makes.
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
        final Level level = new LevelLoader(RESOURCES).load(DuskStage.LEVEL);
        assertEquals(DuskStage.WIDTH, level.width());
        assertEquals(DuskStage.HEIGHT, level.height());
        assertTrue(StageChecks.hasStart(level));
    }
}
