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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeSky;

/**
 * Test the picture of the start of the stages of {@code original/screens} in the base and wide views (requirements V1
 * to V3): where the larger view holds the whole picture of the original around the hero, at its place, it shows it
 * unchanged. A larger view kept inside the map is not compared: its layers stop with it while the camera of the original
 * goes on (owner, play of 1-1), so they differ from the original. The lines the original never made, above its clouds and
 * in world 2, are tested apart; the stages without a screen of the original are drawn by {@code scene.WideStagesTest}.
 * 
 * <p>
 * With the system property {@value StageScreensTest#PICTURES} naming a folder, the test writes there the picture of
 * each stage in the base and wide views and the mean time of a frame in each view ({@code timings.txt}).
 * </p>
 */
final class StageViewsTest
{
    /** The views of the test. */
    private static final ViewMode[] VIEWS =
    {
        ViewMode.ORIGINAL, ViewMode.BASE, ViewMode.WIDE
    };
    /** The stages. */
    private static final String[] STAGES =
    {
        "1-1", "1-2", "1-3", "2-1", "2-2", "2-3", "3-1", "3-2", "3-3", "4-1", "6-1", "7-1", "8-1", "d-1", "d-2"
    };
    /**
     * Least views compared: the others start at the left or the top of the map, where the view is kept from the first
     * column and line the original shows (docs/remake/views.md, "Left, top and right clamp of the view").
     */
    private static final int LEAST_COMPARED = 12;
    /** Highest share of the picture of the original that may differ inside a larger view. */
    private static final double LIMIT = 0.005;
    /** Lines of the clouds of 1-1, the six bands (copper.md, "Clouds"). */
    private static final int CLOUDS = 128;
    /** Vertical camera of 1-1 high over the ground: no tile on the first lines, the horizon at its highest line. */
    private static final int HIGH = 300;
    /** Lines the original shows in world 2 (camera-display.md): black below, behind its panel. */
    private static final int WORLD_2_LINES = 192;
    /** Mask of the colour of a pixel. */
    private static final int RGB = 0xFFFFFF;
    /** Frames measured by view. */
    private static final int FRAMES = 50;

    /**
     * Draw a stage in a view of the largest size of its mode, without its light: fixed on the screen, it does not
     * follow the picture of the original in a larger view (copper.md, "Position").
     * 
     * @param stage The stage.
     * @param mode The view.
     * @return The rig, the frame drawn.
     */
    private static PictureRig rig(String stage, ViewMode mode)
    {
        final ViewSize size = new ViewSize(mode.getMaxWidth(), mode.getHeight());
        return new PictureRig(stage,
                              size,
                              PictureOptions.DEFAULT,
                              StageScreensTest.heroLine(stage),
                              StageScreensTest::withoutLight,
                              PictureHook.NONE);
    }

    /**
     * Count the pixels of the picture of the original that differ inside a larger view.
     * 
     * @param original The pixels of the view of the original.
     * @param rig The rig of the larger view, its frame drawn.
     * @param pixels The pixels of the larger view.
     * @return The share of the pixels that differ, -1 if the view does not hold the picture of the original or is
     *         kept inside the map: its layers then follow the view, not the camera of the original.
     */
    private static double share(int[] original, PictureRig rig, int[] pixels)
    {
        final Copper copper = rig.getPicture().getCopper();
        final int x = rig.getCamera().getScreenX() + copper.getMargin() - copper.getLeft();
        final int y = rig.getCamera().getScreenY() + StageCamera.TOP - copper.getTop();
        final int width = copper.getWidth();
        final boolean inside = x >= 0 && x + PlayerView.ORIGINAL_WIDTH <= width;
        final boolean kept = x != rig.getCamera().getOriginX(rig.getView()) || y != rig.getCamera().getOriginY(rig.getView());
        if (!inside || kept || y < 0 || y + PlayerView.ORIGINAL_HEIGHT > copper.getHeight())
        {
            return -1.0;
        }
        int different = 0;
        for (int line = 0; line < PlayerView.ORIGINAL_HEIGHT; line++)
        {
            for (int column = 0; column < PlayerView.ORIGINAL_WIDTH; column++)
            {
                if (original[line * PlayerView.ORIGINAL_WIDTH + column] != pixels[(y + line) * width + x + column])
                {
                    different++;
                }
            }
        }
        return different / (double) original.length;
    }

