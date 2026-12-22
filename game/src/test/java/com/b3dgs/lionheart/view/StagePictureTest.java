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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
    /** Picture of the hero drawn half in the water. */
    private static final int HERO_PICTURE = 11;
    /** Place of the pivot of the hero in the view. */
    private static final double HERO_X = 140.0;
    /** Line of the feet of the hero in the view: 24 lines under the waves, his head above them. */
    private static final double HERO_FEET = SURFACE + StagePicture.WAVE_TOP + StagePicture.WAVE_HEIGHT + 24.0;
    /** Steps of the water before the drawing: the queue of the wobble filled by new values, the parity of one step. */
    private static final int HERO_STEPS = 41;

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
                              parts.light(),
                              parts.flash());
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
                              light,
                              parts.flash());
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

    /**
     * Draw the stage with the water of the example and a hero half under it, after {@value #HERO_STEPS} steps.
     * 
     * @param wobble {@code true} if the lines under the surface wobble.
     * @param hero {@code true} to draw the hero.
     * @param shifts The shift of each line of the view by the wobble, written, {@code null} for none.
     * @param surface The line of the surface in the view, written in its first entry, {@code null} for none.
     * @return The pixels of the frame.
     */
    private static int[] drawHero(boolean wobble, boolean hero, int[] shifts, int[] surface)
    {
        final HeroSprites[] sprites = new HeroSprites[1];
        final PictureHook hook = (commands, frame, layer) ->
        {
            if (layer == StagePicture.LAYER_HERO && sprites[0] != null)
            {
                sprites[0].render(commands,
                                  HERO_X,
                                  HERO_FEET,
                                  HERO_PICTURE,
                                  true,
                                  1,
                                  HeroSprites.NO_TRAIL,
                                  StagePicture.LAYER_HERO);
            }
        };
        try (PictureRig rig = new PictureRig(STAGE,
                                             SIZE,
                                             PictureOptions.DEFAULT,
                                             Copper.HERO_LINE,
                                             parts -> water(parts, wobble),
                                             hook);
             HeroSprites heroes = new HeroSprites(rig.getResources(), rig.getCache(), rig.getGroup()))
        {
            if (hero)
            {
                sprites[0] = heroes;
            }
            final StagePicture picture = rig.getPicture();
            picture.getWater().setRestLine(rig.getCamera().getScreenY() + StageCamera.TOP + SURFACE);
            for (int step = 0; step < HERO_STEPS; step++)
            {
                picture.step();
            }
            final int[] pixels = rig.draw().clone();
            for (int line = 0; shifts != null && line < shifts.length; line++)
            {
                shifts[line] = picture.getWobble(line);
            }
            if (surface != null)
            {
                surface[0] = picture.getCopper().getWaterLine() - WaterLevel.DRAWN;
            }
            return pixels;
        }
    }

    /**
     * Test the wobble of the water on a hero half under it (copper.md, "Water", "Wobble"; owner play of 1-1): his
     * lines above the water line do not move, each of his lines under it is shifted to the right by the value of the
     * group of 8 lines of that line, as the tiles, not by the group of his feet as one block.
     */
    @Test
    void testHeroWobble()
    {
        final int[] bare = drawHero(false, false, null, null);
        final int[] flat = drawHero(false, true, null, null);
        final int[] shifts = new int[SIZE.height()];
        final int[] surface = new int[1];
        final int[] wobbled = drawHero(true, true, shifts, surface);
        final int width = SIZE.width();
        int top = -1;
        int bottom = -1;
        for (int line = 0; line < SIZE.height(); line++)
        {
            if (count(bare, flat, 0, line, width, 1) > 0)
            {
                top = top < 0 ? line : top;
                bottom = line;
            }
        }
        final int waves = surface[0] + StagePicture.WAVE_TOP;
        final int under = waves + StagePicture.WAVE_HEIGHT;
        final int first = top;
        final int last = bottom;
        assertTrue(first >= 0 && first < waves, () -> "Top " + first);
        assertTrue(last >= under, () -> "Bottom " + last);
        for (int line = first; line < waves; line++)
        {
            assertEquals(0, shifts[line], "Line " + line);
            assertEquals(0, count(flat, wobbled, 0, line, width, 1), "Line " + line);
        }
        final Set<Integer> values = new HashSet<>();
        for (int line = under; line <= last; line++)
        {
            final int shift = shifts[line];
            values.add(Integer.valueOf(shift));
            for (int x = WaterWobble.CENTER * 2; x < width; x++)
            {
                assertEquals(flat[line * width + x - shift],
                             wobbled[line * width + x],
                             "Line " + line + ", column " + x);
            }
        }
        assertTrue(values.size() > 1, values::toString);
    }
}
