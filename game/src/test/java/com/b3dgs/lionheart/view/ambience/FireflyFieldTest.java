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
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Test the fireflies (docs/remake/themes.md, "Fireflies") over the tiles of 5-1 and of 5-e.
 */
final class FireflyFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps of a minute. */
    private static final int MINUTE = 60 * Scale.RATE;
    /** The fireflies that shine at once by square meter in the themes of world 5. */
    private static final double DENSITY = 0.011;
    /** Largest change of an opacity in a step: a light comes in 8 steps, never at once. */
    private static final double SOFT = 0.2;
    /** Opacity from which a firefly is seen well. */
    private static final double SEEN = 0.3;
    /** Fewest pixels between two that shine: 48 when the last one starts, less what both wander since. */
    private static final double APART = 30.0;
    /** Rounding. */
    private static final double SMALL = 1.0E-6;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the levels. */
    private final SheetGroup group = new SheetGroup(new ImageCache(resources, textures));
    /** The maps of 5-1. */
    private final LevelMaps ride = load("5-1");
    /** The maps of 5-e. */
    private final LevelMaps ship = load("5-e");
    /** The fireflies. */
    private final FireflyField field = new FireflyField(setup(ride), DENSITY, new RandomSource(5L));
    /** The air. */
    private final Air air = new Air(setup(ride));
    /** What lived at the step before. */
    private final boolean[] here = new boolean[field.getCount()];
    /** The columns at the step before. */
    private final double[] columns = new double[here.length];
    /** The lines at the step before. */
    private final double[] lines = new double[here.length];
    /** The opacities at the step before. */
    private final double[] opacities = new double[here.length];
    /** The steps of each life. */
    private final int[] lives = new int[here.length];
    /** The steps of each light, less than 0 in the dark. */
    private final int[] blinks = new int[here.length];

    /** The step of the last change of the level: what is in a ground there goes out at once. */
    private int changed = -MINUTE;

    /**
     * Load a stage.
     * 
     * @param stage The name of the stage.
     * @return Its maps.
     */
    private LevelMaps load(String stage)
    {
        final ResourceKey level = new ResourceKey("worlds/world-5/levels/" + stage + "/level.json");
        return LevelMaps.create(new LevelLoader(resources).load(level), group, resources);
    }

    /**
     * Get what the fireflies are drawn from.
     * 
     * @param maps The maps of the stage.
     * @return The setup.
     */
    private AmbienceSetup setup(LevelMaps maps)
    {
        final TileMap map = maps.getLayers().getMaps().get(0);
        return new AmbienceSetup(textures, WIDTH, HEIGHT, map, Floors.of(map), 2, 3, 3, 8);
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        ride.getLayers().close();
        ship.getLayers().close();
        group.release();
    }

    /**
     * Go one step further and check what goes on from the step before: the place by less than a pixel, the opacity by
     * little, births and ends in the dark or out of the view, lights inside their time.
     * 
     * @param view The view.
     * @param water The middle of the water, less than 0 without water.
     * @param step The step.
     * @return The fireflies seen in the view.
     */
    private int step(PlacedView view, double water, int step)
    {
        air.follow(view, water < 0.0 ? Double.NEGATIVE_INFINITY : water + 8.0);
        field.step(air);
        air.show(view, 1.0, 1);
        int seen = 0;
        for (int i = 0; i < here.length; i++)
        {
            final double opacity = field.isHere(i) ? field.getOpacity(i, 1.0) : 0.0;
            final double column = field.getColumn(i, 1.0);
            final double line = field.getLine(air, i, 1.0);
            final double way = Math.hypot(column - columns[i], line - lines[i]);
            final String message = i + " at " + step;
            if (field.isHere(i) && here[i] && way < FireflyField.WANDER)
            {
                assertTrue(way < 1.0, () -> "slow: " + message + ", " + way);
                assertEquals(columns[i], field.getColumn(i, 0.0), SMALL, message);
                assertEquals(opacities[i], field.getOpacity(i, 0.0), SOFT, message);
                assertEquals(opacities[i], opacity, SOFT, message);
                lives[i]++;
                blink(i, opacity > 0.0, step - changed <= FireflyField.GOING + 1, message);
            }
            else
            {
                assertTrue(opacities[i] < SOFT || !isInside(columns[i], lines[i]), () -> "ends dark: " + message);
                assertTrue(opacity < SOFT || !isInside(column, line), () -> "comes dark: " + message);
                lives[i] = field.isHere(i) ? 1 : 0;
                blinks[i] = 0;
            }
            seen += opacity > SEEN && isInside(column, line) ? 1 : 0;
            here[i] = field.isHere(i);
            columns[i] = column;
            lines[i] = line;
            opacities[i] = opacity;
        }
        return seen;
    }

    /**
     * Count the steps of a light or of the dark after one.
     * 
     * @param index The index of the firefly.
     * @param light {@code true} if it shines.
     * @param cut {@code true} just after a change of the level.
     * @param message What to say.
     */
    private void blink(int index, boolean light, boolean cut, String message)
    {
        final int before = blinks[index];
        if (light == before > 0)
        {
            blinks[index] += light ? 1 : -1;
            assertTrue(blinks[index] <= FireflyField.LONGEST_LIGHT, () -> "a light: " + message);
        }
        else
        {
            // One that comes out of the view may be anywhere between two lights
            assertTrue(light
                       || cut
                       || before >= FireflyField.SHORTEST_LIGHT - 2
                       || lives[index] < FireflyField.LONGEST_LIGHT,
                       () -> "a light of " + before + ": " + message);
            assertTrue(!light || -before >= FireflyField.SHORTEST_DARK - 2 || lives[index] < FireflyField.LONGEST_DARK,
                       () -> "a dark of " + -before + ": " + message);
            blinks[index] = light ? 1 : -1;
        }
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
     * Check where the fireflies are: in no ground nor just over one, apart from each other when they shine.
     */
    private void assertPlaces()
    {
        for (int i = 0; i < here.length; i++)
        {
            if (here[i])
            {
                for (int line = 0; line < FireflyField.OVER_GROUND; line += Scale.TILE_PIXELS / 2)
                {
                    assertTrue(!AirGround.isGround(air, columns[i], lines[i] + line), "over the ground");
                }
                assertTrue(air.getLevelY(lines[i]) >= Floors.RIDE + FireflyField.OVER_GROUND - SMALL, "over the road");
                for (int j = 0; j < i; j++)
                {
                    assertTrue(!here[j]
                               || opacities[i] * opacities[j] == 0.0
                               || Math.hypot(columns[i] - columns[j], lines[i] - lines[j]) > APART,
                               "no swarm");
                }
            }
        }
    }

    /**
     * Test the grounds: the one of the ride in the whole forest, whose tiles have none; the decks of the ship, each one
     * at the top of a solid tile, and the ground of the ride under it.
     */
    @Test
    void testFloors()
    {
        assertEquals(Floors.RIDE, Scale.toPixels(Heroes.RIDE_GROUND), SMALL);
        final TileMap forest = ride.getLayers().getMaps().get(0);
        final Places road = Floors.of(forest);
        assertEquals(forest.getWidth() * Scale.TILE_PIXELS, road.getCount());
        for (int i = 0; i < road.getCount(); i++)
        {
            assertEquals(Floors.RIDE, road.getHeight(i));
            assertEquals(i, road.getColumn(i));
        }
        final TileMap map = ship.getLayers().getMaps().get(0);
        final Places decks = Floors.of(map);
        int low = 0;
        for (int i = 0; i < decks.getCount(); i++)
        {
            final int tx = decks.getColumn(i) / Scale.TILE_PIXELS;
            final int ty = decks.getHeight(i) / Scale.TILE_PIXELS;
            final boolean road80 = decks.getHeight(i) == Floors.RIDE;
            assertTrue(road80 || AirGround.isGround(map, tx, ty - 1) && !AirGround.isGround(map, tx, ty));
            low += road80 ? 1 : 0;
        }
        assertEquals(map.getWidth() * Scale.TILE_PIXELS, low, "nothing solid under the hull");
        assertTrue(decks.getCount() > 2 * low, "decks: " + decks.getCount());
    }

    /**
     * Test the fireflies of a view that does not move, over an hour: few that shine at once, at times none, never many;
     * lives inside their bounds; each one in its place.
     * 
     * @param airship {@code true} in 5-e, {@code false} in 5-1.
     * @param left The left of the view.
     * @param top The top of the view, from the bottom of the level.
     * @param fewest The fewest at once on average.
     * @param most The most at once on average.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "false, 200, 240, 3.0, 4.5", "false, 4000, 300, 3.0, 4.5", "false, 7900, 280, 3.0, 4.5",
        "true, 600, 240, 2.5, 4.5", "true, 1500, 900, 1.2, 4.0"
    })
    void testStill(boolean airship, int left, int top, double fewest, double most)
    {
        if (airship)
        {
            air.enter(setup(ship));
        }
        final PlacedView view = new PlacedView(left, top, WIDTH, HEIGHT);
        final int steps = 60 * MINUTE;
        final int[] times = new int[here.length + 1];
        int behind = 0;
        int large = 0;
        int ended = 0;
        long sum = 0L;
        for (int step = 0; step < steps; step++)
        {
            final int[] before = lives.clone();
            final int seen = step(view, -1.0, step);
            sum += seen;
            times[seen]++;
            for (int i = 0; i < here.length; i++)
            {
                if (before[i] > 1 && lives[i] < before[i])
                {
                    final int life = before[i];
                    assertTrue(life >= FireflyField.SHORTEST_LIFE - 1 && life <= FireflyField.LONGEST_LIFE + 1,
                               () -> "a life of " + life);
                    ended++;
                    behind += field.isBehind(i) ? 1 : 0;
                    large += field.getSize(i);
                }
            }
            if (step % Scale.RATE == 0)
            {
                assertPlaces();
            }
        }
        final double mean = (double) sum / steps;
        assertTrue(mean > fewest && mean < most, "at once: " + mean);
        assertTrue(times[0] > steps / 500, "times without any: " + times[0]);
        int many = 0;
        for (int i = 10; i < times.length; i++)
        {
            many += times[i];
        }
        assertTrue(many < steps / 200, "seldom many: " + many);
        assertEquals(0.4, (double) behind / ended, 0.05, "behind the tiles");
        assertEquals(0.5, (double) large / ended, 0.05, "of each size");
    }

    /**
     * Test the ride and faster cameras: as many are met as in a view that does not move, none comes nor goes at an edge
     * while it shines.
     * 
     * @param speed The pixels by step, 3 in the ride.
     */
    @ParameterizedTest
    @ValueSource(ints = {3, -3, 12})
    void testRun(int speed)
    {
        final int length = 8000;
        final PlacedView view = new PlacedView(speed > 0 ? 0 : length, 280, WIDTH, HEIGHT);
        int met = 0;
        int step = 0;
        for (int i = 0; i < 10; i++)
        {
            view.cut(speed > 0 ? 0 : length, 280);
            for (int x = 0; x < length; x += Math.abs(speed))
            {
                view.move(speed, 0);
                met += step(view, -1.0, step);
                step++;
            }
        }
        final double mean = (double) met / step;
        assertTrue(mean > 2.5 && mean < 5.0, "at once in a run: " + mean);
    }

    /**
     * Test the switch from the ride to the airship, whose decks are elsewhere: a firefly in a deck there goes out, none
     * jumps, and all are at their place soon.
     */
    @Test
    void testCut()
    {
        final PlacedView view = new PlacedView(1000, 240, WIDTH, HEIGHT);
        int step = 0;
        int out = 0;
        for (int i = 0; i < 40; i++)
        {
            air.enter(setup(ride));
            view.cut(1000, 240);
            for (int j = 0; j < MINUTE / 4; j++)
            {
                step(view, -1.0, step);
                step++;
            }
            final boolean[] before = here.clone();
            air.enter(setup(ship));
            // A deck across the view
            view.cut(1500, 420);
            changed = step;
            for (int j = 0; j < FireflyField.GOING + 3; j++)
            {
                step(view, -1.0, step);
                for (int k = 0; k < here.length; k++)
                {
                    out += before[k] && !here[k] ? 1 : 0;
                    before[k] = before[k] && here[k];
                }
                step++;
            }
            assertPlaces();
        }
        assertTrue(out > 40, "gone out: " + out);
    }

    /**
     * Test a water that rises: it takes the fireflies up and none is under it.
     */
    @Test
    void testRise()
    {
        final PlacedView view = new PlacedView(1000, 240, WIDTH, HEIGHT);
        int up = 0;
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            step(view, 100.0 - 60.0 * Math.cos(step * 0.006), step);
            for (int i = 0; i < here.length; i++)
            {
                final double lowest = air.getSurface() - FireflyField.OVER_WATER;
                assertTrue(!here[i] || lines[i] <= lowest + SMALL, "over the water");
                up += here[i] && lines[i] >= lowest - SMALL ? 1 : 0;
            }
        }
        assertTrue(up > 0, "taken up");
    }

    /**
     * Test two views: the same fireflies from the same seed at the same place, others where the view is elsewhere.
     */
    @Test
    void testSeed()
    {
        final AmbienceSetup setup = setup(ride);
        final Air second = new Air(setup);
        final FireflyField other = new FireflyField(setup, DENSITY, new RandomSource(5L));
        final PlacedView view = new PlacedView(1000, 240, WIDTH, HEIGHT);
        for (int step = 0; step < MINUTE; step++)
        {
            view.move(2, 0);
            step(view, -1.0, step);
            second.follow(view, Double.NEGATIVE_INFINITY);
            other.step(second);
            for (int i = 0; i < here.length; i++)
            {
                assertEquals(here[i], other.isHere(i));
                assertEquals(columns[i], other.getColumn(i, 1.0));
                assertEquals(field.getOpacity(i, 0.5), other.getOpacity(i, 0.5));
            }
        }
    }

    /**
     * Test the pictures: a heart of one pixel or of two by two, a faint glow around it, softer and softer, nothing at
     * the edge of the cell.
     */
    @Test
    void testPictures()
    {
        final TilePicture picture = FireflyPictures.create(new ThemeAmbience(ThemeAmbience.Kind.FIREFLIES,
                                                                             DENSITY,
                                                                             List.of(7, 2),
                                                                             0.0));
        final int side = FireflyPictures.SIDE;
        assertEquals(FireflyPictures.SIZES * side, picture.getWidth());
        assertEquals(side, picture.getHeight());
        final int[] pixels = picture.createPixels();
        for (int size = 0; size < FireflyPictures.SIZES; size++)
        {
            int hearts = 0;
            for (int i = 0; i < side * side; i++)
            {
                final int index = i / side * picture.getWidth() + size * side + i % side;
                final int opacity = pixels[index] >>> 24;
                final int register = picture.getRegisters()[index];
                hearts += register == 2 ? 1 : 0;
                assertTrue(register == 2 ? opacity > 230 : opacity < 150, "a heart in a faint glow");
                assertTrue(i % side > 0 && i >= side || opacity == 0, "nothing at the edge");
            }
            assertEquals((size + 1) * (size + 1), hearts);
            final int middle = side / 2 * picture.getWidth() + size * side + side / 2;
            for (int i = middle + 1; i < middle + side / 2 - 1; i++)
            {
                assertTrue(pixels[i] >>> 24 >= pixels[i + 1] >>> 24, "softer to the edge");
            }
            assertEquals(7, picture.getRegisters()[middle + 2]);
        }
    }
}
