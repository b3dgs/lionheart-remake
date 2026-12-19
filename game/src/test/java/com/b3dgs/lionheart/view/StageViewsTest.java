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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/**
 * Test the picture of the start of the stages of {@code original/screens} in the base and wide views (requirements V1
 * to V3): where the larger view holds the whole picture of the original around the hero, at its place, it shows it
 * unchanged. A larger view kept inside the map is not compared: its layers stop with it while the camera of the original
 * goes on (owner, play of 1-1), so they differ from the original.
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
        "1-1", "1-2", "1-3", "2-1", "2-2", "3-1", "3-2", "3-3", "4-1", "6-1", "7-1", "8-1"
    };
    /** Highest share of the picture of the original that may differ inside a larger view. */
    private static final double LIMIT = 0.005;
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
        final boolean kept = x != StageCamera.getOriginX(rig.getView()) || y != rig.getCamera().getOriginY(rig.getView());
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
        assertTrue(count > STAGES.length, () -> "Compared " + count);
        if (folder != null)
        {
            Files.writeString(Path.of(folder, "timings.txt"), times);
        }
    }
}
