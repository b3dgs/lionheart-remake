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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link FirstScene}.
 */
final class FirstSceneTest
{
    /** Width of the test frame. */
    private static final int WIDTH = 320;
    /** Height of the test frame. */
    private static final int HEIGHT = 240;
    /** Capacity of the test frame. */
    private static final int CAPACITY = 16;
    /** Simulated duration of a run, in seconds. */
    private static final double RUN_SECONDS = 2.0;
    /** Simulated duration of a frame, in nanoseconds: 100 frames per second. */
    private static final long FRAME_NANOS = 10_000_000L;
    /** Precision of a simulated time, in seconds. */
    private static final double PRECISION = 1.0E-9;

    /**
     * Create a scene.
     * 
     * @return The scene, with one player.
     */
    private static FirstScene create()
    {
        return new FirstScene(new CommandBuffer(WIDTH, HEIGHT, CAPACITY),
                              new ViewSize(WIDTH, HEIGHT),
                              Actions.createPlayers(1));
    }

    /**
     * Test that each update advances the steps and the simulated time.
     */
    @Test
    void testUpdate()
    {
        final FirstScene scene = create();
        scene.enter();
        assertEquals(0L, scene.getSteps());

        scene.update(Scale.STEP_SECONDS);
        scene.update(Scale.STEP_SECONDS);

        assertEquals(2L, scene.getSteps());
        assertEquals(2 * Scale.STEP_SECONDS, scene.getTime(), PRECISION);
        assertEquals(1, scene.getSimulation().getPlayerCount());
        assertEquals(0, scene.getView().getPlayer());
        scene.exit();
        scene.dispose();
    }

    /**
     * Test that the empty world draws nothing: the frame stays black.
     */
    @Test
    void testRender()
    {
        final CommandBuffer frame = new CommandBuffer(WIDTH, HEIGHT, CAPACITY);
        final FirstScene scene = new FirstScene(frame, new ViewSize(WIDTH, HEIGHT), Actions.createPlayers(1));

        scene.render(0.0, Scale.STEP_SECONDS);

        assertEquals(0, frame.size());
        assertSame(scene.getView().getCamera(), scene.getView().getView().getCamera());
    }

    /**
     * Test that the scene runs {@link Scale#RATE} steps per simulated second in a loop of the game, whatever the
     * rate of the frames.
     */
    @Test
    void testRate()
    {
        final long[] nanos =
        {
            0L
        };
        final FirstScene scene = create();
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE), () -> nanos[0], new Log(), scene::update, (a, d) ->
        {
            // Nothing presented without a renderer.
        });
        loop.iterate();
        final long end = Math.round(RUN_SECONDS * 1.0E9);
        while (nanos[0] < end)
        {
            nanos[0] += FRAME_NANOS;
            loop.iterate();
        }

        assertEquals(Math.round(RUN_SECONDS * Scale.RATE), scene.getSteps());
        assertEquals(RUN_SECONDS, scene.getTime(), PRECISION);
    }
}
