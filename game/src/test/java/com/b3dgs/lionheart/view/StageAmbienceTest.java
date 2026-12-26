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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the ambience in the picture of a stage (docs/remake/themes.md, "Ambience").
 */
final class StageAmbienceTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** Steps after which an ambience is seen. */
    private static final int STEPS = 300;
    /** Steps after which it has moved. */
    private static final int MOVED = 30;
    /** Largest mean difference of the components: subtle. */
    private static final double LIMIT = 20.0;

    /**
     * Draw a stage after some steps.
     * 
     * @param rig The stage.
     * @param steps The steps.
     * @return The pixels.
     */
    private static int[] draw(PictureRig rig, int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            rig.getPicture().step();
        }
        return rig.draw().clone();
    }

    /**
     * Load a stage at its start.
     * 
     * @param stage The stage.
     * @param options The options of the picture.
     * @return The stage, to close.
     */
    private static PictureRig load(String stage, PictureOptions options)
    {
        return new PictureRig(stage, SIZE, options, Copper.HERO_LINE);
    }

    /**
     * Get the mean difference of the components.
     * 
     * @param first The first pixels.
     * @param second The second pixels.
     * @return The difference, from 0 to 255.
     */
    private static double getDifference(int[] first, int[] second)
    {
        long sum = 0L;
        for (int i = 0; i < first.length; i++)
        {
            for (int shift = 0; shift <= 16; shift += 8)
            {
                sum += Math.abs((first[i] >> shift & 0xFF) - (second[i] >> shift & 0xFF));
            }
        }
        return sum / (3.0 * first.length);
    }

    /**
     * Test the worlds with an ambience: nothing before the first step, then something light, the same when drawn twice.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "2-1", "3-1", "4-1", "6-1", "6-e"
    })
    void testWorlds(String stage)
    {
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT); PictureRig plain = load(stage, ThemeVariant.PLAIN))
        {
            assertArrayEquals(plain.draw(), rig.draw(), "before the first step");
            int seen = 0;
            for (int i = 0; i < STEPS / MOVED; i++)
            {
                final int[] air = draw(rig, MOVED);
                final int[] without = draw(plain, MOVED);
                assertArrayEquals(air, rig.draw());
                final double difference = getDifference(without, air);
                assertTrue(difference < LIMIT, () -> "too strong: " + difference);
                seen += difference > 0.0 ? 1 : 0;
            }
            assertTrue(seen > 0, "seen");
        }
    }

    /**
     * Test the other worlds: the same picture with the ambience and without it.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "5-1", "7-1", "8-1", "d-1", "u-1"
    })
    void testOthers(String stage)
    {
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT); PictureRig plain = load(stage, ThemeVariant.PLAIN))
        {
            assertArrayEquals(draw(plain, STEPS), draw(rig, STEPS));
        }
    }

    /**
     * Test the original game: no ambience, whatever the theme has.
     */
    @Test
    void testOriginal()
    {
        try (PictureRig rig = load("3-1", PictureOptions.ORIGINAL);
             PictureRig dry = new PictureRig("3-1",
                                             SIZE,
                                             PictureOptions.ORIGINAL,
                                             Copper.HERO_LINE,
                                             StageAmbienceTest::withoutAmbience,
                                             PictureHook.NONE);
             PictureRig wet = load("3-1", PictureOptions.DEFAULT))
        {
            final int[] original = draw(rig, STEPS);
            assertArrayEquals(draw(dry, STEPS), original);
            assertFalse(Arrays.equals(original, draw(wet, STEPS)));
        }
    }

    /**
     * Take the ambience out of a theme.
     * 
     * @param parts The theme.
     * @return The theme without it.
     */
    private static ThemeParts withoutAmbience(ThemeParts parts)
    {
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              parts.water(),
                              parts.light(),
                              parts.flash(),
                              parts.objects(),
                              parts.groups(),
                              null);
    }
}
