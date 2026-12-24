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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test that the layers follow the view as it is shown, never the hero: when the view is kept inside the map (a side
 * or the bottom of the map in a view larger than the original), the camera of the logic still follows the hero, but
 * the layers stop with the view; and the column of the 2.5D ground at the left of a wide view (copper.md, "Marsh and
 * lava").
 */
final class StageParallaxTest
{
    /** Width of the map, in pixels. */
    private static final int WIDTH = 2000;
    /** Height of the map, in pixels. */
    private static final int HEIGHT = 1000;
    /** A line of the camera of the logic far from the top and the bottom. */
    private static final int MIDDLE_Y = 300;
    /** A column of the camera of the logic far from the sides. */
    private static final int MIDDLE_X = 500;
    /** Lines of the camera of the logic that move the horizon of the example by 2, its divisor being 4. */
    private static final int FREE = 8;
    /** Width of the picture of the marsh of world 1, pixels. */
    private static final int MARSH = 640;

    /**
     * Place the view at the camera of the logic and compute the lines of its picture, as the picture of a stage does.
     * 
     * @param camera The camera.
     * @param view The view.
     * @param parts The theme.
     * @param x The horizontal camera of the logic.
     * @param y The vertical camera of the logic.
     * @return The lines.
     */
    private static Copper compute(StageCamera camera, PlayerView view, ThemeParts parts, int x, int y)
    {
        camera.start(x, y);
        camera.place(view, StageCamera.MARGIN_TWO);
        final Copper copper = new Copper(parts, WIDTH, HEIGHT, view.getWidth(), view.getHeight(), Copper.HERO_LINE);
        copper.compute(view.getPixelLeft(1.0),
                       HEIGHT - view.getPixelTop(1.0),
                       camera.getOriginX(view),
                       camera.getOriginY(view),
                       SkyColor.FIRST,
                       new LayerCounters(parts.layers()),
                       null);
        return copper;
    }

    /**
     * Create the wide view of a frame of 1280 x 720.
     * 
     * @return The view, 426 x 240.
     */
    private static PlayerView wide()
    {
        return new PlayerView(0, ViewMode.WIDE.size(1280, 720));
    }

    /**
     * Test the left and the right side of the map: the camera of the logic moves, the view and its layers do not; the
     * view starts at the first column the original shows, the margin, and ends at the last one.
     */
    @Test
    void testSides()
    {
        final ThemeParts parts = ThemeExample.load();
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        final PlayerView view = wide();
        final int locked = StageCamera.getShiftX(view) - StageCamera.MARGIN_TWO;
        final int left = compute(camera, view, parts, 0, MIDDLE_Y).getLayersX();
        for (int x = 1; x < StageCamera.getShiftX(view); x++)
        {
            final Copper copper = compute(camera, view, parts, x, MIDDLE_Y);
            assertEquals(StageCamera.MARGIN_TWO, view.getPixelLeft(1.0), "the first column the original shows");
            assertEquals(left, copper.getLayersX(), "Camera " + x);
        }
        final int right = camera.getRightLimit();
        final int last = compute(camera, view, parts, right, MIDDLE_Y).getLayersX();
        final int end = WIDTH - view.getWidth();
        for (int x = right - 1; x > end + locked; x--)
        {
            final Copper copper = compute(camera, view, parts, x, MIDDLE_Y);
            assertEquals(end, view.getPixelLeft(1.0));
            assertEquals(last, copper.getLayersX(), "Camera " + x);
        }

        assertEquals(MIDDLE_X, compute(camera, view, parts, MIDDLE_X, MIDDLE_Y).getLayersX());
        assertEquals(MIDDLE_X + 1, compute(camera, view, parts, MIDDLE_X + 1, MIDDLE_Y).getLayersX());
    }

    /**
     * Test the bottom of the map, the hero jumping there: the camera of the logic moves, the view, the horizon and the
     * lines of the layers do not.
     */
    @Test
    void testBottom()
    {
        final ThemeParts parts = ThemeExample.load();
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        final PlayerView view = wide();
        final int lower = camera.getLowerLimit();
        final Copper bottom = compute(camera, view, parts, MIDDLE_X, lower);
        final int horizon = bottom.getHorizon();
        final int first = bottom.getFirst(0) + bottom.getShiftY();
        final int locked = view.getHeight() - PlayerView.ORIGINAL_HEIGHT - camera.getOriginY(view);
        for (int y = lower - 1; y > lower - locked; y--)
        {
            final Copper copper = compute(camera, view, parts, MIDDLE_X, y);
            assertEquals(HEIGHT - view.getHeight(), HEIGHT - view.getPixelTop(1.0));
            assertEquals(horizon, copper.getHorizon(), "Camera " + y);
            assertEquals(first, copper.getFirst(0) + copper.getShiftY(), "Camera " + y);
        }

        final int free = lower - locked - FREE;
        assertNotEquals(compute(camera, view, parts, MIDDLE_X, free).getHorizon(),
                        compute(camera, view, parts, MIDDLE_X, free - FREE).getHorizon());
    }

    /**
     * Test the column of a line of the 2.5D ground at the left of the view: the column of the original in its view,
     * one repetition of the line further right ({@code period / 2}) where a wider view starts left of the picture.
     */
    @Test
    void testGround()
    {
        assertEquals(80, StagePicture.getGroundRepeat(161, MARSH));
        assertEquals(270, StagePicture.getGroundRepeat(541, MARSH));
        assertEquals(MARSH, StagePicture.getGroundRepeat(2000, MARSH));
        assertEquals(1, StagePicture.getGroundRepeat(1, MARSH));

        assertEquals(30, StagePicture.getGroundStart(30, 0, 80));
        assertEquals(0, StagePicture.getGroundStart(78, 78, 80));
        assertEquals(32, StagePicture.getGroundStart(30, 78, 80));
        assertEquals(197, StagePicture.getGroundStart(5, 78, 270));
        assertEquals(79, StagePicture.getGroundStart(5, 166, 80));
    }
}
