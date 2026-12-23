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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Follow the options of the picture from the file {@code options.json} to the frame drawn: the flicker of the original
 * (requirement V4) and its 25 pictures per second in the flight (requirement V5).
 */
final class OptionsPictureTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps before the frames. */
    private static final int STEPS = 20;
    /** Steps of the flight before the frames: the screen scrolls. */
    private static final int FLIGHT_STEPS = 100;
    /** A part of a step before its middle. */
    private static final double EARLY = 0.1;
    /** A part of a step after its middle. */
    private static final double LATE = 0.9;

    /**
     * Load a stage with an options file, on a display.
     * 
     * @param id The stage.
     * @param option The member of the options file.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The stage.
     */
    private static DrawnStage load(String id, String option, int refreshRate)
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 1, " + option + "}")
                                                                                               .getBytes(StandardCharsets.UTF_8));
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
        final Saves saves = new Saves(storage, new Log());
        saves.loadOptions();
        return new DrawnStage(id, SIZE, services ->
        {
            final PlayServices base = new PlayServices(services.resources(),
                                                       services.textures(),
                                                       services.strings(),
                                                       AudioSetup.createSilent(services.resources()),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
            return new MenuScenes(base,
                                  scene ->
                                  {
                                      // Not switched
                                  },
                                  new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                                  SIZE,
                                  Actions.createPlayers(1),
                                  false,
                                  filter -> true,
                                  refreshRate).getServices();
        });
    }

    /**
     * Draw the picture of 1-1, whose sky alternates, after an even number of steps.
     * 
     * @param flicker The option saved.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The pixels.
     */
    private static int[] sky(boolean flicker, int refreshRate)
    {
        try (DrawnStage stage = load("1-1", "\"originalFlicker\": " + flicker, refreshRate))
        {
            stage.step(STEPS);
            assertTrue(stage.getDrawing().getPicture(0).getAlternation().isAlternating());
            return stage.draw(1.0);
        }
    }

    /**
     * Test the flicker saved on a display of 50 hertz or a multiple of it: the picture is not the one of the mean.
     * 
     * @param refreshRate The refresh rate of the display, hertz.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        50, 100
    })
    void testFlicker(int refreshRate)
    {
        assertFalse(Arrays.equals(sky(false, refreshRate), sky(true, refreshRate)));
    }

    /**
     * Test the flicker saved on a display of another rate, or of a rate not known: it is not applied, the picture is
     * the one of the mean.
     * 
     * @param refreshRate The refresh rate of the display, hertz.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        60, 144, 0
    })
    void testFlickerNotOffered(int refreshRate)
    {
        assertArrayEquals(sky(false, refreshRate), sky(true, refreshRate));
    }

    /**
     * Test the 25 pictures per second saved, in 6-1: two steps by picture and nothing in between, after an odd number of
     * steps the state before the last one, after an even number the state after it; without the option the screen
     * scrolls between two steps.
     */
    @Test
    void testHalfRate()
    {
        try (DrawnStage half = load("6-1", "\"originalHalfRate\": true", 60);
             DrawnStage full = load("6-1", "\"originalHalfRate\": false", 60))
        {
            assertTrue(half.getPlay().getView(0).getPictureOptions().halfRate());
            assertFalse(full.getPlay().getView(0).getPictureOptions().halfRate());
            half.step(FLIGHT_STEPS);
            full.step(FLIGHT_STEPS);
            int moved = 0;
            for (int i = 0; i < 4; i++)
            {
                half.step(1);
                full.step(1);
                assertEquals(full.getPlay().getSteps(), half.getPlay().getSteps());
                final double shown = half.getPlay().getSteps() % 2 == 0 ? 1.0 : 0.0;
                assertArrayEquals(full.draw(shown), half.draw(EARLY));
                assertArrayEquals(full.draw(shown), half.draw(LATE));
                moved += Arrays.equals(full.draw(EARLY), full.draw(LATE)) ? 0 : 1;
            }
            assertTrue(moved > 0, "drawn between two steps without the option");
        }
    }
}
