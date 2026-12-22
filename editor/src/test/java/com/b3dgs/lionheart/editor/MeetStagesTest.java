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

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;

/**
 * Test {@link MeetStages}: the files of the two stages that meet are the ones it makes, without an object in the
 * columns both share.
 */
final class MeetStagesTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The resources of the data folder. */
    private static final Resources RESOURCES = new Resources(new FileProvider(DATA));
    /** Cells of the ground the brush leaves without a solution (docs/remake/passage.md). */
    private static final int REPORTED = 168;

    /**
     * Test that the files are those the tool makes.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testFiles() throws IOException
    {
        final MeetStages.Result result = MeetStages.make(RESOURCES, MeetStages.SEED);

        assertEquals(REPORTED, result.reported());
        assertEquals(6, result.files().size());
        for (final MeetStages.Made made : result.files())
        {
            assertArrayEquals(Files.readAllBytes(new File(DATA, made.path()).toPath()), made.bytes(), made.path());
        }
    }

    /**
     * Test that no object is in the columns of both stages, nor so near that it is seen at the seam.
     */
    @Test
    void testObjects()
    {
        final PlacementFile first = PlacementFile.load(RESOURCES,
                                                       new ResourceKey(MeetStages.FIRST + MeetStages.PLACEMENT));
        final PlacementFile second = PlacementFile.load(RESOURCES,
                                                        new ResourceKey(MeetStages.SECOND + MeetStages.PLACEMENT));

        assertEquals(4, first.records().size());
        assertEquals(4, second.records().size());
        for (final Placed placed : first.records())
        {
            assertTrue(placed.getX() + placed.getWidth() <= MeetStages.OFFSET, () -> "x " + placed.getX());
        }
        for (final Placed placed : second.records())
        {
            assertTrue(placed.getX() >= MeetStages.OVERLAP, () -> "x " + placed.getX());
        }
    }
}
