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
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeSky;

/**
 * Test the picture of the start of the 12 stages of {@code original/screens} (280 x 208, built by the original line by
 * line, without sprite, object, water or panel, so drawn without the moon) against the picture drawn in the view of
 * the original, with the frame comparison of the engine: a pixel differs when one of its channels differs, and a stage
 * passes below {@value #LIMIT} of different pixels. World 2 is compared on the lines 20 to 191 only: the original leaves the others
 * black behind its panel (docs/reference/formats/copper.md, "Colours").
 * 
 * <p>
 * With the system property {@value #PICTURES} naming a folder, the test writes there the picture of each stage in the
 * views of the original, base and wide, and the map of the differences.
 * </p>
 */
final class StageScreensTest
{
    /** System property of the folder of the pictures. */
    static final String PICTURES = "lionheart.pictures";
    /** Highest share of different pixels. */
    private static final double LIMIT = 0.005;
    /** The screens of the original. */
    private static final Path SCREENS = Path.of("..", "original", "screens");
    /** The stages of the screens. */
    private static final String[] STAGES =
    {
        "1-1", "1-2", "1-3", "2-1", "2-2", "3-1", "3-2", "3-3", "4-1", "6-1", "7-1", "8-1"
    };
    /** First line compared in world 2. */
    private static final int WORLD_2_FIRST = 20;
    /** Last line compared in world 2. */
    private static final int WORLD_2_LAST = 191;
    /** First line of the hero in worlds 2 and 6 (copper.md, "Lines that lose their colours"). */
    private static final int HERO_LINE_HIGH = 17;

    /**
     * Get the first line of the hero of a stage, until the stage rules hold it.
     * 
     * @param stage The stage.
     * @return The line.
     */
    static int heroLine(String stage)
    {
        return stage.startsWith("2") || stage.startsWith("6") ? HERO_LINE_HIGH : Copper.HERO_LINE;
    }

    /**
     * Show the first colour of each entry of the sky: the screens of {@code original/screens} are built with it, as the
     * even steps of the original, also in the stages with the flag {@code INTERLACE}.
     * 
     * @param parts The theme of the stage.
     * @return The theme with a sky that does not alternate.
     */
    static ThemeParts firstColor(ThemeParts parts)
    {
        final ThemeSky sky = parts.sky();
        return new ThemeParts(new ThemeSky(sky.lines(), sky.first(), sky.second(), sky.mean(), sky.divisor(), false),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              parts.light(),
                              parts.flash());
    }

    /**
     * Remove the light of a theme: the moon is two sprites, fixed on the screen, that the screens of the original do
     * not have and that do not follow the picture of the original in a wider view.
     * 
     * @param parts The theme of the stage.
     * @return The theme without light.
     */
    static ThemeParts withoutLight(ThemeParts parts)
    {
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              null,
                              parts.flash());
    }

    /**
     * Show the theme as the screens of {@code original/screens} are built: the first colour of the sky
     * ({@link #firstColor(ThemeParts)}) and no sprite, so no moon ({@link #withoutLight(ThemeParts)}).
     * 
     * @param parts The theme of the stage.
     * @return The theme without alternation and without light.
     */
    private static ThemeParts screen(ThemeParts parts)
    {
        return withoutLight(firstColor(parts));
    }

    /**
     * Compare the start of a stage with its screen.
     * 
     * @param stage The stage.
     * @return The difference.
     * @throws IOException If a file cannot be read.
     */
    private static FrameDifference compare(String stage) throws IOException
    {
        final PixelBuffer reference;
        try (InputStream input = Files.newInputStream(SCREENS.resolve(stage.replace('-', '_') + ".png")))
        {
            reference = new PngDecoder().decode(input);
        }
        PixelBuffer mask = null;
        if (stage.startsWith("2"))
        {
            mask = new PixelBuffer(reference.getWidth(), reference.getHeight());
            for (int y = WORLD_2_FIRST; y <= WORLD_2_LAST; y++)
            {
                for (int x = 0; x < reference.getWidth(); x++)
                {
                    mask.setPixel(x, y, 0xFFFFFFFF);
                }
            }
        }
        final String folder = System.getProperty(PICTURES);
        final ViewSize size = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
        try (PictureRig rig = new PictureRig(stage,
                                             size,
                                             PictureOptions.ORIGINAL,
                                             heroLine(stage),
                                             StageScreensTest::screen,
                                             PictureHook.NONE))
        {
            final int[] pixels = rig.draw();
            final FrameComparison comparison = new FrameComparison(0, 0, 0, 255, LIMIT);
            final FrameDifference difference = comparison.compare(pixels, size.width(), size.height(), reference, mask);
            if (folder != null)
            {
                rig.write(Path.of(folder, stage + "-original.png"));
                final PixelBuffer map = comparison.difference(pixels, size.width(), size.height(), reference, mask);
                try (var output = Files.newOutputStream(Path.of(folder, stage + "-difference.png")))
                {
                    new com.b3dgs.lionengine.graphics.PngEncoder().encode(map, output);
                }
            }
            return difference;
        }
    }

    /**
     * Test each screen of the original.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testScreens() throws IOException
    {
        final StringBuilder report = new StringBuilder();
        boolean passed = true;
        for (final String stage : STAGES)
        {
            final FrameDifference difference = compare(stage);
            report.append(stage).append(' ').append(String.format("%.4f", Double.valueOf(difference.getShare())));
            report.append(' ').append(difference).append('\n');
            passed &= difference.passed();
        }
        System.out.println(report);
        assertTrue(passed, report::toString);
    }

    /**
     * Test that every screen of the original is compared.
     * 
     * @throws IOException If the folder cannot be read.
     */
    @Test
    void testEveryScreen() throws IOException
    {
        try (Stream<Path> screens = Files.list(SCREENS))
        {
            assertEquals(STAGES.length, screens.filter(path -> path.toString().endsWith(".png")).count());
        }
    }
}
