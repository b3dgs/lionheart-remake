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
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.theme.ThemeAmbience;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the particles of the ambience of a theme (docs/remake/themes.md, "Ambience").
 */
final class AmbienceDrawingTest
{
    /** Width of the view. */
    private static final int WIDTH = PlayerView.ORIGINAL_WIDTH;
    /** Height of the view. */
    private static final int HEIGHT = PlayerView.ORIGINAL_HEIGHT;
    /** Steps after which a flake has moved by some pixels. */
    private static final int STILL_STEPS = 10;
    /** Steps of the longest test. */
    private static final int STEPS = 1000;

    /**
     * Get the theme of 1-1 with snow.
     * 
     * @return The change of the theme.
     */
    private static UnaryOperator<ThemeParts> snow()
    {
        return ThemeVariant.of("\"version\": 1,",
                               "\"ambience\": {\"kind\": \"snow\", \"density\": 0.3, \"color\": \"0f0\"},");
    }

    /**
     * Draw particles alone.
     * 
     * @param drawing The particles.
     * @return The mean line of those in the view and their number.
     */
    private static double[] measure(AmbienceDrawing drawing)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 4096);
        drawing.render(commands, 1.0);
        final RenderCommand command = new RenderCommand();
        double sum = 0.0;
        int seen = 0;
        for (int i = 0; i < commands.size(); i++)
        {
            commands.readEntry(i, command);
            assertEquals(StagePicture.LAYER_AMBIENCE, command.getLayer());
            if (command.getX() >= 0 && command.getX() < WIDTH && command.getY() >= 0 && command.getY() < HEIGHT)
            {
                sum += command.getY();
                seen++;
            }
        }
        return new double[]
        {
            sum / seen, seen
        };
    }

    /**
     * Test each kind in a view that does not move: about its density at every time, 0.3 by square of 16 pixels.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "SNOW", "EMBERS", "DUST"
    })
    void testDensity(ThemeAmbience.Kind kind)
    {
        final RecordingBackend textures = new RecordingBackend();
        final PlayerView view = new PlayerView(0, new ViewSize(WIDTH, HEIGHT));
        try (AmbienceDrawing drawing = new AmbienceDrawing(new ThemeAmbience(kind, 0.3, 0xFFFFFF, 0.5), view, textures))
        {
            final double expected = 0.3 * WIDTH * HEIGHT / 256.0;
            for (int i = 0; i < STEPS; i++)
            {
                drawing.step(Double.NEGATIVE_INFINITY);
                if (i % 100 == 0)
                {
                    assertEquals(expected, measure(drawing)[1], expected / 2.0, "step " + i);
                }
            }
        }
    }

    /**
     * Test the way of the particles: the same seed gives the same ones, and none is under the surface of the water but
     * the embers.
     */
    @Test
    void testWater()
    {
        final PlayerView view = new PlayerView(0, new ViewSize(WIDTH, HEIGHT));
        final ThemeAmbience snow = new ThemeAmbience(ThemeAmbience.Kind.SNOW, 0.5, 0xFFFFFF, 0.0);
        final ThemeAmbience embers = new ThemeAmbience(ThemeAmbience.Kind.EMBERS, 0.5, 0xFFFFFF, 0.0);
        final double middle = view.getPixelTop(1.0) - HEIGHT / 2.0;
        try (AmbienceDrawing first = new AmbienceDrawing(snow, view, new RecordingBackend());
             AmbienceDrawing second = new AmbienceDrawing(snow, view, new RecordingBackend());
             AmbienceDrawing fire = new AmbienceDrawing(embers, view, new RecordingBackend()))
        {
            for (int i = 0; i < STEPS; i++)
            {
                first.step(middle);
                second.step(middle);
                fire.step(middle);
            }
            assertArrayEquals(measure(first), measure(second));
            assertTrue(measure(first)[0] < HEIGHT / 3.0, "in the half above the water");
            assertEquals(HEIGHT / 2.0, measure(fire)[0], HEIGHT / 8.0, "in the whole view");
            assertEquals(first.getCount(), second.getCount());
        }
    }

    /**
     * Test the picture of a stage: no particle before the first step, then some over it, moved by each step, and the
     * same picture when it is drawn twice in a step.
     */
    @Test
    void testPicture()
    {
        try (PictureRig rig = ThemeVariant.draw(snow(), PictureHook.NONE);
             PictureRig plain = ThemeVariant.draw(UnaryOperator.identity(), PictureHook.NONE))
        {
            assertArrayEquals(plain.draw(), rig.draw());
            rig.getPicture().step();
            plain.getPicture().step();
            final int[] snowed = rig.draw().clone();
            assertFalse(Arrays.equals(plain.draw(), snowed));
            assertArrayEquals(snowed, rig.draw());
            for (int i = 0; i < STILL_STEPS; i++)
            {
                rig.getPicture().step();
            }
            assertFalse(Arrays.equals(snowed, rig.draw()));
        }
    }
}
