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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the moon of 1-1 drawn in the view of the original (docs/reference/formats/copper.md, "Moon" and "Position"): two
 * sprites side by side, columns 169 to 200 (a hardware sprite is shown 1 pixel right of its coordinate), lines 18 to 49, fixed on the screen, behind both playfields, its colours
 * one step away from the sky, as in {@code original/screenshots/stage1_start.png}.
 */
final class StageLightTest
{
    /** Screenshot of the start of 1_1, PAL with borders, two pixels by pixel of the view. */
    private static final Path SCREENSHOT = Path.of("..", "original", "screenshots", "stage1_start.png");
    /** Column of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_X = 40;
    /** Line of the view in the screenshot, in pixels of the view. */
    private static final int SCREENSHOT_Y = 38;
    /** First column of the moon (copper.md, "Position"). */
    private static final int LEFT = 169;
    /** Last column of the moon. */
    private static final int RIGHT = 200;
    /** First line of the moon. */
    private static final int TOP = 18;
    /** Last line of the moon: its lower edge. */
    private static final int BOTTOM = 49;
    /** Column of the pixel compared with the screenshot, in the part of the moon not hidden at the start. */
    private static final int PIXEL_X = 181;
    /** Line of the pixel compared with the screenshot. */
    private static final int PIXEL_Y = 45;
    /** The picture of the moon. */
    private static final Path MOON = Path.of("src", "main", "resources", "panel", "moon.png");
    /** Line of the screenshot where the moon is measured (copper.md, "Position"). */
    private static final int SCREENSHOT_LINE = 48;
    /** Column of the sky on that line of the screenshot. */
    private static final int SKY_X = 150;
    /** Entry of the sky far below the moon, for colours that differ from the sky behind it. */
    private static final int FAR = 150;
    /** One step of colour of the Amiga, on 8 bits. */
    private static final int STEP = 17;
    /** Mask of a channel. */
    private static final int CHANNEL = 0xFF;
    /** Bits of a channel. */
    private static final int BITS = 8;
    /** Number of the channels compared. */
    private static final int CHANNELS = 3;
    /** Mask of the colour. */
    private static final int RGB = 0xFFFFFF;
    /** Middle of the view of the original. */
    private static final int MIDDLE = PlayerView.ORIGINAL_WIDTH / 2;
    /** Distance of the middle of the moon from the middle of the view (copper.md, "Position"). */
    private static final int MOON_MIDDLE = 45;
    /** Half the width of the moon. */
    private static final int HALF = 16;
    /** A wider view. */
    private static final int WIDE = 400;

    /**
     * Remove the light of a theme, its sky shown with its first colour as with the light.
     * 
     * @param parts The theme.
     * @return The theme without light.
     */
    private static ThemeParts dark(ThemeParts parts)
    {
        return StageScreensTest.withoutLight(StageScreensTest.firstColor(parts));
    }

    /**
     * Give the light of a theme colours far down the sky, that differ from the sky behind it, the sky shown with its
     * first colour.
     * 
     * @param parts The theme.
     * @return The theme.
     */
    private static ThemeParts bright(ThemeParts parts)
    {
        final ThemeParts first = StageScreensTest.firstColor(parts);
        final ThemeLight light = parts.light();
        final int[] offsets = new int[light.offsets().length];
        Arrays.fill(offsets, FAR);
        return new ThemeParts(first.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              new ThemeLight(light.image(), light.x(), light.line(), light.sources(), offsets),
                              parts.flash());
    }

    /**
     * Draw the start of 1-1 in the view of the original.
     * 
     * @param light {@code true} with the moon in colours far from the sky, {@code false} without moon.
     * @return The pixels.
     */
    private static int[] draw(boolean light)
    {
        final ViewSize size = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
        try (PictureRig rig = new PictureRig("1-1",
                                             size,
                                             PictureOptions.ORIGINAL,
                                             Copper.HERO_LINE,
                                             light ? StageLightTest::bright : StageLightTest::dark,
                                             PictureHook.NONE))
        {
            return rig.draw();
        }
    }

    /**
     * Get the largest difference of a channel between two colours.
     * 
     * @param first The first colour.
     * @param second The second colour.
     * @return The difference.
     */
    private static int distance(int first, int second)
    {
        int largest = 0;
        for (int i = 0; i < CHANNELS; i++)
        {
            final int shift = i * BITS;
            largest = Math.max(largest, Math.abs((first >>> shift & CHANNEL) - (second >>> shift & CHANNEL)));
        }
        return largest;
    }

