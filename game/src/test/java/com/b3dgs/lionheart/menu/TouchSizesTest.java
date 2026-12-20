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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Options;

/**
 * Test {@link TouchSizes} and {@link MenuLayout}.
 */
final class TouchSizesTest
{
    /**
     * Test the size and the hand of the options applied to the layout of the launcher.
     */
    @Test
    void testLayout()
    {
        final TouchLayout base = new TouchLayout(100, 40, 10, false);

        assertNull(TouchSizes.layout(Options.DEFAULT, null));
        assertEquals(base, TouchSizes.layout(Options.DEFAULT, base));
        assertEquals(new TouchLayout(75, 30, 10, false),
                     TouchSizes.layout(Options.DEFAULT.change().touchSize(0).build(), base));
        assertEquals(new TouchLayout(135, 54, 10, true),
                     TouchSizes.layout(Options.DEFAULT.change().touchSize(2).touchLeftHanded(true).build(), base));
    }

    /**
     * Test that the bitmap of 640x344 is centred in the frame at half size and the places convert back.
     */
    @Test
    void testBitmapPlace()
    {
        assertEquals(0, new MenuFrame(320, 172, false).getLeft());
        assertEquals(0, new MenuFrame(320, 172, false).getTop());
        assertEquals(40, new MenuFrame(400, 240, false).getLeft());
        assertEquals(34, new MenuFrame(400, 240, false).getTop());
        assertEquals(0.0, new MenuFrame(400, 240, false).toBitmapX(40.0), 1.0E-9);
        assertEquals(100.0, new MenuFrame(400, 240, false).toBitmapY(84.0), 1.0E-9);
        assertTrue(MenuLayout.ROW_HEIGHT > 0);
    }
}
