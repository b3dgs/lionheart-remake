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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.UnaryOperator;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test that the flicker of the option "Original game" covers every element that the original shows one step out of
 * two, in every world (requirement V4, camera-display.md, "Alternating effects"): the sky of two colours and the light
 * made of it, the waves of the water and of the lava in front of the scene with the second playfield off under them.
 * Each test draws the same stage at the same steps twice: with the flicker ({@link PictureOptions#flicker()}, the
 * original game on a display of 50 Hz) and without it (the mean). The pixels of an element differ between the two at
 * every step: with the flicker each step shows one of its two pictures, without it their mean, which is neither.
 */
final class FlickerCoverageTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Options of the original game on a display of 50 Hz: the flicker, and the 25 pictures of the flight. */
    private static final PictureOptions FLICKER = PictureOptions.of(true, true, false);
    /** The options without the flicker, nor ambience. */
    private static final PictureOptions MEAN = PictureOptions.of(false, false, false);
    /** Steps drawn: one of each parity. */
    private static final int STEPS = 2;
    /** Column of the hero when the camera is put at the water. */
    private static final int WATER_X = 400;

    /**
     * Count the pixels that differ between two frames, on a band of lines.
     * 
     * @param a A frame.
     * @param b Another frame.
     * @param from The first line.
     * @param to The line after the last one.
     * @return The number of pixels.
     */
    private static int count(int[] a, int[] b, int from, int to)
    {
        int count = 0;
        for (int y = Math.max(0, from); y < Math.min(to, SIZE.height()); y++)
        {
            for (int x = 0; x < SIZE.width(); x++)
            {
                if (a[y * SIZE.width() + x] != b[y * SIZE.width() + x])
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count the pixels that differ between two frames where a mask differs.
     * 
     * @param a A frame.
     * @param b Another frame.
     * @param mask The pixels counted: those where its two frames differ.
     * @return The number of pixels.
     */
    private static int count(int[] a, int[] b, int[][] mask)
    {
        int count = 0;
        for (int i = 0; i < a.length; i++)
        {
            if (mask[0][i] != mask[1][i] && a[i] != b[i])
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Draw a stage with the flicker and without it, at each step.
     * 
     * @param stage The stage.
     * @param change Changes the theme.
     * @param water {@code true} to put the camera at the water.
     * @param sky {@code true} to press the key I once, before the first step.
     * @return The frames, by step: with the flicker, then without it.
     */
    private static int[][][] draw(String stage, UnaryOperator<ThemeParts> change, boolean water, boolean sky)
    {
        final int[][][] frames = new int[STEPS][2][];
        try (PictureRig flicker = new PictureRig(stage, SIZE, FLICKER, Copper.HERO_LINE, change, PictureHook.NONE);
             PictureRig mean = new PictureRig(stage,
                                              SIZE,
                                              MEAN,
                                              Copper.HERO_LINE,
                                              change,
                                              PictureHook.NONE))
        {
            for (final PictureRig rig : new PictureRig[]
            {
                flicker, mean
            })
            {
                if (water)
                {
                    rig.lookAt(WATER_X, rig.getPicture().getWater().getLine());
                }
                if (sky)
                {
                    rig.getPicture().getAlternation().toggle();
                }
            }
            for (int step = 0; step < STEPS; step++)
            {
                flicker.getPicture().step();
                mean.getPicture().step();
                frames[step][0] = flicker.draw().clone();
                frames[step][1] = mean.draw().clone();
            }
        }
        return frames;
    }

    /**
     * Get the line of the view of the top of the waves of a stage.
     * 
     * @param stage The stage.
     * @param water {@code true} to put the camera at the water, which the stage must have.
     * @return The line, the height of the view without water.
     */
    private static int getWavesLine(String stage, boolean water)
    {
        try (PictureRig rig = new PictureRig(stage, SIZE, FLICKER, Copper.HERO_LINE))
        {
            if (water)
            {
                assertNotNull(rig.getPicture().getWater(), stage);
                rig.lookAt(WATER_X, rig.getPicture().getWater().getLine());
            }
            rig.getPicture().step();
            rig.draw();
            return rig.getPicture().getWavesLine(1.0);
        }
    }

    /**
     * Test the sky of the stages whose two colours alternate (flag {@code INTERLACE}), in the worlds of the original
     * and of the desert: each step with the flicker shows one colour, the mean without it; the key I stops the
     * alternation, and both show the first colour above the waves.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "3-1", "4-1", "5-1", "8-1", "d-1", "d-2", "d-e"
    })
    void testSky(String stage)
    {
        final int[][][] frames = draw(stage, UnaryOperator.identity(), false, false);
        final int[][][] still = draw(stage, UnaryOperator.identity(), false, true);
        final int line = getWavesLine(stage, false);
        for (int step = 0; step < STEPS; step++)
        {
            assertTrue(count(frames[step][0], frames[step][1], 0, line) > 0, stage + " step " + step);
            assertEquals(0, count(still[step][0], still[step][1], 0, line), stage + " key I, step " + step);
        }
    }

    /**
     * Test the key I in the stages whose sky does not alternate: it starts the alternation of their two colours, which
     * the flicker shows one step out of two and the mean averages; without it both show the first colour.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-2", "1-3", "3-2", "6-1"
    })
    void testKeyStartsTheSky(String stage)
    {
        final int[][][] frames = draw(stage, UnaryOperator.identity(), false, true);
        final int[][][] still = draw(stage, UnaryOperator.identity(), false, false);
        for (int step = 0; step < STEPS; step++)
        {
            assertTrue(count(frames[step][0], frames[step][1], 0, SIZE.height()) > 0, stage + " step " + step);
            assertEquals(0, count(still[step][0], still[step][1], 0, SIZE.height()), stage + " still, step " + step);
        }
    }

    /**
     * Test the light made of the colours of the sky, the moon of 1-1 and 4-1 and the sun of the desert: its pixels
     * alternate with the flicker and show the mean without it.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "4-1", "d-1"
    })
    void testLight(String stage)
    {
        final int[][][] lit = draw(stage, UnaryOperator.identity(), false, false);
        final int[][][] dark = draw(stage, StageScreensTest::withoutLight, false, false);
        for (int step = 0; step < STEPS; step++)
        {
            final int[][] light =
            {
                lit[step][1], dark[step][1]
            };
            assertTrue(count(light[0], light[1], 0, SIZE.height()) > 0, stage + " has a light");
            assertTrue(count(lit[step][0], lit[step][1], light) > 0, stage + " step " + step);
        }
    }

    /**
     * Test the waves in front of the scene, and the second playfield off under them, in every world with water or
     * lava: the water of worlds 1, 3, 7 and 8, the lava of world 4, the quicksand of the desert with its own waves and
     * the water with a tide of the underworld. At each step the flicker shows the waves and the playfield off, or
     * neither, the mean shows both at half opacity; nothing differs above the waves in a sky that does not alternate.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "1-2", "1-3", "1-e", "3-1", "3-2", "3-3", "4-1", "7-1", "8-1", "d-1", "d-2", "d-e", "u-2"
    })
    void testWaves(String stage)
    {
        final int line = getWavesLine(stage, true);
        assertTrue(line > 0 && line < SIZE.height() - StagePicture.WAVE_TOP, stage + " waves at " + line);
        final int[][][] frames = draw(stage, UnaryOperator.identity(), true, false);
        final boolean sky;
        try (PictureRig rig = new PictureRig(stage, SIZE, FLICKER, Copper.HERO_LINE))
        {
            sky = rig.getPicture().getAlternation().isAlternating();
        }
        for (int step = 0; step < STEPS; step++)
        {
            assertTrue(count(frames[step][0], frames[step][1], line, SIZE.height()) > 0, stage + " step " + step);
            if (!sky)
            {
                assertEquals(0, count(frames[step][0], frames[step][1], 0, line), stage + " above, step " + step);
            }
        }
    }
}
