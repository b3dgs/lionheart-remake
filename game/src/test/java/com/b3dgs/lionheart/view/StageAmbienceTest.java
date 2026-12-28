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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.ThemeChange;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * Test the ambience in the picture of a stage (docs/remake/themes.md, "Ambience").
 */
final class StageAmbienceTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** The stage whose start is far over its lava, before the hero falls in the hall. */
    private static final String HALL = "7-2";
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
    /** Most of the pixels of an ambience under the waves, drawn over it, or with three things over each other. */
    private static final double SEVERAL = 0.04;
    /** Error of the parts of a blend, from its rounding. */
    private static final double SLACK = 0.05;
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
        return load(stage, options, PictureHook.NONE);
    }

    /**
     * Load a stage, the lava of the hall of Norka as high as in the fight.
     * 
     * @param stage The stage.
     * @param options The options of the picture.
     * @param hook The drawing of the objects and of the hero.
     * @return The stage, to close.
     */
    private static PictureRig load(String stage, PictureOptions options, PictureHook hook)
    {
        return new PictureRig(stage,
                              SIZE,
                              options,
                              Copper.HERO_LINE,
                              HALL.equals(stage) ? StageAmbienceTest::rise : UnaryOperator.identity(),
                              hook);
    }

    /**
     * Raise the lava of a theme to its highest line in the fight (bosses.md, "Boss 7: the demon", state 0).
     * 
     * @param parts The theme.
     * @return The theme with its lava higher.
     */
    private static ThemeParts rise(ThemeParts parts)
    {
        final ThemeWater water = parts.water();
        return new ThemeParts(parts.sky(),
                              parts.foreground(),
                              parts.background(),
                              parts.palette(),
                              parts.layers(),
                              parts.ground(),
                              new ThemeWater(water.line() - PhasedBoss.LAVA_TOP,
                                             water.shift(),
                                             water.climb(),
                                             water.color(),
                                             water.fade(),
                                             water.surface(),
                                             water.steps(),
                                             water.wobble(),
                                             water.cover(),
                                             water.margin(),
                                             water.tide(),
                                             water.waves(),
                                             water.bubbles(),
                                             water.period()),
                              parts.light(),
                              parts.flash(),
                              parts.objects(),
                              parts.groups(),
                              parts.ambience(),
                              parts.pulse());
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
        "1-1", "2-1", "3-1", "4-1", "5-1", "5-e", "6-1", "6-e", "7-1", HALL,
        "8-1", "d-1", "d-2", "d-e", "u-1", "u-2", "u-e"
    })
    void testWorlds(String stage)
    {
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT); PictureRig plain = load(stage, ThemeVariant.PLAIN))
        {
            if (HALL.equals(stage))
            {
                rig.lookAt(200, 400);
                plain.lookAt(200, 400);
            }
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
     * Cover the picture with a flat colour on a layer, as an actor or a hero as large as the view would.
     * 
     * @param commands The buffer of the frame.
     * @param layer The layer.
     */
    private static void cover(CommandBuffer commands, int layer)
    {
        final RenderCommand sky = new RenderCommand();
        commands.readEntry(0, sky);
        commands.add(sky.getTexture(), 0, 0, sky.getSourceWidth(), sky.getSourceHeight()).position(0, 0).layer(layer);
    }

    /**
     * Test that the ambience of each world but the wind of a flight is over the actors and the hero (owner, 2026-12-27): it is still seen when
     * they cover the whole picture.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "1-1", "2-1", "3-1", "4-1", "5-1", "7-1", HALL, "8-1", "d-1", "u-1"
    })
    void testOverActors(String stage)
    {
        final PictureHook hook = (commands, frame, layer) -> cover(commands, layer);
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT, hook);
             PictureRig plain = load(stage, ThemeVariant.PLAIN, hook))
        {
            if (HALL.equals(stage))
            {
                rig.lookAt(200, 400);
                plain.lookAt(200, 400);
            }
            boolean seen = false;
            for (int i = 0; !seen; i++)
            {
                assertTrue(i < LONGEST / MOVED, "seen over the actors");
                seen = !Arrays.equals(draw(plain, MOVED), draw(rig, MOVED));
            }
        }
    }

    /**
     * Test that the wind of a flight is behind every object (owner, 2026-12-28): nothing of it when they cover the
     * whole picture, on the airship as around the dragonfly.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "5-e", "6-1", "6-e"
    })
    void testUnderActors(String stage)
    {
        final PictureHook hook = (commands, frame, layer) -> cover(commands, layer);
        try (PictureRig rig = load(stage, PictureOptions.DEFAULT, hook);
             PictureRig plain = load(stage, ThemeVariant.PLAIN, hook))
        {
            for (int i = 0; i < STEPS / MOVED; i++)
            {
                assertArrayEquals(draw(plain, MOVED), draw(rig, MOVED), "behind the actors");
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
     * Tell if a colour is one of the blends of two others over a third one, in any part of each: two things of an
     * ambience, a grain before a cloud.
     * 
     * @param under The colour behind.
     * @param first The first colour over it.
     * @param second The second colour over it.
     * @param seen The colour.
     * @return {@code true} if it is, but for the rounding.
     */
    private static boolean isBlend(int under, int first, int second, int seen)
    {
        final double[] sums = new double[5];
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final double from = under >> shift & 0xFF;
            final double one = (first >> shift & 0xFF) - from;
            final double two = (second >> shift & 0xFF) - from;
            final double way = (seen >> shift & 0xFF) - from;
            sums[0] += one * one;
            sums[1] += one * two;
            sums[2] += two * two;
            sums[3] += one * way;
            sums[4] += two * way;
        }
        final double scale = sums[0] * sums[2] - sums[1] * sums[1];
        if (scale < 1.0)
        {
            return isBlend(under, first, seen) || isBlend(under, second, seen);
        }
        final double part = (sums[3] * sums[2] - sums[4] * sums[1]) / scale;
        final double other = (sums[4] * sums[0] - sums[3] * sums[1]) / scale;
        boolean blend = part >= -SLACK && other >= -SLACK && part + other <= 1.0 + SLACK;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final double from = under >> shift & 0xFF;
            final double expected = from
                                    + part * ((first >> shift & 0xFF) - from)
                                    + other * ((second >> shift & 0xFF) - from);
            blend = blend && Math.abs(expected - (seen >> shift & 0xFF)) <= ROUNDING;
        }
        return blend;
    }

    /**
     * Tell if a colour is made of the colours of an ambience on a line.
     * 
     * @param copper The colours by line.
     * @param line The line.
     * @param registers The registers of the ambience.
     * @param under The colour behind.
     * @param seen The colour.
     * @return {@code true} if it is one of them or two of them over what is behind.
     */
    private static boolean isOfTiles(Copper copper, int line, List<Integer> registers, int under, int seen)
    {
        for (final Integer first : registers)
        {
            for (final Integer second : registers)
            {
                if (isBlend(under,
                            copper.getForeground(line, first.intValue()),
                            copper.getForeground(line, second.intValue()),
                            seen))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Test the colours: each pixel that an ambience changes has the colour that a pixel of a tile of one of its
     * registers has on the same line, or a blend of one or two of them over what is behind, wherever the camera is, over the water and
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
        "1-1, 330, 930, true", "1-1, 330, 960, true", "1-1, 330, 990, true", "1-1, 1010, 1040, true",
        "1-3, 900, 600, true", "2-1, 600, 400, false", "3-1, 1000, 600, false", "4-1, 600, 500, false",
        "4-1, 6100, 730, false", "6-1, 600, 400, false", "d-1, 1000, 170, false", "d-2, 900, 130, false",
        "u-1, 200, 160, true", "u-1, 1850, 300, true", "u-2, 600, 100, true", "u-e, 280, 100, true",
        "5-1, 600, 160, false", "5-1, 5000, 130, false", "5-e, 1000, 1400, false", "5-e, 1000, 600, false",
        "7-1, 300, 2350, true", "7-1, 300, 1500, true", "7-2, 200, 400, false", "7-2, 100, 450, false",
        "8-1, 170, 780, false", "8-1, 1150, 1500, false", "8-1, 4080, 230, false"
    })
    void testColours(String stage, int x, int y, boolean whole)
    {
        final List<Integer> registers = new ArrayList<>();
        try (PictureRig rig = new PictureRig(stage, SIZE, PictureOptions.DEFAULT, Copper.HERO_LINE, parts ->
        {
            registers.addAll(parts.ambience().registers());
            return HALL.equals(stage) ? rise(parts) : parts;
        }, PictureHook.NONE); PictureRig plain = load(stage, ThemeVariant.PLAIN))
        {
            rig.lookAt(x, y);
            plain.lookAt(x, y);
            int count = 0;
            int same = 0;
            int others = 0;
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
                        count++;
                        for (final Integer register : registers)
                        {
                            same += (air[pixel] & 0xFFFFFF) == copper.getForeground(line, register.intValue()) ? 1 : 0;
                        }
                        others += isOfTiles(copper, line, registers, without[pixel], air[pixel]) ? 0 : 1;
                    }
                }
            }
            assertTrue(others <= count * SEVERAL, others + " of " + count + " are no tile of their line");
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
     * Test the desert at its three hours: grains of sand before the tiles and lines of wind behind them, low clouds.
     * 
     * @param theme The name of the theme.
     */
    @ParameterizedTest
    @ValueSource(strings = {"d-1-dawn", "d-1-day", "d-1-dusk", "d-2-dawn", "d-2-day", "d-2-dusk"})
    void testDesert(String theme)
    {
        final UnaryOperator<ThemeParts> change = parts -> ThemeParts.load(Game.createResources(),
                                                                          new ResourceKey("worlds/desert/theme/"
                                                                                          + theme
                                                                                          + ".json"));
        try (PictureRig rig = new PictureRig(theme.substring(0, 3),
                                             SIZE,
                                             PictureOptions.DEFAULT,
                                             Copper.HERO_LINE,
                                             change,
                                             PictureHook.NONE))
        {
            rig.lookAt(900, 170);
            final int palette = rig.getPicture().getForegroundPalette();
            final RenderCommand command = new RenderCommand();
            int grains = 0;
            int lines = 0;
            int clouds = 0;
            for (int i = 0; i < LONGEST; i += STEPS)
            {
                draw(rig, STEPS);
                for (int j = 0; j < rig.getCommands().size(); j++)
                {
                    rig.getCommands().readEntry(j, command);
                    if (command.getLinePalette() == palette && command.getSourceHeight() == 1)
                    {
                        grains += command.getScaleX() == 3.0F && command.getLayer() == StagePicture.LAYER_AMBIENCE
                                                                                                    ? 1
                                                                                                    : 0;
                        lines += command.getScaleX() == 4.0F && command.getLayer() < StagePicture.LAYER_TILES ? 1 : 0;
                    }
                    clouds += command.getLinePalette() == palette && command.getSourceHeight() == 40 ? 1 : 0;
                }
            }
            assertTrue(grains > 0 && lines > 0 && clouds > 0, grains + " " + lines + " " + clouds);
        }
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
            rig.lookAt(330, 990);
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
     * Test the original game: no ambience, whatever the theme has.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "3-1", "5-1"
    })
    void testOriginal(String stage)
    {
        try (PictureRig rig = load(stage, PictureOptions.ORIGINAL);
             PictureRig dry = new PictureRig(stage,
                                             SIZE,
                                             PictureOptions.ORIGINAL,
                                             Copper.HERO_LINE,
                                             parts -> withAmbience(parts, null),
                                             PictureHook.NONE);
             PictureRig plain = load(stage, ThemeVariant.PLAIN);
             PictureRig wet = load(stage, PictureOptions.DEFAULT))
        {
            assertArrayEquals(draw(dry, RAIN), draw(rig, RAIN));
            assertFalse(Arrays.equals(draw(plain, RAIN), draw(wet, RAIN)), "an ambience with the option");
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
                              ambience,
                              parts.pulse());
    }
}
