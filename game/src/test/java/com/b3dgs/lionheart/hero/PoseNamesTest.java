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
package com.b3dgs.lionheart.hero;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.DataExamples;

/**
 * Test {@link PoseNames}: the first animation that shows a picture, in the sheet of the picture.
 */
final class PoseNamesTest
{
    /** First picture of the slide. */
    private static final int SLIDE = 16;
    /** First picture of the wobble. */
    private static final int WOBBLE = 19;
    /** First picture of the climb, in the sheet of the pictures that hang. */
    private static final int CLIMB = 39;
    /** A picture far beyond the sheet. */
    private static final int BEYOND = 100_000;

    /**
     * Test the names of the pictures the moves use.
     */
    @Test
    void testNames()
    {
        final PoseNames poses = PoseNames.load(DataExamples.resources());

        assertEquals("run", poses.getPose(1));
        assertEquals("stand", poses.getPose(Hero.STAND));
        assertEquals("jump", poses.getPose(HeroJumps.PICTURE_JUMP));
        assertEquals("jump", poses.getPose(HeroSystem.PICTURE_FALL));
        assertEquals("slide", poses.getPose(SLIDE));
        assertEquals("totter", poses.getPose(WOBBLE));
        assertEquals("climb", poses.getPose(CLIMB));
        assertTrue(poses.getPoses().contains("run"));
        assertTrue(poses.getPoses().contains("stroke-rope"));
        assertEquals(PoseNames.NONE, poses.getPose(0));
        assertEquals(PoseNames.NONE, poses.getPose(-1));
        assertEquals(PoseNames.NONE, poses.getPose(BEYOND));
    }
}
