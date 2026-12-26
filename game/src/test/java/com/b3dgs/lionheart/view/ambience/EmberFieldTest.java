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

import java.util.Arrays;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the embers (docs/remake/themes.md, "Embers") over the tiles of 7-2 and of 5-e.
 */
final class EmberFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps of a minute. */
    private static final int MINUTE = 60 * Scale.RATE;
    /** The embers by square meter in the theme of 7-2. */
    private static final double DENSITY = 0.1;
    /** Opacity from which an ember is seen. */
    private static final double SEEN = 0.1;
    /** Largest change of an opacity in a step: an ember comes in 4 steps, flickers by a third in 5. */
    private static final double SOFT = 0.35;
    /** Most pixels from the middle of a burst to an ember that leaves it: 5 and its sway. */
    private static final double BESIDE = 11.0;
    /** Rounding. */
    private static final double SMALL = 1.0E-6;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the levels. */
    private final SheetGroup group = new SheetGroup(new ImageCache(resources, textures));
    /** The maps of 7-2. */
    private final LevelMaps hall = load("worlds/world-7/levels/7-2/level.json");
    /** The maps of a level without water. */
    private final LevelMaps ship = load("worlds/world-5/levels/5-e/level.json");
    /** The embers. */
    private final EmberField field = new EmberField(setup(hall), DENSITY, new RandomSource(5L));
    /** The air. */
    private final Air air = new Air(setup(hall));
    /** What was in the air at the step before. */
    private final boolean[] here = new boolean[field.getCount()];
    /** The columns at the step before. */
    private final double[] columns = new double[here.length];
    /** The lines at the step before. */
    private final double[] lines = new double[here.length];
    /** The opacities at the step before. */
    private final double[] opacities = new double[here.length];
    /** The tones at the step before. */
    private final int[] tones = new int[here.length];
    /** The steps of each life. */
    private final int[] lives = new int[here.length];
    /** The lines of the births. */
    private final double[] births = new double[here.length];
    /** The heights over the place of the birth, by parts of 50 pixels, of the embers that ended. */
    private final int[] heights = new int[6];
    /** The births of the last step. */
    private int born;

    /**
     * Load a stage.
     * 
     * @param level The key of its level.
     * @return Its maps.
     */
    private LevelMaps load(String level)
    {
        return LevelMaps.create(new LevelLoader(resources).load(new ResourceKey(level)), group, resources);
    }

    /**
     * Get what the embers are drawn from.
     * 
     * @param maps The maps of the stage.
     * @return The setup.
     */
    private AmbienceSetup setup(LevelMaps maps)
    {
        return new AmbienceSetup(textures, WIDTH, HEIGHT, maps.getLayers().getMaps().get(0), Places.NONE, 2, 3, 8);
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        hall.getLayers().close();
        ship.getLayers().close();
        group.release();
    }

    /**
     * Go one step further and check what goes on from the step before: up by the speeds allowed, aside by less than a
     * pixel, the opacity by little, cooler and cooler, over the lava.
     * 
     * @param view The view.
     * @param lava The middle of the lava, less than 0 without any.
     * @param rise The most pixels that the lava went up in the step.
     * @return The embers seen in the view.
     */
    private int step(PlacedView view, double lava, double rise)
    {
        air.follow(view, lava < 0.0 ? Double.NEGATIVE_INFINITY : lava + 8.0);
        field.step(air);
        air.show(view, 1.0, 1);
        int seen = 0;
        born = 0;
        for (int i = 0; i < here.length; i++)
        {
            final double column = field.getColumn(i, 1.0);
            final double line = field.getLine(i, 1.0);
            final double opacity = field.isHere(i) ? field.getOpacity(i, 1.0) : 0.0;
            if (field.isHere(i))
            {
                assertTrue(line <= air.getSurface(), "over the lava");
                assertTrue(air.getSurface() == Double.POSITIVE_INFINITY || !AirGround.isBlank(air, column),
                           "beside the picture of the level");
                assertTrue(opacity <= EmberField.BRIGHTEST && field.getSize(i) <= 2, "what is behind is seen");
                if (here[i])
                {
                    final double way = lines[i] - line;
                    assertTrue(way >= EmberField.SLOWEST - SMALL
                               && way <= Math.max(EmberField.FASTEST, rise) + SMALL,
                               () -> "up by " + way);
                    assertEquals(columns[i], column, 1.0);
                    assertEquals(columns[i], field.getColumn(i, 0.0), SMALL);
                    assertEquals(lines[i], field.getLine(i, 0.0), SMALL);
                    assertEquals(opacities[i], field.getOpacity(i, 0.0), SMALL);
                    assertEquals(opacities[i], opacity, SOFT);
                    assertTrue(field.getTone(i) <= tones[i], "cooler and cooler");
                    lives[i]++;
                }
                else
                {
                    assertEquals(0.0, field.getOpacity(i, 0.0), SMALL, "comes from nothing");
                    lives[i] = 1;
                    births[i] = line;
                    born++;
                }
                seen += opacity > SEEN && isInside(column, line) ? 1 : 0;
            }
            else if (here[i])
            {
                heights[(int) (births[i] - lines[i]) / 50]++;
            }
            here[i] = field.isHere(i);
            columns[i] = column;
            lines[i] = line;
            opacities[i] = opacity;
            tones[i] = field.getTone(i);
        }
        return seen;
    }

    /**
     * Tell if a place is in the view.
     * 
     * @param column The column in the air.
     * @param line The line in the air.
     * @return {@code true} if it is.
     */
    private boolean isInside(double column, double line)
    {
        final double x = air.getDrawnX(column, 1.0);
        final double y = air.getDrawnY(line, 1.0);
        return x >= 0.0 && x < WIDTH && y >= 0.0 && y < HEIGHT;
    }

    /**
     * Test the embers of a view over an hour, the lava at rest but for its waves: more of them the nearer it is, their
     * number random, their lives in their bounds, faint at their end, most of them ending within 150 pixels, a few
     * going higher.
     * 
     * @param top The top of the view, from the bottom of the level.
     * @param lava The middle of the lava.
     * @param fewest The fewest at once on average.
     * @param most The most at once on average.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "240, 30, 18.0, 28.0", "300, 100, 18.0, 28.0", "335, 100, 18.0, 28.0", "335, 40, 7.0, 13.0",
        "385, 8, 0.4, 2.0"
    })
    void testStill(int top, int lava, double fewest, double most)
    {
        final PlacedView view = new PlacedView(0, top, WIDTH, HEIGHT);
        final int steps = 60 * MINUTE;
        long sum = 0L;
        int few = 0;
        int bursts = 0;
        int count = 0;
        for (int step = 0; step < steps; step++)
        {
            final int[] before = lives.clone();
            final double[] light = opacities.clone();
            final boolean[] air1 = here.clone();
            // As the waves go up and down
            final int seen = step(view, lava + 3.0 * Math.sin(step * 0.06), 0.2);
            sum += seen;
            few += seen <= fewest / 2.0 ? 1 : 0;
            count = Math.max(count, seen);
            bursts += born > 1 ? 1 : 0;
            for (int i = 0; i < here.length; i++)
            {
                if (air1[i] && !here[i])
                {
                    assertTrue(before[i] >= EmberField.SHORTEST_LIFE - 1 && before[i] <= EmberField.LONGEST_LIFE,
                               "a life of " + before[i]);
                    assertTrue(light[i] < SEEN / 2.0, "goes out: " + light[i]);
                }
            }
        }
        final double mean = (double) sum / steps;
        final int all = Arrays.stream(heights).sum();
        assertTrue(mean > fewest && mean < most, "at once: " + mean);
        assertTrue(count <= 64, "never a fire: " + count);
        assertTrue(few > steps / 100, "times with half of that: " + few);
        assertTrue(bursts > 60, "several at once: " + bursts);
        assertTrue(heights[3] + heights[4] + heights[5] < all / 4, "most end low: " + Arrays.toString(heights));
        assertTrue(heights[4] > 0, "a few go high: " + Arrays.toString(heights));
    }

    /**
     * Test the lava of the fight, that rises and falls faster than any ember: they leave it where it is, it takes up
     * those that it meets, none is under it.
     */
    @Test
    void testRise()
    {
        final PlacedView view = new PlacedView(0, 300, WIDTH, HEIGHT);
        int met = 0;
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            step(view, 60.0 - 50.0 * Math.cos(step * 0.05), 2.6);
            for (int i = 0; i < here.length; i++)
            {
                assertTrue(!here[i] || lives[i] > 1 || lines[i] == air.getSurface(), "born on the lava");
                assertTrue(!here[i] || lives[i] != 1 || !AirGround.isGround(air, columns[i], lines[i] - 1.0),
                           "not inside the floor of the hall");
                met += here[i] && lives[i] > 1 && lines[i] == air.getSurface() ? 1 : 0;
            }
        }
        assertTrue(met > 0, "taken up");
    }

    /**
     * Test a camera that jumps, as at the start of the fight again: the embers go on where they were in the view, those
     * that are under the lava there are lost.
     */
    @Test
    void testCut()
    {
        final PlacedView view = new PlacedView(0, 300, WIDTH, HEIGHT);
        int kept = 0;
        int lost = 0;
        for (int i = 0; i < 40; i++)
        {
            view.cut(0, 300);
            for (int step = 0; step < MINUTE / 6; step++)
            {
                if (step > 0)
                {
                    step(view, 90.0, 0.0);
                }
                else
                {
                    air.follow(view, 98.0);
                    field.step(air);
                    Arrays.fill(here, false);
                    Arrays.fill(tones, EmberField.TONES);
                    for (int j = 0; j < here.length; j++)
                    {
                        here[j] = field.isHere(j);
                        columns[j] = field.getColumn(j, 1.0);
                        lines[j] = field.getLine(j, 1.0);
                        opacities[j] = here[j] ? field.getOpacity(j, 1.0) : 0.0;
                        births[j] = lines[j];
                    }
                }
            }
            final double[] before = lines.clone();
            final boolean[] there = here.clone();
            final double middle = air.getY();
            view.cut(0, 440);
            air.follow(view, 288.0);
            field.step(air);
            assertEquals(middle, air.getY(), "the air goes on");
            for (int j = 0; j < here.length; j++)
            {
                if (there[j] && field.isHere(j))
                {
                    assertEquals(before[j], field.getLine(j, 1.0), EmberField.FASTEST + SMALL);
                    assertTrue(field.getLine(j, 1.0) <= air.getSurface());
                    kept++;
                }
                lost += there[j] && !field.isHere(j) ? 1 : 0;
            }
        }
        assertTrue(kept > 60 && lost > 60, kept + " and " + lost);
    }

    /**
     * Test a level without any water: the embers leave its grounds, never from inside one.
     */
    @Test
    void testGround()
    {
        final PlacedView view = new PlacedView(1500, 900, WIDTH, HEIGHT);
        air.enter(setup(ship));
        int count = 0;
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            step(view, -1.0, 0.0);
            for (int i = 0; i < here.length; i++)
            {
                if (here[i] && lives[i] == 1)
                {
                    // The middle of a burst is on the ground, its embers beside it
                    boolean ground = false;
                    for (double x = columns[i] - BESIDE; x <= columns[i] + BESIDE; x++)
                    {
                        // A slope ends at the bottom of its tile
                        final boolean solid = AirGround.isGround(air, x, lines[i] + 1.0)
                                              || AirGround.isGround(air, x, lines[i] - 1.0);
                        ground = ground || solid && !AirGround.isGround(air, x, lines[i] - Scale.TILE_PIXELS - 1.0);
                    }
                    assertTrue(ground, "on a ground");
                    count++;
                }
            }
        }
        assertTrue(count > 500, "embers: " + count);
    }

    /**
     * Test two views: the same embers from the same seed.
     */
    @Test
    void testSeed()
    {
        final Air second = new Air(setup(hall));
        final EmberField other = new EmberField(setup(hall), DENSITY, new RandomSource(5L));
        final PlacedView view = new PlacedView(0, 300, WIDTH, HEIGHT);
        for (int step = 0; step < MINUTE; step++)
        {
            step(view, 50.0, 0.0);
            second.follow(view, 58.0);
            other.step(second);
            for (int i = 0; i < here.length; i++)
            {
                assertEquals(here[i], other.isHere(i));
                assertEquals(field.getColumn(i, 0.5), other.getColumn(i, 0.5));
                assertEquals(field.getLine(i, 0.5), other.getLine(i, 0.5));
            }
        }
    }
}
