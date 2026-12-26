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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.stage.ThemeChange;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the ambience in the picture of a stage (docs/remake/themes.md, "Ambience").
 */
final class StageAmbienceTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** Steps after which an ambience is seen, but the rain. */
    private static final int STEPS = 300;
    /** Steps after which it rains, for the first time. */
    private static final int RAIN = 1000;
    /** Steps in which every ambience is seen at least once. */
    private static final int LONGEST = 10 * STEPS;
    /** Steps after the start of a stage before its first storm. */
    private static final int STORM = 4650;
    /** Steps from there to its end, and to the dry time after it. */
    private static final int STORM_LENGTH = 3000;
    /** Steps after which it has moved. */
    private static final int MOVED = 30;
    /** Largest error of a component in a blend, rounded once or twice. */
    private static final double ROUNDING = 2.0;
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
            for (int i = 0; i < STEPS / MOVED || seen == 0; i++)
            {
                assertTrue(i < LONGEST / MOVED, "seen");
                final int[] air = draw(rig, MOVED);
                final int[] without = draw(plain, MOVED);
                assertArrayEquals(air, rig.draw());
                final double difference = getDifference(without, air);
                assertTrue(difference < LIMIT, () -> "too strong: " + difference);
                seen += difference > 0.0 ? 1 : 0;
            }
        }
    }

    /**
     * Tell if a colour is between two others, as the blend of the second one over the first one.
     * 
     * @param under The first colour.
     * @param over The second colour.
     * @param seen The colour.
     * @return {@code true} if each component is the same part of the way, but for the rounding.
     */
    private static boolean isBlend(int under, int over, int seen)
    {
        double way = 0.0;
        double done = 0.0;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final int from = under >> shift & 0xFF;
            final int gap = (over >> shift & 0xFF) - from;
            way += gap * gap;
            done += gap * ((seen >> shift & 0xFF) - from);
        }
        final double part = way > 0.0 ? done / way : 0.0;
        boolean blend = part >= 0.0 && part <= 1.0 + 1.0 / 0xFF;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final int from = under >> shift & 0xFF;
            final double expected = from + ((over >> shift & 0xFF) - from) * part;
            blend = blend && Math.abs(expected - (seen >> shift & 0xFF)) <= ROUNDING;
        }
        return blend;
    }

    /**
     * Test the colours: each pixel that an ambience changes has the colour that a pixel of a tile of one of its
     * registers has on the same line, or a blend of it over what is behind, wherever the camera is, over the water and
     * under it.
     * 
     * @param stage The stage.
     * @param x The column of the hero followed.
     * @param y His line from the top of the level.
     * @param whole {@code true} if most of the ambience is opaque.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1-1, 1010, 460, true", "1-1, 1010, 560, true", "1-1, 1010, 700, true", "1-1, 1010, 1040, true",
        "1-3, 900, 600, true", "2-1, 600, 400, false", "3-1, 1000, 600, false", "4-1, 600, 500, false",
        "6-1, 600, 400, false"
    })
    void testColours(String stage, int x, int y, boolean whole)
    {
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT); PictureRig plain = load(stage, ThemeVariant.PLAIN))
        {
            rig.lookAt(x, y);
            plain.lookAt(x, y);
            int count = 0;
            int same = 0;
            for (int i = 0; i < 2 * STEPS / MOVED || count == 0; i++)
            {
                assertTrue(i < LONGEST / MOVED, "seen");
                final int[] air = draw(rig, MOVED);
                final int[] without = draw(plain, MOVED);
                final Copper copper = rig.getPicture().getCopper();
                for (int pixel = 0; pixel < air.length; pixel++)
                {
                    if (air[pixel] != without[pixel])
                    {
                        final int line = pixel / SIZE.width();
                        boolean found = false;
                        count++;
                        for (int register = 1; register < 9; register++)
                        {
                            final int tile = copper.getForeground(line, register);
                            found = found || isBlend(without[pixel], tile, air[pixel]);
                            same += (air[pixel] & 0xFFFFFF) == tile ? 1 : 0;
                        }
                        assertTrue(found, () -> "not a colour of the tiles on the line " + line);
                    }
                }
            }
            assertTrue(!whole || same > count / 2, same + " of " + count);
        }
    }

    /**
     * Test the light of a lightning in the first storm of 3-1: the sky, the tiles and the actors go towards a colour of
     * the tiles of their line, by less than half of the way, and nothing of it is left in the dry time after it.
     */
    @Test
    void testLightning()
    {
        try (PictureRig rig = load("3-1", PictureOptions.DEFAULT); PictureRig plain = load("3-1", ThemeVariant.PLAIN))
        {
            rig.lookAt(300, 1640);
            plain.lookAt(300, 1640);
            int[] lit = draw(rig, STORM);
            int[] without = draw(plain, STORM);
            int step = 0;
            while (getChanged(without, lit) < lit.length * 3 / 4)
            {
                assertTrue(step < STORM_LENGTH / 2, "a lightning");
                step += 2;
                lit = draw(rig, 2);
                without = draw(plain, 2);
            }
            final Copper copper = rig.getPicture().getCopper();
            int count = 0;
            for (int i = 0; i < lit.length; i++)
            {
                final int light = copper.getForeground(i / SIZE.width(), 1);
                count += isBlend(without[i], light, lit[i]) && getPart(without[i], light, lit[i]) <= 0.45 ? 1 : 0;
            }
            assertTrue(count > lit.length * 9 / 10, "all but the lightning and the drops: " + count);
            assertArrayEquals(draw(plain, STORM_LENGTH - step), draw(rig, STORM_LENGTH - step), "after the storm");
        }
    }

    /**
     * Get the number of pixels that differ.
     * 
     * @param first The first pixels.
     * @param second The second pixels.
     * @return The number.
     */
    private static int getChanged(int[] first, int[] second)
    {
        int count = 0;
        for (int i = 0; i < first.length; i++)
        {
            count += first[i] == second[i] ? 0 : 1;
        }
        return count;
    }

    /**
     * Get the part of the way from a colour to another one.
     * 
     * @param under The first colour.
     * @param over The second colour.
     * @param seen The colour.
     * @return The part, from 0 to 1, 0 when both are too near.
     */
    private static double getPart(int under, int over, int seen)
    {
        double part = 0.0;
        double most = 32.0;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final double from = under >> shift & 0xFF;
            final double gap = (over >> shift & 0xFF) - from;
            if (Math.abs(gap) > most)
            {
                most = Math.abs(gap);
                part = ((seen >> shift & 0xFF) - from) / gap;
            }
        }
        return part;
    }

    /**
     * Test the ambience in a slide to another theme: every kind, of both themes, is drawn with the line palette of the
     * tiles, whose colours are mixed.
     */
    @Test
    void testSlide()
    {
        final ThemeChange change = new ThemeChange(new ResourceKey("worlds/custom/theme/cold.json"),
                                                   0.0,
                                                   Double.POSITIVE_INFINITY);
        final ThemeAmbience leaves = new ThemeAmbience(ThemeAmbience.Kind.LEAVES, 0.1, List.of(7, 3, 1), 0.8);
        try (PictureRig rig = new PictureRig("1-1",
                                             SIZE,
                                             PictureOptions.DEFAULT,
                                             Copper.HERO_LINE,
                                             parts -> withAmbience(parts, leaves),
                                             PictureHook.NONE,
                                             change))
        {
            rig.lookAt(1010, 560);
            draw(rig, STEPS);
            rig.getPicture().followHero(1.0);
            draw(rig, MOVED);
            assertTrue(rig.getPicture().getChange() > 0.0 && rig.getPicture().getChange() < 1.0);
            final int palette = rig.getPicture().getForegroundPalette();
            final RenderCommand command = new RenderCommand();
            int fallen = 0;
            int flakes = 0;
            for (int i = 0; i < rig.getCommands().size(); i++)
            {
                rig.getCommands().readEntry(i, command);
                if (command.getLayer() == StagePicture.LAYER_TILES || command.getLayer() == StagePicture.LAYER_AMBIENCE)
                {
                    assertEquals(palette, command.getLinePalette());
                    assertEquals(CommandBuffer.NO_TINT, command.getTint());
                    fallen += command.getSourceWidth() == 11 ? 1 : 0;
                    flakes += command.getLayer() == StagePicture.LAYER_AMBIENCE ? 1 : 0;
                }
            }
            assertTrue(fallen > 0 && flakes > 0, fallen + " " + flakes);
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
                                             parts -> withAmbience(parts, null),
                                             PictureHook.NONE);
             PictureRig plain = load("3-1", ThemeVariant.PLAIN);
             PictureRig wet = load("3-1", PictureOptions.DEFAULT))
        {
            assertArrayEquals(draw(dry, RAIN), draw(rig, RAIN));
            assertFalse(Arrays.equals(draw(plain, RAIN), draw(wet, RAIN)), "rain without the option");
        }
    }

    /**
     * Change the ambience of a theme.
     * 
     * @param parts The theme.
     * @param ambience The ambience, {@code null} for none.
     * @return The theme with it.
     */
    private static ThemeParts withAmbience(ThemeParts parts, ThemeAmbience ambience)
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
                              ambience);
    }
}
