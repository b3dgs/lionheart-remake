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
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the layers of the backgrounds in the views taller and wider than the original: the pictures repeated by whole
 * periods of their scroll, the stars of 4-1 anchored on the horizon.
 */
final class WideLayersTest
{
    /** Least number of the layers of the playfields drawn by a wrap, in every theme. */
    private static final int LAYERS = 36;
    /** The resources of the sources. */
    private static final Path RESOURCES = Path.of("src/main/resources");
    /** The stage of the lava. */
    private static final String LAVA = "4-1";
    /** Index of the stars in the layers of 4-1. */
    private static final int STARS = 0;
    /** Index of the far mountains in the layers of 4-1. */
    private static final int FAR = 1;
    /** Index of the near mountains in the layers of 4-1. */
    private static final int NEAR = 2;
    /** Wrap of the mountains of 4-1 (copper.md, "Layers, from top to bottom"). */
    private static final int MOUNTAINS_WRAP = 256;
    /** Width of the pictures of the mountains of 4-1. */
    private static final int MOUNTAINS_WIDTH = 576;
    /** Rows of the picture of the stars of 4-1. */
    private static final int STARS_ROWS = 128;
    /** A camera beyond the map, kept at its limit. */
    private static final int FAR_AWAY = 100_000;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /** Shift of the alpha of a pixel. */
    private static final int ALPHA = 24;

    /**
     * Create the rig of 4-1 in a view of the largest size of its mode, without its light, the camera at a place of
     * the map.
     *
     * @param mode The view.
     * @param x The horizontal camera, kept in the limits.
     * @param y The vertical camera, kept in the limits.
     * @return The rig, drawn.
     */
    private static PictureRig lava(ViewMode mode, int x, int y)
    {
        final PictureRig rig = new PictureRig(LAVA,
                                              new ViewSize(mode.getMaxWidth(), mode.getHeight()),
                                              PictureOptions.DEFAULT,
                                              Copper.HERO_LINE,
                                              StageScreensTest::withoutLight,
                                              PictureHook.NONE);
        rig.getCamera().start(x, y);
        rig.getCamera().snap(rig.getView(), StageCamera.MARGIN_TWO);
        return rig;
    }

