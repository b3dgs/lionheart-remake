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

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeLight;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test {@link StagePicture} on the start of the stage 1-1 in the view of the original: the hook of the objects and of
 * the hero in the drawing order, and the water and the light of {@link ThemeExample} added to its theme.
 */
final class StagePictureTest
{
    /** The stage drawn. */
    private static final String STAGE = "1-1";
    /** The size of the view of the original. */
    private static final ViewSize SIZE = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
    /** Lines of the surface under the top of the view. */
    private static final int SURFACE = 100;

    /**
     * Draw the stage after one step.
     * 
     * @param change The change of its theme.
     * @param hook The drawing of the objects and of the hero.
     * @param surface {@code true} to put the surface of the water {@value #SURFACE} lines under the top of the view.
     * @return The pixels of the frame.
     */
    private static int[] draw(UnaryOperator<ThemeParts> change, PictureHook hook, boolean surface)
    {
        try (PictureRig rig = new PictureRig(STAGE, SIZE, PictureOptions.DEFAULT, Copper.HERO_LINE, change, hook))
        {
            if (surface)
            {
                rig.getPicture()
                   .getWater()
                   .setRestLine(rig.getCamera().getScreenY() + StageCamera.TOP + SURFACE);
            }
            rig.getPicture().step();
            return rig.draw().clone();
        }
    }

    /**
     * Get the theme with the water of the example.
     * 
     * @param parts The theme of the stage.
     * @return The theme with water.
     */
    private static ThemeParts water(ThemeParts parts)
    {
        return water(parts, ThemeExample.load().water().wobble());
    }

    /**
     * Get the theme with the water of the example, with or without wobble.
     * 
     * @param parts The theme of the stage.
     * @param wobble {@code true} if the lines under the surface wobble.
     * @return The theme with water.
     */
    private static ThemeParts water(ThemeParts parts, boolean wobble)
    {
        final ThemeWater water = ThemeExample.load().water();
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              new ThemeWater(water.line(),
                                             water.shift(),
                                             0,
                                             water.color(),
                                             water.fade(),
                                             water.surface(),
                                             water.steps(),
                                             wobble,
                                             false,
                                             water.margin()),
                              parts.light());
    }

    /**
     * Get the theme with the light of the example.
     * 
     * @param parts The theme of the stage.
     * @return The theme with the light.
     */
    private static ThemeParts light(ThemeParts parts)
    {
        final ThemeLight light = ThemeExample.load().light();
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              null,
                              light);
    }

    /**
     * Count the pixels that differ in a rectangle.
     * 
     * @param a The first frame.
     * @param b The second frame.
     * @param x The left column.
     * @param y The top line.
     * @param width The width.
     * @param height The height.
     * @return The number of pixels that differ.
     */
    private static int count(int[] a, int[] b, int x, int y, int width, int height)
    {
        int count = 0;
        for (int j = y; j < y + height; j++)
        {
            for (int i = x; i < x + width; i++)
            {
                if (a[j * SIZE.width() + i] != b[j * SIZE.width() + i])
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Test that the hook draws the objects, then the hero, once each frame.
     */
    @Test
    void testHook()
    {
        final List<Integer> layers = new ArrayList<>();
        draw(UnaryOperator.identity(), (commands, frame, layer) -> layers.add(Integer.valueOf(layer)), false);

        assertEquals(List.of(Integer.valueOf(StagePicture.LAYER_OBJECTS), Integer.valueOf(StagePicture.LAYER_HERO)),
                     layers);
        assertTrue(StagePicture.LAYER_TILES < StagePicture.LAYER_OBJECTS);
        assertTrue(StagePicture.LAYER_HERO < StagePicture.LAYER_WAVES);
    }

    /**
     * Test the water: nothing changes above the waves, the waves are drawn from {@value StagePicture#WAVE_TOP} lines
     * under the wave line (the surface of camera-display.md, measured from the camera of the original), most of the
     * picture changes from 17 lines under the wave line.
     */
    @Test
    void testWater()
    {
        final int[] dry = draw(UnaryOperator.identity(), PictureHook.NONE, false);
        final int[] wet = draw(StagePictureTest::water, PictureHook.NONE, true);
        final int waves = SURFACE + StagePicture.WAVE_TOP;
        final int under = SURFACE + WaterLevel.DRAWN;

        assertEquals(0, count(dry, wet, 0, 0, SIZE.width(), waves));
        assertTrue(count(dry, wet, 0, waves, SIZE.width(), StagePicture.WAVE_HEIGHT) > 0);
        final int area = SIZE.width() * (SIZE.height() - under);
        final int changed = count(dry, wet, 0, under, SIZE.width(), SIZE.height() - under);
        assertTrue(changed > area / 2, changed + " of " + area);
    }

    /**
     * Test the light: drawn at its place in the picture of the original, nothing changed elsewhere.
     */
    @Test
    void testLight()
    {
        final int[] dark = draw(StageScreensTest::withoutLight, PictureHook.NONE, false);
        final int[] lit = draw(StagePictureTest::light, PictureHook.NONE, false);
        final ThemeLight light = ThemeExample.load().light();
        final int size = 32;

        final int inside = count(dark, lit, light.x(), light.line(), size, size);
        assertTrue(inside > 0);
        assertEquals(inside, count(dark, lit, 0, 0, SIZE.width(), SIZE.height()));
    }

    /**
     * Test the wobble of the water (copper.md, "Water", "Wobble"): no line moves above the water, each line under it
     * is shifted to the right by the value of its group of 8 lines, the line scroll of the frame holds the same
     * offsets, and the picture under the waves is the picture without wobble moved by them.
     */
    @Test
    void testWobble()
    {
        final int[] flat = draw(parts -> water(parts, false), PictureHook.NONE, true);
        final int[] wobbled;
        final int[] shifts = new int[SIZE.height()];
        try (PictureRig rig = new PictureRig(STAGE,
                                             SIZE,
                                             PictureOptions.DEFAULT,
                                             Copper.HERO_LINE,
                                             parts -> water(parts, true),
                                             PictureHook.NONE))
        {
            final StagePicture picture = rig.getPicture();
            picture.getWater().setRestLine(rig.getCamera().getScreenY() + StageCamera.TOP + SURFACE);
            picture.step();
            wobbled = rig.draw().clone();
            final int frameLine = rig.getView().getView().getViewport().y();
            for (int line = 0; line < SIZE.height(); line++)
            {
                shifts[line] = picture.getWobble(line);
                assertEquals(shifts[line],
                             picture.getWater().getWobble().getScroll().getOffset(frameLine + line),
                             "Line " + line);
            }
        }
        final int under = SURFACE + WaterLevel.DRAWN;
        for (int line = 0; line < SIZE.height(); line++)
        {
            if (line < under)
            {
                assertEquals(0, shifts[line], "Line " + line);
            }
            else
            {
                assertTrue(shifts[line] >= 0 && shifts[line] <= WaterWobble.CENTER * 2, "Line " + line);
            }
        }
        assertTrue(shifts[SIZE.height() - 1] > 0);
        for (int line = SURFACE + StagePicture.WAVE_TOP + StagePicture.WAVE_HEIGHT; line < SIZE.height(); line++)
        {
            final int shift = shifts[line];
            for (int x = WaterWobble.CENTER * 2; x < SIZE.width(); x++)
            {
                assertEquals(flat[line * SIZE.width() + x - shift],
                             wobbled[line * SIZE.width() + x],
                             "Line " + line + ", column " + x);
            }
        }
    }
}