    /**
     * Test the base and wide views of each stage.
     * 
     * @throws IOException If a picture or the times cannot be written.
     */
    @Test
    void testViews() throws IOException
    {
        final String folder = System.getProperty(StageScreensTest.PICTURES);
        final StringBuilder times = new StringBuilder("stage");
        for (final ViewMode mode : VIEWS)
        {
            times.append('\t').append(mode.name().toLowerCase(Locale.ROOT)).append(" ms");
        }
        times.append('\n');
        int compared = 0;
        for (final String stage : STAGES)
        {
            times.append(stage);
            int[] original = null;
            for (final ViewMode mode : VIEWS)
            {
                try (PictureRig rig = rig(stage, mode))
                {
                    final int[] pixels = rig.draw().clone();
                    final String name = stage + "-" + mode.name().toLowerCase(Locale.ROOT) + ".png";
                    if (original == null)
                    {
                        original = pixels;
                    }
                    else
                    {
                        final double share = share(original, rig, pixels);
                        assertTrue(share <= LIMIT, () -> name + ": " + share);
                        if (share >= 0.0)
                        {
                            compared++;
                        }
                    }
                    if (folder != null)
                    {
                        if (mode != ViewMode.ORIGINAL)
                        {
                            rig.write(Path.of(folder, name));
                        }
                        times.append('\t').append(String.format(Locale.ROOT, "%.3f", Double.valueOf(rig.time(FRAMES))));
                    }
                }
            }
            times.append('\n');
        }
        final int count = compared;
        assertTrue(count >= LEAST_COMPARED, () -> "Compared " + count);
        if (folder != null)
        {
            Files.writeString(Path.of(folder, "timings.txt"), times);
        }
    }

    /**
     * Test the sky above the last band of clouds in the base view of 1-1 ("What 240 lines ask for"): the original has
     * clouds up to the first line of its picture only; the lines above them show the sky of the theme, each of one
     * colour, neither a band repeated nor black.
     */
    @Test
    void testSkyAboveClouds()
    {
        try (PictureRig rig = rig("1-1", ViewMode.BASE))
        {
            final StageCamera camera = rig.getCamera();
            camera.start(camera.getScreenX(), HIGH);
            camera.snap(rig.getView(), StageCamera.MARGIN_TWO);
            final int[] pixels = rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            final int above = copper.getHorizon() + copper.getShiftY() - CLOUDS;
            assertEquals(copper.getFirst(0) + copper.getShiftY(), above, "the first line of the last band");
            assertEquals(camera.getOriginY(rig.getView()), above, "the lines of the view over the original");
            assertTrue(above > 0, () -> "Lines above the clouds " + above);

            final ThemeSky sky = ThemeParts.load(rig.getResources(), new ResourceKey("worlds/world-1/theme/1-1.json"))
                                           .sky();
            final int width = copper.getWidth();
            for (int line = 0; line < above; line++)
            {
                final int color = sky.color(Copper.SKY_LINE - copper.getHorizon() + line - above, SkyColor.MEAN);
                assertNotEquals(0, color);
                for (int column = 0; column < width; column++)
                {
                    assertEquals(color, pixels[line * width + column] & RGB, "Line " + line + " column " + column);
                }
            }
            int clouds = 0;
            for (int i = above * width; i < (above + CLOUDS) * width; i++)
            {
                clouds += (pixels[i] & RGB) == copper.getSky(i / width) ? 0 : 1;
            }
            assertTrue(clouds > 0, "the clouds are under them");
        }
    }

    /**
     * Test the lines 192 to 239 of world 2 in the base view ("What 240 lines ask for"): the original leaves them black
     * behind its panel; they show the tiles of the map, in the colours of the stage. So does the third cave.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "2-1", "2-2", "2-3"
    })
    void testWorld2FullHeight(String stage)
    {
        try (PictureRig rig = rig(stage, ViewMode.BASE))
        {
            final int[] pixels = rig.draw();
            final Copper copper = rig.getPicture().getCopper();
            final TileMap map = rig.getMap();
            final SpriteSheet sheet = map.getTileset().getSheet();
            final int[] registers = PictureSetup.getTileRegisters(rig.getResources(), map.getTileset().getId());
            final int size = map.getTileWidth();
            final int width = copper.getWidth();
            int drawn = 0;
            for (int line = WORLD_2_LINES; line < copper.getHeight(); line++)
            {
                for (int column = 0; column < width; column++)
                {
                    final int x = copper.getLeft() + column;
                    final int y = copper.getTop() + line;
                    final int tile = map.get(x / size, map.getHeight() - 1 - y / size);
                    int expected = 0;
                    if (tile != TileMap.EMPTY)
                    {
                        assertEquals(0, map.getOrientation(x / size, map.getHeight() - 1 - y / size));
                        final int pixel = sheet.getImage()
                                               .getPixel(sheet.getCellX(tile) + x % size, sheet.getCellY(tile) + y % size);
                        final int register = pixel >>> 24 == 0 ? 0 : find(registers, pixel & RGB);
                        expected = register == 0 ? 0 : copper.getForeground(line, register);
                    }
                    assertEquals(expected, pixels[line * width + column] & RGB, "Line " + line + " column " + column);
                    drawn += expected == 0 ? 0 : 1;
                }
            }
            final int shown = drawn;
            assertTrue(shown > width * (copper.getHeight() - WORLD_2_LINES) / 4, () -> "Pixels drawn " + shown);
        }
    }

    /**
     * Find the register of a colour.
     * 
     * @param registers The colours of the registers.
     * @param color The colour, {@code 0xRRGGBB}.
     * @return The first register of the colour, 0 for black.
     */
    private static int find(int[] registers, int color)
    {
        for (int i = 0; i < registers.length; i++)
        {
            if (registers[i] == color)
            {
                return i;
            }
        }
        throw new AssertionError("No register of " + Integer.toHexString(color));
    }
}