    /**
     * Read a picture of the sources.
     *
     * @param file The file, from the resources.
     * @return Its pixels.
     * @throws IOException If it cannot be read.
     */
    private static PixelBuffer picture(Path file) throws IOException
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return new PngDecoder().decode(input);
        }
    }

    /**
     * The repetition of a layer is the largest multiple of its wrap that the picture holds.
     */
    @Test
    void testLayerRepeat()
    {
        assertEquals(512, LayerDrawing.getLayerRepeat(MOUNTAINS_WIDTH, MOUNTAINS_WRAP), "the mountains of 4-1");
        assertEquals(480, LayerDrawing.getLayerRepeat(480, 160), "the mountains of 1-1");
        assertEquals(320, LayerDrawing.getLayerRepeat(320, 0), "the stars of 4-1, without wrap");
        assertEquals(100, LayerDrawing.getLayerRepeat(100, 256), "a picture narrower than its wrap");
    }

    /**
     * A picture aligned on the bottom keeps its bottom on the last line of its layer, also when the layer is taller
     * than it: the lines above it are left to the sky.
     */
    @Test
    void testBottomRow()
    {
        assertEquals(61, LayerDrawing.getBottomRow(STARS_ROWS, 67), "from the top of the view at the bottom of 4-1");
        assertEquals(0, LayerDrawing.getBottomRow(STARS_ROWS, STARS_ROWS), "the horizon at its highest, original");
        assertEquals(-23, LayerDrawing.getBottomRow(STARS_ROWS, 151), "the horizon at its highest, taller view");
    }

    /**
     * Each picture of a layer of a playfield of every theme (the sprites of the ride are not repeated) repeats by its
     * wrap over the columns it is drawn from: a wider view shows no seam where the picture starts again.
     *
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testPicturesRepeatByWrap() throws IOException
    {
        final Resources resources = Game.createResources();
        final List<Path> themes;
        try (Stream<Path> walk = Files.walk(RESOURCES.resolve("worlds")))
        {
            themes = walk.filter(file -> file.getParent().endsWith("theme") && file.toString().endsWith(".json"))
                         .filter(file -> !file.getFileName().toString().startsWith("provenance"))
                         .sorted()
                         .toList();
        }
        int checked = 0;
        for (final Path theme : themes)
        {
            final String key = RESOURCES.relativize(theme).toString().replace('\\', '/');
            final ThemeParts parts = ThemeParts.load(resources, new ResourceKey(key));
            if (parts.layers() == null)
            {
                continue;
            }
            for (final ThemeLayer layer : parts.layers().list())
            {
                if (layer.playfield() != 0
                    && layer.image() != null
                    && layer.bands().isEmpty()
                    && layer.scroll().wrap() > 0)
                {
                    checked += checkPeriodic(theme.resolveSibling(layer.image()), layer.scroll().wrap(), key);
                }
            }
        }
        final int count = checked;
        assertTrue(count >= LAYERS, () -> "Layers checked " + count);
    }

    /**
     * Check that the columns of a picture up to its repetition repeat by a wrap.
     *
     * @param file The picture.
     * @param wrap The wrap.
     * @param theme The theme, for the message.
     * @return 1.
     * @throws IOException If the picture cannot be read.
     */
    private static int checkPeriodic(Path file, int wrap, String theme) throws IOException
    {
        final PixelBuffer image = picture(file);
        final int repeat = LayerDrawing.getLayerRepeat(image.getWidth(), wrap);
        for (int x = wrap; x < repeat; x++)
        {
            for (int y = 0; y < image.getHeight(); y++)
            {
                assertEquals(image.getPixel(x - wrap, y), image.getPixel(x, y), theme + " " + file + " " + x + "," + y);
            }
        }
        return 1;
    }

    /**
     * In the taller views, each line of the mountains of 4-1 repeats by their wrap across the whole view: no seam 64
     * columns from the left, where a picture of 576 columns started again after 576 instead of 512.
     *
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(value = ViewMode.class, names =
    {
        "BASE", "WIDE"
    })
    void testLavaMountains(ViewMode mode)
    {
        try (PictureRig rig = lava(mode, 0, 0))
        {
            final int[] pixels = rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            final int width = copper.getWidth();
            final int first = copper.getFirst(FAR) + copper.getShiftY();
            final int end = copper.getEnd(NEAR) + copper.getShiftY();
            assertEquals(copper.getEnd(FAR), copper.getFirst(NEAR), "the near mountains under the far ones");
            assertTrue(first > 0 && end <= copper.getHeight(), () -> "Mountains " + first + " to " + end);
            for (int line = first; line < end; line++)
            {
                for (int column = 0; column + MOUNTAINS_WRAP < width; column++)
                {
                    final int at = line * width + column;
                    assertEquals(pixels[at] & RGB,
                                 pixels[at + MOUNTAINS_WRAP] & RGB,
                                 "Line " + line + " column " + column);
                }
            }
        }
    }

    /**
     * In the taller views, the stars of 4-1 are anchored on the horizon: at the bottom of the map their rows go on above
     * the line 0 of the original up to the top line of the view, and with the horizon at its highest their bottom stays
     * on the horizon, the lines above the picture left to the colour of the sky (owner).
     *
     * @param mode The view.
     * @throws IOException If the picture cannot be read.
     */
    @ParameterizedTest
    @EnumSource(value = ViewMode.class, names =
    {
        "BASE", "WIDE"
    })
    void testLavaStarsOnHorizon(ViewMode mode) throws IOException
    {
        try (PictureRig rig = lava(mode, 0, FAR_AWAY))
        {
            rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            assertTrue(copper.getShiftY() > 0, "a taller view");
            assertEquals(0, copper.getFirst(STARS) + copper.getShiftY(), "the stars from the top of the view");
            assertTrue(copper.getHorizon() + copper.getShiftY() < STARS_ROWS, "the picture covers them");
        }
        final PixelBuffer stars = picture(RESOURCES.resolve("worlds/world-4/theme/4-1-stars.png"));
        try (PictureRig rig = lava(mode, 0, 0))
        {
            final int[] pixels = rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            final int width = copper.getWidth();
            final int span = copper.getHorizon() + copper.getShiftY();
            assertTrue(span > STARS_ROWS, () -> "Lines of the stars " + span);
            final ThemeLayer layer = ThemeParts.load(rig.getResources(),
                                                     new ResourceKey("worlds/world-4/theme/4-1.json"))
                                               .layers()
                                               .list()
                                               .get(STARS);
            final int origin = layer.scroll().origin() - copper.getShiftX();
            final int above = span - STARS_ROWS;
            int shown = 0;
            for (int line = 0; line < span; line++)
            {
                for (int column = 0; column < width; column++)
                {
                    final boolean star = line >= above
                                         && stars.getPixel(Math.floorMod(origin + column, stars.getWidth()),
                                                           line - above)
                                            >>> ALPHA != 0;
                    final int pixel = pixels[line * width + column] & RGB;
                    if (star)
                    {
                        shown += pixel == copper.getSky(line) ? 0 : 1;
                    }
                    else
                    {
                        assertEquals(copper.getSky(line), pixel, "Line " + line + " column " + column);
                    }
                }
            }
            final int count = shown;
            assertTrue(count > 0, "the stars are drawn");
            for (int column = 0; column < width; column++)
            {
                if (stars.getPixel(Math.floorMod(origin + column, stars.getWidth()), STARS_ROWS - 1) >>> ALPHA != 0)
                {
                    assertNotEquals(copper.getSky(span - 1),
                                    pixels[(span - 1) * width + column] & RGB,
                                    "A star of the last row on the line above the horizon");
                }
            }
        }
    }
}
