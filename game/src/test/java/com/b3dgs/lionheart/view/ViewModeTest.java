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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.platform.PresentationGeometry;

/**
 * Test {@link ViewMode} and {@link ViewSize}: the three views of requirements V1 and V2 with their black borders, on
 * the sizes of desktops and phones, landscape and portrait, and at any size of a window.
 */
final class ViewModeTest
{
    /** Screens of desktops and laptops: width, height. */
    private static final int[][] DESKTOPS =
    {
        {
            1920, 1080
        },
        {
            2560, 1440
        },
        {
            3840, 2160
        },
        {
            1366, 768
        },
        {
            1280, 800
        },
        {
            1440, 900
        },
        {
            1024, 768
        },
        {
            1280, 1024
        },
        {
            3440, 1440
        },
        {
            800, 600
        }
    };
    /** Screens of phones and tablets in landscape: width, height. Portrait is the same turned. */
    private static final int[][] PHONES =
    {
        {
            2400, 1080
        },
        {
            2340, 1080
        },
        {
            1920, 1080
        },
        {
            1280, 720
        },
        {
            2778, 1284
        },
        {
            2048, 1536
        },
        {
            2560, 1600
        }
    };
    /** First size of the sweep of windows, in pixels. */
    private static final int SWEEP_MIN = 100;
    /** Last size of the sweep of windows, in pixels. */
    private static final int SWEEP_MAX = 4000;
    /** Step of the widths of the sweep. */
    private static final int SWEEP_WIDTH_STEP = 37;
    /** Step of the heights of the sweep. */
    private static final int SWEEP_HEIGHT_STEP = 41;

    /**
     * Assert the black borders of a frame in a window: the largest uniform scale, the frame inside and centered, the
     * borders on one axis only.
     * 
     * @param frame The logical frame.
     * @param width The width of the window.
     * @param height The height of the window.
     */
    private static void assertBorders(ViewSize frame, int width, int height)
    {
        final PresentationGeometry scaling = frame.present(width, height);
        final String where = frame + " in " + width + " x " + height + ": " + scaling;

        assertEquals(scaling.scaleX(), scaling.scaleY(), where);
        assertTrue(scaling.x() >= 0 && scaling.y() >= 0, where);
        assertTrue(scaling.x() + scaling.width() <= width && scaling.y() + scaling.height() <= height, where);
        assertTrue(Math.abs(width - scaling.width() - 2 * scaling.x()) <= 1, where);
        assertTrue(Math.abs(height - scaling.height() - 2 * scaling.y()) <= 1, where);
        final boolean fillsHeight = scaling.y() == 0 && scaling.height() == height;
        final boolean fillsWidth = scaling.x() == 0 && scaling.width() == width;
        assertTrue(fillsHeight || fillsWidth, where);
        final double scale = Math.min(width / (double) frame.width(), height / (double) frame.height());
        assertEquals(scale, scaling.scaleX(), 1.0E-9, where);
    }

    /**
     * Assert the frame of each view on a screen, and its borders on the screen and on the screen turned.
     * 
     * @param width The width of the screen.
     * @param height The height of the screen.
     */
    private static void assertScreen(int width, int height)
    {
        for (final ViewMode mode : ViewMode.values())
        {
            final ViewSize frame = mode.size(width, height);
            assertEquals(mode.getHeight(), frame.height());
            assertTrue(frame.width() >= mode.getMinWidth() && frame.width() <= mode.getMaxWidth(), frame::toString);
            assertBorders(frame, width, height);
            assertBorders(frame, height, width);
        }
    }

    /**
     * Test the fixed views: the original, 280 x 208, and the base, 320 x 240, on any screen.
     */
    @Test
    void testFixed()
    {
        assertEquals(new ViewSize(280, 208), ViewMode.ORIGINAL.size(1920, 1080));
        assertEquals(new ViewSize(280, 208), ViewMode.ORIGINAL.size(1080, 2400));
        assertEquals(new ViewSize(320, 240), ViewMode.BASE.size(1920, 1080));
        assertEquals(new ViewSize(320, 240), ViewMode.BASE.size(1080, 2400));
    }

    /**
     * Test the wide view: 240 high, as wide as the screen up to 426 (16:9), never narrower than the base view.
     */
    @Test
    void testWide()
    {
        assertEquals(new ViewSize(426, 240), ViewMode.WIDE.size(1920, 1080));
        assertEquals(new ViewSize(426, 240), ViewMode.WIDE.size(1280, 720));
        assertEquals(new ViewSize(426, 240), ViewMode.WIDE.size(2400, 1080));
        assertEquals(new ViewSize(426, 240), ViewMode.WIDE.size(3440, 1440));
        assertEquals(new ViewSize(384, 240), ViewMode.WIDE.size(1280, 800));
        assertEquals(new ViewSize(399, 240), ViewMode.WIDE.size(1366, 821));
        assertEquals(new ViewSize(320, 240), ViewMode.WIDE.size(1024, 768));
        assertEquals(new ViewSize(320, 240), ViewMode.WIDE.size(1280, 1024));
        assertEquals(new ViewSize(320, 240), ViewMode.WIDE.size(1080, 2400));
    }

    /**
     * Test the borders on the screens of desktops.
     */
    @Test
    void testDesktops()
    {
        for (final int[] screen : DESKTOPS)
        {
            assertScreen(screen[0], screen[1]);
        }
    }

    /**
     * Test the borders on the screens of phones and tablets, landscape and portrait.
     */
    @Test
    void testPhones()
    {
        for (final int[] screen : PHONES)
        {
            assertScreen(screen[0], screen[1]);
            assertScreen(screen[1], screen[0]);
        }
    }

    /**
     * Test the borders at any size of a window, in steps of a few pixels.
     */
    @Test
    void testAnyWindow()
    {
        for (int width = SWEEP_MIN; width <= SWEEP_MAX; width += SWEEP_WIDTH_STEP)
        {
            for (int height = SWEEP_MIN; height <= SWEEP_MAX; height += SWEEP_HEIGHT_STEP)
            {
                for (final ViewMode mode : ViewMode.values())
                {
                    assertBorders(mode.size(width, height), width, height);
                }
            }
        }
    }

    /**
     * Test that the sizes are positive.
     */
    @Test
    void testRefused()
    {
        assertThrows(IllegalArgumentException.class, () -> ViewMode.WIDE.size(0, 1080));
        assertThrows(IllegalArgumentException.class, () -> ViewMode.WIDE.size(1920, 0));
        assertThrows(IllegalArgumentException.class, () -> new ViewSize(0, 240));
        assertThrows(IllegalArgumentException.class, () -> new ViewSize(320, -1));
    }
}