    /**
     * Test the place of the moon, drawn with colours far from the sky: each pixel it changes is an opaque pixel of
     * {@code panel/moon.png} placed with its top left at column 169, line 18, so its lower edge is the line 49; nothing
     * changes below. Some of its pixels are hidden by the playfields at the start (a tree, a cloud, the ground).
     * 
     * @throws IOException If the picture cannot be read.
     */
    @Test
    void testPlace() throws IOException
    {
        final PixelBuffer moon;
        try (InputStream input = Files.newInputStream(MOON))
        {
            moon = new PngDecoder().decode(input);
        }
        final int[] lit = draw(true);
        final int[] dark = draw(false);
        final int width = PlayerView.ORIGINAL_WIDTH;
        int changed = 0;
        int lowest = 0;
        for (int y = 0; y < PlayerView.ORIGINAL_HEIGHT; y++)
        {
            for (int x = 0; x < width; x++)
            {
                if ((lit[y * width + x] & RGB) != (dark[y * width + x] & RGB))
                {
                    changed++;
                    lowest = Math.max(lowest, y);
                    assertTrue(x >= LEFT && x <= RIGHT && y >= TOP && y <= BOTTOM, x + ", " + y);
                    assertNotEquals(0, moon.getPixel(x - LEFT, y - TOP) & RGB, x + ", " + y);
                }
            }
        }
        int opaque = 0;
        for (int y = 0; y < moon.getHeight(); y++)
        {
            for (int x = 0; x < moon.getWidth(); x++)
            {
                opaque += (moon.getPixel(x, y) & RGB) == 0 ? 0 : 1;
            }
        }

        assertEquals(BOTTOM, TOP + moon.getHeight() - 1);
        assertTrue(lowest >= BOTTOM - 1, String.valueOf(lowest));
        assertTrue(changed > 0 && changed < opaque, changed + " of " + opaque);
    }

    /**
     * Test the colour of the moon against the sky behind it, at a place not hidden at the start: one step of colour,
     * as on {@code original/screenshots/stage1_start.png} (copper.md, "Position": sky {@code ee3388}, moon
     * {@code ee3399} on the line 48). The screenshot is not compared pixel by pixel: its sky is at another height.
     * 
     * @throws IOException If the screenshot cannot be read.
     */
    @Test
    void testScreenshot() throws IOException
    {
        final PixelBuffer screenshot;
        try (InputStream input = Files.newInputStream(SCREENSHOT))
        {
            screenshot = new PngDecoder().decode(input);
        }
        final int moon = screenshot.getPixel(2 * (SCREENSHOT_X + PIXEL_X), 2 * (SCREENSHOT_Y + SCREENSHOT_LINE)) & RGB;
        final int sky = screenshot.getPixel(2 * (SCREENSHOT_X + SKY_X), 2 * (SCREENSHOT_Y + SCREENSHOT_LINE)) & RGB;

        assertEquals(STEP, distance(moon, sky));

        final ViewSize size = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
        final int[] lit;
        try (PictureRig rig = new PictureRig("1-1",
                                             size,
                                             PictureOptions.ORIGINAL,
                                             Copper.HERO_LINE,
                                             StageScreensTest::firstColor,
                                             PictureHook.NONE))
        {
            lit = rig.draw();
        }
        final int[] dark = draw(false);
        final int pixel = PIXEL_Y * PlayerView.ORIGINAL_WIDTH + PIXEL_X;

        assertEquals(STEP, distance(lit[pixel] & RGB, dark[pixel] & RGB));
    }

    /**
     * Test that the moon is fixed on the screen: its middle 45 pixels right of the middle of the view, in the view of
     * the original and in a wider one.
     */
    @Test
    void testFixed()
    {
        final ThemeLight light = new ThemeLight("panel/moon.png", LEFT, TOP, new int[0], new int[0]);

        assertEquals(LEFT, StagePicture.getLightX(light, PlayerView.ORIGINAL_WIDTH));
        assertEquals(MIDDLE + MOON_MIDDLE, StagePicture.getLightX(light, PlayerView.ORIGINAL_WIDTH) + HALF);
        assertEquals(WIDE / 2 + MOON_MIDDLE, StagePicture.getLightX(light, WIDE) + HALF);
    }
}
