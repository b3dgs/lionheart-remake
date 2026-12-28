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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the banks of the fog (docs/remake/themes.md, "Fog") in the spider cave 2-1.
 */
final class FogFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Left of the view. */
    private static final int LEFT = 980;
    /** Top of the view, from the bottom of the level: the floor is in its lower half. */
    private static final int TOP = 310;
    /** Line of the floor in the left half of the view, from the bottom of the level. */
    private static final int FLOOR = 128;
    /** Right of the level. */
    private static final int RIGHT = 2000;
    /** Steps of ten minutes. */
    private static final int STEPS = 30000;
    /** Pixels between two places looked at in the view. */
    private static final int CELL = 8;
    /** Part of the opacity of a cloud under which it is not seen. */
    private static final double FAINT = 0.04;
    /** Longest way of the fog in a step without wind, pixels: 10 % more since its drift is 10 % faster. */
    private static final double DRIFT = 0.176;
    /** Largest change of the opacity of a cloud in a step. */
    private static final double FADE = 0.01;
    /** Rounding of the places. */
    private static final double SMALL = 1.0E-6;

    /** The sheets of the level. */
    private final SheetGroup group;
    /** The maps of the level. */
    private final LevelMaps maps;
    /** What the ambience is drawn from. */
    private final AmbienceSetup setup;
    /** The view. */
    private final PlacedView view = new PlacedView(LEFT, TOP, WIDTH, HEIGHT);
    /** The opacities of the pictures of the clouds. */
    private final byte[][] pictures = new byte[FogBanks.COUNT][];

    /**
     * Load the tiles.
     */
    FogFieldTest()
    {
        super();

        final Resources resources = Game.createResources();
        final RecordingBackend textures = new RecordingBackend();
        group = new SheetGroup(new ImageCache(resources, textures));
        final ResourceKey level = new ResourceKey("worlds/world-2/levels/2-1/level.json");
        maps = LevelMaps.create(new LevelLoader(resources).load(level), group, resources);
        setup = new AmbienceSetup(textures, WIDTH, HEIGHT, maps.getLayers().getMaps().get(0), Places.NONE, 2, 3, 3, 8);
        for (int i = 0; i < pictures.length; i++)
        {
            pictures[i] = FogBanks.create(new RandomSource(i));
        }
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
     * Move the fog by one step, its strength whole.
     * 
     * @param air The air.
     * @param field The fog.
     * @param view The view.
     */
    private static void step(Air air, FogField field, PlacedView view)
    {
        air.follow(view, Double.NEGATIVE_INFINITY);
        air.blow(0.0, 1.0);
        field.step(air);
        air.show(view, 1.0, 0);
    }

    /**
     * Get the opacity of the fog at a place, 1 for that of a cloud where it is the thickest.
     * 
     * @param air The air.
     * @param field The fog.
     * @param x The column of the view.
     * @param y The line of the view.
     * @return The sum of the opacities.
     */
    private double getFog(Air air, FogField field, int x, int y)
    {
        double sum = 0.0;
        for (int i = 0; i < FogField.COUNT; i++)
        {
            final int column = x - (int) Math.round(field.getDrawnX(air, i)) + FogBanks.WIDTH / 2;
            final int line = y - (int) Math.round(field.getDrawnY(air, i)) + FogBanks.GROUND;
            if (field.isHere(i)
                && Math.clamp(column, 0, FogBanks.WIDTH - 1) == column
                && Math.clamp(line, 0, FogBanks.HEIGHT - 1) == line)
            {
                final int opacity = pictures[field.getPicture(i)][line * FogBanks.WIDTH + column] & 0xFF;
                sum += field.getOpacity(air, i) * opacity / 0xFF;
            }
        }
        return sum;
    }

    /**
     * Get the part of the view where fog is seen.
     * 
     * @param air The air.
     * @param field The fog.
     * @return The part, from 0 to 1.
     */
    private double getCover(Air air, FogField field)
    {
        int cells = 0;
        int seen = 0;
        for (int y = 0; y < HEIGHT; y += CELL)
        {
            for (int x = 0; x < WIDTH; x += CELL)
            {
                cells++;
                seen += getFog(air, field, x, y) > FAINT ? 1 : 0;
            }
        }
        return (double) seen / cells;
    }

    /**
     * Test the drawing while the camera is still or runs: in the level, a cloud goes on from where the last step let
     * it, evenly between two steps, by far less than a pixel; its opacity too. None comes nor goes at once.
     * 
     * @param speed The pixels by step that the camera runs.
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 3, -3})
    void testSmooth(int speed)
    {
        final Air air = new Air(setup);
        final FogField field = new FogField(new RandomSource(4L));
        final double[] places = new double[FogField.COUNT];
        final double[] opacities = new double[FogField.COUNT];
        int seen = 0;
        for (int step = 0; step < STEPS / 10; step++)
        {
            view.move(step / 200 % 2 == 0 ? speed : -speed, 0);
            step(air, field, view);
            for (int i = 0; i < FogField.COUNT; i++)
            {
                air.show(view, 0.0, 0);
                final double from = field.getDrawnX(air, i) + view.getPixelLeft(0.0);
                final double before = field.getOpacity(air, i);
                air.show(view, 0.5, 0);
                final double middle = field.getDrawnX(air, i) + view.getPixelLeft(0.5);
                final double between = field.getOpacity(air, i);
                air.show(view, 1.0, 0);
                final double to = field.getDrawnX(air, i) + view.getPixelLeft(1.0);
                final double now = field.getOpacity(air, i);
                final boolean inView = Math.abs(field.getDrawnX(air, i) - WIDTH / 2.0) < (WIDTH + FogBanks.WIDTH) / 2.0;
                if (field.isHere(i) && inView && step > 0)
                {
                    seen++;
                    assertEquals(opacities[i], before, SMALL, "no jump of the opacity at " + step);
                    assertTrue(before == 0.0 || Math.abs(places[i] - from) < SMALL, "no jump at " + step);
                    assertEquals(from, to, DRIFT, "a slow drift");
                    assertEquals((from + to) / 2.0, middle, SMALL);
                    assertEquals(before, now, FADE, "a slow change");
                    assertEquals((before + now) / 2.0, between, SMALL);
                }
                places[i] = to;
                opacities[i] = field.isHere(i) ? now : 0.0;
            }
        }
        assertTrue(seen > 0);
    }

    /**
     * Test a cut of the camera: the clouds stay where they are in the view, and go on as slowly.
     */
    @Test
    void testCut()
    {
        final Air air = new Air(setup);
        final FogField field = new FogField(new RandomSource(4L));
        step(air, field, view);
        while (getCover(air, field) < 0.1)
        {
            step(air, field, view);
        }
        final double[] places = new double[FogField.COUNT];
        final double[] opacities = new double[FogField.COUNT];
        for (int i = 0; i < FogField.COUNT; i++)
        {
            places[i] = field.getDrawnX(air, i);
            opacities[i] = field.getOpacity(air, i);
        }
        view.cut(100, TOP + 90);
        step(air, field, view);
        for (int i = 0; i < FogField.COUNT; i++)
        {
            if (field.isHere(i) && opacities[i] > 0.0)
            {
                assertEquals(places[i], field.getDrawnX(air, i), DRIFT);
                assertEquals(opacities[i], field.getOpacity(air, i), FADE);
            }
        }
        assertTrue(getCover(air, field) > 0.09, "still there");
    }

    /**
     * Test where and when the fog is, the view still: never in more than half of it, at times nowhere in it, and a
     * place over the floor has fog at times and clear air at others.
     */
    @Test
    void testPresence()
    {
        final Air air = new Air(setup);
        final FogField field = new FogField(new RandomSource(4L));
        final int[] fogs = new int[8];
        double most = 0.0;
        int looks = 0;
        int without = 0;
        for (int step = 0; step < STEPS; step++)
        {
            step(air, field, view);
            if (step % 25 == 0)
            {
                final double cover = getCover(air, field);
                most = Math.max(most, cover);
                looks++;
                without += cover == 0.0 ? 1 : 0;
                for (int i = 0; i < fogs.length; i++)
                {
                    fogs[i] += getFog(air, field, 32 + i * 32, TOP - FLOOR - 10) > FAINT ? 1 : 0;
                }
            }
        }
        assertTrue(most > 0.1 && most < 0.5, "most of the view: " + most);
        assertTrue(without > looks / 5 && without < looks * 4 / 5, "without fog: " + without + " of " + looks);
        for (final int fog : fogs)
        {
            assertTrue(fog > 0 && fog < looks * 2 / 3, "fog and clear air at a place: " + fog + " of " + looks);
        }
    }

    /**
     * Test the banks met by a camera that crosses the stage: some, on a floor, and clear air between them.
     * 
     * @param start The left at the start.
     * @param speed The pixels by step.
     */
    @ParameterizedTest
    @CsvSource({"200, 3", "1550, -3"})
    void testWalk(int start, int speed)
    {
        int clear = 0;
        int foggy = 0;
        for (int seed = 0; seed < 10; seed++)
        {
            view.cut(start, TOP);
            final Air air = new Air(setup);
            final FogField field = new FogField(new RandomSource(seed));
            while (view.getPixelLeft(1.0) >= 200 && view.getPixelLeft(1.0) + WIDTH <= RIGHT)
            {
                view.move(speed, 0);
                step(air, field, view);
                if (view.getPixelLeft(1.0) % 50 < 3)
                {
                    final boolean fog = getCover(air, field) > 0.0;
                    foggy += fog ? 1 : 0;
                    clear += fog ? 0 : 1;
                }
                for (int i = 0; i < FogField.COUNT; i++)
                {
                    if (field.isHere(i))
                    {
                        final double line = view.getPixelTop(1.0) - field.getDrawnY(air, i);
                        assertEquals(0.0, line % 16.0, SMALL, "on the top of a tile");
                    }
                }
            }
        }
        assertTrue(foggy > clear / 4 && clear > foggy / 4, foggy + " with fog, " + clear + " without");
    }

    /**
     * Test the seed: the same fog from the same one, another from another one.
     */
    @Test
    void testSeed()
    {
        assertEquals(describe(5L), describe(5L));
        assertNotEquals(describe(5L), describe(6L));
    }

    /**
     * Describe a fog after a minute.
     * 
     * @param seed The seed.
     * @return The places and the opacities.
     */
    private String describe(long seed)
    {
        final Air air = new Air(setup);
        final FogField field = new FogField(new RandomSource(seed));
        final StringBuilder text = new StringBuilder();
        for (int step = 0; step < STEPS / 10; step++)
        {
            step(air, field, view);
            for (int i = 0; i < FogField.COUNT && step % 100 == 0; i++)
            {
                if (field.isHere(i))
                {
                    text.append(field.getPicture(i))
                        .append(' ')
                        .append(field.getDrawnX(air, i))
                        .append(' ')
                        .append(field.getDrawnY(air, i))
                        .append(' ')
                        .append(field.getOpacity(air, i))
                        .append('\n');
                }
            }
        }
        return text.toString();
    }

    /**
     * Test the pictures of the clouds: soft, clear at their edges, thick near the ground, thin above.
     */
    @Test
    void testBanks()
    {
        for (final byte[] picture : pictures)
        {
            assertEquals(FogBanks.WIDTH * FogBanks.HEIGHT, picture.length);
            final long[] lines = new long[FogBanks.HEIGHT];
            int most = 0;
            for (int i = 0; i < picture.length; i++)
            {
                final int value = picture[i] & 0xFF;
                final int column = i % FogBanks.WIDTH;
                final int line = i / FogBanks.WIDTH;
                lines[line] += value;
                most = Math.max(most, value);
                final boolean edge = column == 0
                                     || column == FogBanks.WIDTH - 1
                                     || line == 0
                                     || line == FogBanks.HEIGHT - 1;
                assertFalse(edge && value > 1, "clear at the edges");
                assertTrue(column == 0 || Math.abs(value - (picture[i - 1] & 0xFF)) <= 10, "soft at " + i);
            }
            assertTrue(most > 0x80, "thick: " + most);
            assertTrue(lines[FogBanks.GROUND - 10] > 2 * lines[FogBanks.GROUND - 50], "low");
        }
        assertArrayEquals(pictures[0], FogBanks.create(new RandomSource(0L)));
    }
}
