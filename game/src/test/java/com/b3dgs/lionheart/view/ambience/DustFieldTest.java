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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the dust of the lava in 4-1 and the sand of the desert in d-1 (docs/remake/themes.md, "Dust and sand").
 */
final class DustFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** The top of the waves of the lava of 4-1, from the bottom of the level. */
    private static final double LAVA = 46.0;
    /** The surface of the lava: the middle of the waves. */
    private static final int SURFACE = 38;
    /** Steps of five minutes. */
    private static final int STEPS = 15000;
    /** Steps between two looks. */
    private static final int LOOK = 25;
    /** The largest change of the opacity in a step, with the rounding. */
    private static final double FADE = 0.0401;
    /** Rounding of the places. */
    private static final double SMALL = 1.0E-6;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the levels. */
    private final SheetGroup group = new SheetGroup(new ImageCache(resources, textures));
    /** The maps of the level, {@code null} before it is loaded. */
    private LevelMaps maps;

    /**
     * Load a level.
     * 
     * @param level The key of the level.
     * @return What the ambience is drawn from.
     */
    private AmbienceSetup load(String level)
    {
        maps = LevelMaps.create(new LevelLoader(resources).load(new ResourceKey(level)), group, resources);
        return new AmbienceSetup(textures, WIDTH, HEIGHT, maps.getLayers().getMaps().get(0), Places.NONE, 2, 3, 3, 8);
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
     * Count the grains of a picture.
     * 
     * @param drawing The dust.
     * @param view The view.
     * @param low The lowest line counted, from the bottom of the level.
     * @param high The highest line, excluded.
     * @param left The first column of the view counted.
     * @param right The last column, excluded.
     * @return The number of pixels seen at more than half of their opacity.
     */
    private static int count(AmbienceDrawing drawing, PlacedView view, int low, int high, int left, int right)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        drawing.render(commands, view, 1.0, 1);
        final RenderCommand command = new RenderCommand();
        int count = 0;
        for (int i = 0; i < commands.size(); i++)
        {
            commands.readEntry(i, command);
            final int line = view.getPixelTop(1.0) - Math.round(command.getY());
            if (command.getSourceWidth() == 1
                && command.getAlpha() > 0.5F
                && line >= low
                && line < high
                && command.getX() >= left
                && command.getX() < right)
            {
                count++;
            }
        }
        return count;
    }

    /**
     * Create the dust of 4-1 as its theme has it.
     * 
     * @return The dust.
     */
    private AmbienceDrawing createLava()
    {
        final AmbienceSetup setup = load("worlds/world-4/levels/4-1/level.json");
        final ThemeAmbience theme = ThemeParts.load(resources, new ResourceKey("worlds/world-4/theme/4-1.json"))
                                              .ambience();
        assertEquals(ThemeAmbience.Kind.DUST, theme.kind());
        return new AmbienceDrawing(theme, setup);
    }

    /**
     * Test the grains by square meter with the height over the lava, on average in five minutes: many just over it, few
     * at the height of the platforms, almost none at the top of the stage, whatever the line on the screen. The mean
     * heights are 20 % larger than at first: 0.62, 0.18, 0.033 and 0.005 grains at 32, 100, 200 and 300 lines then,
     * 0.74, 0.26, 0.06 and 0.015 now.
     * 
     * @param top The top of the view, from the bottom of the level.
     * @param height The height over the lava of the lowest line counted, 32 lines being counted.
     * @param least The least grains by square meter.
     * @param most The most.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "240, 0, 0.7, 1.4", "270, 0, 0.7, 1.4", "240, 32, 0.6, 0.9", "240, 100, 0.19, 0.35", "380, 100, 0.19, 0.35",
        "400, 200, 0.04, 0.09", "500, 300, 0.005, 0.03"
    })
    void testHeight(int top, int height, double least, double most)
    {
        final PlacedView view = new PlacedView(2000, top, WIDTH, HEIGHT);
        try (AmbienceDrawing drawing = createLava())
        {
            long sum = 0L;
            for (int step = 0; step < STEPS; step++)
            {
                drawing.step(view, LAVA);
                if (step % LOOK == 0)
                {
                    sum += count(drawing, view, SURFACE + height, SURFACE + height + 32, 0, WIDTH);
                }
            }
            final double mean = sum / Scale.toMeters(WIDTH) / Scale.toMeters(32.0) / (STEPS / LOOK);
            assertTrue(mean >= least && mean <= most, "grains by square meter: " + mean);
        }
    }

    /**
     * Test the dust over the lava in time: it comes and goes, never at once, and not in the whole view at the same time.
     * At most 360 grains, 20 % more than before the dust went 20 % higher.
     */
    @Test
    void testChange()
    {
        final PlacedView view = new PlacedView(2000, HEIGHT, WIDTH, HEIGHT);
        try (AmbienceDrawing drawing = createLava())
        {
            int least = Integer.MAX_VALUE;
            int most = 0;
            int apart = 0;
            for (int step = 0; step < STEPS; step++)
            {
                drawing.step(view, LAVA);
                if (step > LOOK && step % LOOK == 0)
                {
                    final int left = count(drawing, view, 0, HEIGHT, 0, WIDTH / 2);
                    final int right = count(drawing, view, 0, HEIGHT, WIDTH / 2, WIDTH);
                    least = Math.min(least, left + right);
                    most = Math.max(most, left + right);
                    apart += left > 2 * right || right > 2 * left ? 1 : 0;
                }
            }
            assertTrue(least < 60 && most > 3 * least && most < 360, "from " + least + " to " + most);
            assertTrue(apart > STEPS / LOOK / 10, "clear air beside a puff: " + apart);
        }
    }

    /**
     * Test the puffs: from none to the strength of the gust, without a jump from a step nor a column to the next.
     */
    @Test
    void testPuffs()
    {
        final Air air = new Air(load("worlds/world-4/levels/4-1/level.json"));
        air.follow(new PlacedView(2000, HEIGHT, WIDTH, HEIGHT), LAVA);
        final Puffs puffs = new Puffs(WIDTH, new RandomSource(1L));
        double least = 1.0;
        double most = 0.0;
        double before = -1.0;
        for (int step = 0; step < STEPS; step++)
        {
            air.blow(1.6, 0.8);
            puffs.step(air);
            final double now = puffs.get(200.0);
            assertTrue(before < 0.0 || Math.abs(now - before) < 0.05, "no jump at " + step);
            assertEquals(now, puffs.get(201.0), 0.05);
            before = now;
            least = Math.min(least, now);
            most = Math.max(most, now);
        }
        assertEquals(0.0, least, 0.01);
        assertEquals(0.8, most, 0.01);
    }

    /**
     * Test the sand on the ground of d-1, the camera still, then running over the hill: each grain is over a ground, near
     * it, goes on without a jump and never comes nor goes at once in the view.
     * 
     * @param speed The pixels by step that the camera runs.
     */
    @ParameterizedTest
    @CsvSource({"0", "2", "-2"})
    void testGround(int speed)
    {
        final PlacedView view = new PlacedView(800, HEIGHT, WIDTH, HEIGHT);
        final Air air = new Air(load("worlds/desert/levels/d-1/level.json"));
        final RandomSource random = new RandomSource(3L);
        final double width = WIDTH + 160.0;
        final Puffs puffs = new Puffs(width, random);
        final DustField field = new DustField(width, 100, new DustField.Look(1, 12.0, 1.0, 1.0), true, puffs, random);
        final double[] opacities = new double[field.getCount()];
        int seen = 0;
        int low = 0;
        for (int step = 0; step < STEPS / 5; step++)
        {
            view.move(step / 200 % 2 == 0 ? speed : -speed, 0);
            air.follow(view, Double.NEGATIVE_INFINITY);
            air.blow(-4.0, 1.0);
            puffs.step(air);
            field.step(air);
            for (int i = 0; i < field.getCount(); i++)
            {
                air.show(view, 0.0, 0);
                final double fromX = field.getDrawnX(air, i) + view.getPixelLeft(0.0);
                final double fromY = field.getDrawnY(air, i);
                final double before = field.getOpacity(air, i);
                air.show(view, 1.0, 0);
                final double column = field.getDrawnX(air, i);
                final double now = field.getOpacity(air, i);
                if (step > 0 && now > 0.0 && before > 0.0 && column > 0.0 && column < WIDTH)
                {
                    seen++;
                    low += air.getDrawnY(field.getFloor(i), 1.0) - field.getDrawnY(air, i) < 20.0 ? 1 : 0;
                    assertEquals(opacities[i], before, SMALL, "no jump at " + step);
                    assertEquals(before, now, FADE);
                    assertEquals(fromX - 1.28, column + view.getPixelLeft(1.0), 0.4, "with the wind");
                    assertEquals(fromY, field.getDrawnY(air, i), 6.5, "along the ground");
                    assertTrue(now < 0.99 || DustField.getFloor(air, field.getX(air, i), field.getFloor(i)) < 1.0E6);
                }
                opacities[i] = now;
            }
        }
        assertTrue(seen > STEPS && low > seen * 3 / 4, low + " of " + seen);
    }
}
