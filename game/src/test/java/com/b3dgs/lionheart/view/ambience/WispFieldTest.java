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
package com.b3dgs.lionheart.view.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Test the wisps (docs/remake/themes.md, "Wisps") over the tiles of 8-1.
 */
final class WispFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps of a minute. */
    private static final int MINUTE = 60 * Scale.RATE;
    /** The wisps by square meter in the theme of 8-1. */
    private static final double DENSITY = 0.00825;
    /** The middle of the water of 8-1, pixels from the bottom of the level. */
    private static final int WATER = 40;
    /** Largest change of an opacity in a step. */
    private static final double SLOW = 0.02;
    /** Largest change of the pulse in a step. */
    private static final double SLOW_PULSE = 0.035;
    /** Opacity of what is hardly seen. */
    private static final double FAINT = 0.05;
    /** Rounding. */
    private static final double SMALL = 1.0E-6;

    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the level. */
    private final SheetGroup group;
    /** The maps of the level. */
    private final LevelMaps maps;
    /** What the wisps are drawn from. */
    private final AmbienceSetup setup;
    /** The wisps. */
    private final WispField field;
    /** The air. */
    private final Air air;
    /** What lived at the step before. */
    private final boolean[] here;
    /** The columns at the step before. */
    private final double[] columns;
    /** The lines at the step before. */
    private final double[] lines;
    /** The opacities at the step before. */
    private final double[] opacities;
    /** The pulses at the step before. */
    private final double[] pulses;
    /** The steps of each life. */
    private final int[] lives;

    /**
     * Load the tiles.
     */
    WispFieldTest()
    {
        super();

        final Resources resources = Game.createResources();
        group = new SheetGroup(new ImageCache(resources, textures));
        maps = LevelMaps.create(new LevelLoader(resources).load(new ResourceKey("worlds/world-8/levels/8-1/level.json")),
                                group,
                                resources);
        final TileMap map = maps.getLayers().getMaps().get(0);
        setup = new AmbienceSetup(textures, WIDTH, HEIGHT, map, Places.NONE, 2, 3, 3, 8);
        field = new WispField(setup, DENSITY, new RandomSource(5L));
        air = new Air(setup);
        final int count = field.getCount();
        here = new boolean[count];
        columns = new double[count];
        lines = new double[count];
        opacities = new double[count];
        pulses = new double[count];
        lives = new int[count];
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        maps.getLayers().close();
        group.release();
    }

    /**
     * Go one step further and check what goes on from the step before: the place by less than a pixel, the opacity and
     * the pulse by little, a birth and an end that are not seen.
     * 
     * @param view The view.
     * @param water The middle of the water.
     * @param step The step.
     * @return The wisps seen in the view.
     */
    private int step(PlacedView view, double water, int step)
    {
        air.follow(view, water + 8.0);
        field.step(air);
        air.show(view, 1.0, 1);
        int seen = 0;
        for (int i = 0; i < here.length; i++)
        {
            final double column = field.getColumn(i, 1.0);
            final double line = field.getLine(air, i, 1.0);
            final double opacity = field.getOpacity(i, 1.0);
            final double x = air.getDrawnX(column, 1.0);
            final double y = air.getDrawnY(line, 1.0);
            final boolean inside = x > 0.0 && x < WIDTH && y > 0.0 && y < HEIGHT;
            final String message = i + " at " + step;
            if (field.isHere(i))
            {
                assertTrue(line <= air.getSurface() - WispField.OVER_WATER + SMALL, () -> "over the water: " + message);
                if (here[i])
                {
                    assertTrue(Math.hypot(column - columns[i], line - lines[i]) < 1.0, () -> "slow: " + message);
                    assertEquals(columns[i], field.getColumn(i, 0.0), SMALL, message);
                    assertEquals(opacities[i], opacity, SLOW, message);
                    assertEquals(pulses[i], field.getPulse(i, 1.0), SLOW_PULSE, message);
                    lives[i]++;
                }
                else
                {
                    assertTrue(opacity < FAINT, () -> "comes slowly: " + message);
                    lives[i] = 1;
                }
                seen += inside && opacity > FAINT ? 1 : 0;
            }
            else if (here[i])
            {
                assertTrue(!inside || opacities[i] < FAINT, () -> "goes slowly: " + message);
            }
            here[i] = field.isHere(i);
            columns[i] = column;
            lines[i] = line;
            opacities[i] = opacity;
            pulses[i] = field.getPulse(i, 1.0);
        }
        return seen;
    }

    /**
     * Test the wisps of a view that does not move, over some hours, the waves going up and down: lives and pulses in
     * their bounds, always in the open air, few at once, at times none, of each tone and of each size. None for
     * 0.6 % of the time at least and seven or more for 3 % at most: 1 % and 2 % before the density went up by 10 %.
     * 
     * @param left The left of the view.
     * @param top The top of the view, from the bottom of the level.
     * @param fewest The fewest at once on average.
     * @param most The most at once on average.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "0, 940, 1.5, 4.0", "940, 300, 1.5, 4.0", "1500, 240, 1.0, 4.0", "3870, 1480, 0.8, 4.0", "4374, 780, 0.5, 4.0"
    })
    void testStill(int left, int top, double fewest, double most)
    {
        final PlacedView view = new PlacedView(left, top, WIDTH, HEIGHT);
        final int[][] kinds = new int[WispPictures.TONES][WispPictures.SIZES];
        final int[] weakest = new int[here.length];
        final boolean[] rises = new boolean[here.length];
        final int[] times = new int[8];
        final int steps = 60 * MINUTE;
        long sum = 0L;
        long open = 0L;
        long living = 0L;
        for (int step = 0; step < steps; step++)
        {
            final boolean[] before = here.clone();
            final double[] light = pulses.clone();
            final int seen = step(view, WATER + 8.0 * Math.sin(step * 0.025), step);
            sum += seen;
            times[Math.min(seen, times.length - 1)]++;
            for (int i = 0; i < here.length; i++)
            {
                if (here[i])
                {
                    open += WispField.isOpen(air, columns[i], lines[i]) ? 1 : 0;
                    living++;
                    kinds[field.getTone(i)][field.getSize(i)] += before[i] ? 0 : 1;
                    if (before[i] && !rises[i] && pulses[i] > light[i])
                    {
                        final int pulse = step - weakest[i];
                        assertTrue(weakest[i] == 0 || pulse >= WispField.SHORTEST_PULSE - 1
                                                      && pulse <= WispField.LONGEST_PULSE + 1,
                                   "a pulse of " + pulse);
                        weakest[i] = step;
                    }
                    rises[i] = !before[i] || pulses[i] > light[i];
                    weakest[i] = before[i] ? weakest[i] : 0;
                }
                else if (before[i])
                {
                    assertTrue(lives[i] >= WispField.SHORTEST_LIFE - 1 && lives[i] <= WispField.LONGEST_LIFE,
                               "a life of " + lives[i]);
                }
            }
        }
        final double mean = (double) sum / steps;
        assertTrue(open > living - living / 200, "in the open air, but for the corner of a tile: " + (living - open));
        assertTrue(mean > fewest && mean < most, "at once: " + mean);
        assertTrue(times[0] > steps / 150, "times without any: " + times[0]);
        assertTrue(times[times.length - 1] < steps / 33, "seldom many: " + times[times.length - 1]);
        for (final int[] tone : kinds)
        {
            for (final int count : tone)
            {
                assertTrue(count > 20, "of each kind: " + count);
            }
        }
    }

    /**
     * Test the wisps while the camera runs through the level: they stay at their place, are met whole and are lost out
     * of the view.
     * 
     * @param speed The pixels by step.
     */
    @ParameterizedTest
    @ValueSource(ints = {3, -3})
    void testRun(int speed)
    {
        final int length = 4300;
        final PlacedView view = new PlacedView(speed > 0 ? 0 : length, 300, WIDTH, HEIGHT);
        int met = 0;
        int step = 0;
        for (int i = 0; i < 10; i++)
        {
            view.cut(speed > 0 ? 0 : length, 300);
            for (int x = 0; x < length; x += Math.abs(speed))
            {
                view.move(speed, 0);
                met += step(view, WATER, step);
                step++;
            }
        }
        final double mean = (double) met / step;
        assertTrue(mean > 0.8 && mean < 4.0, "at once in a run: " + mean);
    }

    /**
     * Test a camera that jumps to another part of the level: the air goes on, and a wisp that is in a wall there goes
     * out.
     */
    @Test
    void testCut()
    {
        final PlacedView view = new PlacedView(940, 300, WIDTH, HEIGHT);
        int step = 0;
        int out = 0;
        for (int i = 0; i < 20; i++)
        {
            view.cut(940, 300);
            for (int j = 0; j < MINUTE; j++)
            {
                step(view, WATER, step);
                step++;
            }
            final boolean[] before = here.clone();
            // The stones under the castle
            view.cut(4374, 440);
            for (int j = 0; j < WispField.GOING + 2; j++)
            {
                step(view, WATER, step);
                step++;
            }
            for (int j = 0; j < here.length; j++)
            {
                assertTrue(!here[j] || WispField.isOpen(air, columns[j], lines[j]), "out of the wall");
                out += before[j] && !here[j] ? 1 : 0;
            }
        }
        assertTrue(out > 20, "gone out: " + out);
    }

    /**
     * Test a water that rises, faster than any tide: it takes the wisps up and none is under it.
     */
    @Test
    void testRise()
    {
        final PlacedView view = new PlacedView(940, 300, WIDTH, HEIGHT);
        int up = 0;
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            step(view, WATER + 60.0 - 60.0 * Math.cos(step * 0.006), step);
            for (int i = 0; i < here.length; i++)
            {
                up += here[i] && lines[i] == air.getSurface() - WispField.OVER_WATER ? 1 : 0;
            }
        }
        assertTrue(up > 0, "taken up");
    }

    /**
     * Test the pictures: a glow of each tone, the thickest in its middle, soft and nothing at the edge of its cell, and
     * a smaller heart in the lightest register.
     */
    @Test
    void testPictures()
    {
        final TilePicture picture = WispPictures.create(new ThemeAmbience(ThemeAmbience.Kind.WISPS,
                                                                          DENSITY,
                                                                          List.of(12, 2, 1),
                                                                          0.0));
        final int side = WispPictures.SIDE;
        assertEquals(WispPictures.SIZES * side, picture.getWidth());
        assertEquals((WispPictures.TONES + 1) * side, picture.getHeight());
        final int[] pixels = picture.createPixels();
        final int[] registers = {12, 2, 1};
        for (int cell = 0; cell < WispPictures.SIZES * registers.length; cell++)
        {
            final int tone = cell / WispPictures.SIZES;
            final int first = (tone * side + side / 2) * picture.getWidth() + cell % WispPictures.SIZES * side;
            assertEquals(registers[tone], picture.getRegisters()[first + side / 2]);
            assertEquals(0, pixels[first], "nothing at the edge");
            assertTrue((pixels[first + side / 2] >>> 24) > 230, "the middle");
            for (int i = 1; i <= side / 2; i++)
            {
                assertTrue(pixels[first + i] >>> 24 >= pixels[first + i - 1] >>> 24, "thicker to the middle");
                assertEquals(pixels[first + i], pixels[first + side - 1 - i], "a mirror");
            }
            final int beside = pixels[first + side / 2 - 4] >>> 24;
            assertTrue(tone < WispPictures.TONES ? beside > 40 : beside == 0, "the glow around the heart: " + beside);
        }
    }
}
