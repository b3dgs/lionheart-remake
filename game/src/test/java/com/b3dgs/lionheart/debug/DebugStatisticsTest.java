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
package com.b3dgs.lionheart.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.debug.DebugOverlay;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link DebugStatistics}: the statistics of the engine over the frame, switched by their action.
 */
final class DebugStatisticsTest
{
    /**
     * Test the switch: hidden at the start, shown then hidden by the key.
     */
    @Test
    void testSwitch()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CommandBuffer frame = new CommandBuffer(320, 240, 64);
        try (DebugStatistics statistics = DebugStatistics.create(Game.createResources(), renderer))
        {
            assertTrue(draw(statistics, renderer, frame, input).isEmpty());
            input.press(Key.F);
            assertTrue(draw(statistics, renderer, frame, input).size() > 0);
            assertTrue(draw(statistics, renderer, frame, input).size() > 0, "still held");
            input.release(Key.F);
            assertTrue(draw(statistics, renderer, frame, input).size() > 0);
            input.press(Key.F);
            assertTrue(draw(statistics, renderer, frame, input).isEmpty());
        }
    }

    /**
     * Test the place: at the bottom left of the frame, whole inside the smallest one and the largest one.
     * 
     * @param width The width of the frame.
     * @param height The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "280, 208", "320, 240", "426, 240", "640, 480"
    })
    void testPlace(int width, int height)
    {
        final RecordingBackend renderer = new RecordingBackend();
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CommandBuffer frame = new CommandBuffer(width, height, 64);
        try (DebugStatistics statistics = DebugStatistics.create(Game.createResources(), renderer))
        {
            input.press(Key.F);
            double bottom = 0.0;
            for (int i = 0; i < 200; i++)
            {
                for (final RenderCommand command : draw(statistics, renderer, frame, input))
                {
                    final double right = command.getX() + (double) command.getSourceWidth() * command.getScaleX();
                    final double low = command.getY() + (double) command.getSourceHeight() * command.getScaleY();
                    assertTrue(command.getX() >= 0.0F && right <= width, "column " + command.getX());
                    assertTrue(command.getY() >= 0.0F && low <= height, "line " + command.getY());
                    bottom = Math.max(bottom, low);
                }
            }
            assertEquals(height, bottom);
        }
    }

    /**
     * Run a step then draw a frame.
     * 
     * @param statistics The statistics.
     * @param renderer The renderer.
     * @param frame The frame.
     * @param input The input.
     * @return What the statistics drew.
     */
    private static List<RenderCommand> draw(DebugStatistics statistics,
                                            RecordingBackend renderer,
                                            CommandBuffer frame,
                                            InputState input)
    {
        input.advance();
        statistics.step(input);
        frame.clear();
        statistics.render(frame, renderer, Scale.STEP_SECONDS);
        return FrameEntries.ofLayer(frame, DebugOverlay.DEFAULT_LAYER);
    }
}
