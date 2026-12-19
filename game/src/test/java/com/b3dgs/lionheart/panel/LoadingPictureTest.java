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
package com.b3dgs.lionheart.panel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test the placement of the texts of {@link LoadingPicture}.
 */
final class LoadingPictureTest
{
    /** Height of a line of the font of the loading texts. */
    private static final int LINE = 12;

    /**
     * Test that the lines of the story of world 1 are centred by their widths (hud-text.md: 302, 275 and 273).
     */
    @Test
    void testCentred()
    {
        assertEquals(9, LoadingPicture.centred(302));
        assertEquals(22, LoadingPicture.centred(275));
        assertEquals(23, LoadingPicture.centred(273));
        assertEquals(0, LoadingPicture.centred(320));
        assertEquals(0, LoadingPicture.centred(330));
    }

    /**
     * Test that "Push button" stays whole in a frame of 240 lines and that a taller frame centres the window.
     */
    @Test
    void testWindowTop()
    {
        assertEquals(-2, LoadingPicture.windowTop(240, LINE));
        assertEquals(280, LoadingPicture.windowTop(800, LINE));
    }
}
