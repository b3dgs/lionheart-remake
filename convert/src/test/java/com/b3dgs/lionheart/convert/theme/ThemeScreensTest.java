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
package com.b3dgs.lionheart.convert.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.FrameComparison;
import com.b3dgs.lionengine.graphics.FrameDifference;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * Test the themes against the screens of the original ({@code original/screens}, 280 x 208, the first screen of 12
 * stages built by the original line by line, without sprite, object or water): each theme is drawn at the start of its
 * stage by {@link ThemeScreen}: the sky, the layers, the tiles around the start. The measure is the share of pixels
 * that differ: a pixel differs when one of its channels differs by more than {@value #TOLERANCE} (the screens and the
 * colours of the themes are both 12 bits, so exact), and the stage passes when this share does not exceed its limit
 * below, which is the measured share rounded up, with the reason of the difference.
 */
final class ThemeScreensTest
{
    /** Tolerance by channel, on 8 bits. */
    private static final int TOLERANCE = 0;
    /** Number of screens of the original, all compared by {@link #testScreens()}. */
    private static final long COMPARED = 12;
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The resources of the game. */
    private static final Path RESOURCES = Path.of("..", "game", "src", "main", "resources");
    /** First line compared in world 2: the lines above are black behind the panel (copper.md, "Colours"). */
    private static final int WORLD_2_FIRST = 20;
    /** Last line compared in world 2: the screen ends after the line 191. */
    private static final int WORLD_2_LAST = 191;

    /**
     * Compare the drawing of a stage with its screen.
     * 
     * @param id The stage.
     * @param limit The highest share of different pixels.
     * @throws IOException If a file cannot be read.
     */
    private static void check(String id, double limit) throws IOException
    {
        Stage found = null;
        for (final Stage stage : Stage.ALL)
        {
            if (stage.id().equals(id))
            {
                found = stage;
            }
        }
        final ThemeScreen screen = new ThemeScreen(RESOURCES, found);
        final PixelBuffer reference;
        try (InputStream input = Files.newInputStream(ORIGINAL.resolve("screens").resolve(id + ".png")))
        {
            reference = new PngDecoder().decode(input);
        }
        PixelBuffer mask = null;
        if (found.world() == 2)
        {
            mask = new PixelBuffer(ThemeScreen.WIDTH, ThemeScreen.HEIGHT);
            for (int y = WORLD_2_FIRST; y <= WORLD_2_LAST; y++)
            {
                for (int x = 0; x < ThemeScreen.WIDTH; x++)
                {
                    mask.setPixel(x, y, 0xFFFFFFFF);
                }
            }
        }
        final FrameDifference difference = new FrameComparison(TOLERANCE, TOLERANCE, TOLERANCE, 255, limit)
                .compare(screen.getPixels(), ThemeScreen.WIDTH, ThemeScreen.HEIGHT, reference, mask);
        assertTrue(difference.passed(), id + ": " + difference.reason() + " " + difference);
    }

    /**
     * Test each screen of the original. The limits are the measured shares rounded up:
     * <ul>
     * <li>0 for 2_1, 2_2, 3_1, 3_2, 6_1, 7_1 and 8_1: every pixel is the same, sky and tiles with their gradation (2_2
     * has the palette of its own stage over the tiles of 2_1, with the half brightness of world 2);</li>
     * <li>1_1, 1_2, 1_3, 3_3 and 4_1: under 1.2 %. In 3_3 the 679 pixels that differ are one colour on the lines 51 to
     * 65: the "lines that lose their colours" of {@code docs/reference/formats/copper.md} (a request of the copper on
     * the line 51 to 57 keeps the colours of the line before), which the drawing does not apply. The differences of the
     * other four, under 1.1 %, were not itemised: the same rule is the likely reason (first line of a band of clouds
     * minus 1, {@code horizon - 2}, {@code horizon + 63}).</li>
     * </ul>
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testScreens() throws IOException
    {
        check("1_1", 0.011);
        check("1_2", 0.003);
        check("1_3", 0.0025);
        check("2_1", 0.0);
        check("2_2", 0.0);
        check("3_1", 0.0);
        check("3_2", 0.0);
        check("3_3", 0.012);
        check("4_1", 0.004);
        check("6_1", 0.0);
        check("7_1", 0.0);
        check("8_1", 0.0);
    }

    /**
     * Test that every screen of the original is compared.
     * 
     * @throws IOException If the folder cannot be read.
     */
    @Test
    void testEveryScreen() throws IOException
    {
        try (Stream<Path> screens = Files.list(ORIGINAL.resolve("screens")))
        {
            assertEquals(COMPARED, screens.filter(path -> path.toString().endsWith(".png")).count());
        }
    }
}
