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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Acceptance of batch G01: an empty world steps 50 times per second and draws at 60 and at 144 pictures per second
 * with the right interpolation. An object at constant speed is drawn between its last two steps, exactly where it was
 * one step before the time of the picture: its drawing moves at the same constant speed, whatever the rate of the
 * screen. Headless: the loop of the game on a controllable clock, a headless platform and a recording renderer.
 */
final class EmptyWorldAcceptanceTest
{
    /** Simulated duration of a run, in seconds. */
    private static final int RUN_SECONDS = 2;
    /** Speed of the object, meters per second: 3 pixels per step, the speed of the ride (camera-display.md). */
    private static final double SPEED = Scale.toSpeed(3.0);
    /** Precision of a position computed in double, in meters. */
    private static final double PRECISION = 1.0E-9;
    /** Precision of a position recorded by the renderer, in float pixels. */
    private static final double PIXEL_PRECISION = 1.0E-2;
    /** Size of the frame: the wide view of a screen of 16:9. */
    private static final ViewSize FRAME = ViewMode.WIDE.size(1920, 1080);
    /** Capacity of the frame. */
    private static final int CAPACITY = 4;
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;

    /**
     * Run the empty world with one moving object, drawn at a rate of pictures.
     * 
     * @param pictures The pictures per second.
     */
    private static void assertInterpolation(int pictures)
    {
        final long[] nanos =
        {
            0L
        };
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final PlayerView view = new PlayerView(0, FRAME);
        simulation.addCamera(view.getCamera());
        final long id = simulation.getWorld().create();
        simulation.getTransformables().add(id).setPosition(0.0, 0.0);
        simulation.getMovables().add(id).setVelocity(SPEED, 0.0);
        simulation.getWorld().flush();
        final Transformable object = simulation.getTransformables().get(id);

        final HeadlessPlatform platform = new HeadlessPlatform(FRAME.width(),
                                                               FRAME.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        final RecordingBackend backend = new RecordingBackend();
        platform.attach(backend);
        final int texture = backend.getTextureStore().create(1, 1, new int[]
        {
            -1
        });
        final CommandBuffer frame = new CommandBuffer(FRAME.width(), FRAME.height(), CAPACITY);
        final List<double[]> drawn = new ArrayList<>();
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), () -> nanos[0], new Log(), simulation::step, (a, d) ->
        {
            frame.clear();
            view.getView().render(frame, a, (buffer, f) ->
            {
                final double x = view.getScreenX(object, a);
                buffer.add(texture, 0, 0, 1, 1).position((float) x, (float) view.getScreenY(object, a));
                drawn.add(new double[]
                {
                    nanos[0] / NANOS, object.getX(a), object.getPreviousX(),
                    object.getX(), x
                });
            });
            backend.present(frame);
        });
        platform.start(loop, loop.getInbox());
        for (int i = 0; i <= RUN_SECONDS * pictures; i++)
        {
            nanos[0] = Math.round(i * NANOS / pictures);
            platform.iterate();
        }

        assertEquals(RUN_SECONDS * Scale.RATE, simulation.getStepCount());
        assertEquals(RUN_SECONDS * pictures + 1, backend.getFrameCount());
        final CameraView start = new CameraView();
        start.sample(view.getCamera(), 0.0);
        final double offset = start.getOffsetX();
        for (int i = 0; i < drawn.size(); i++)
        {
            final double[] picture = drawn.get(i);
            final double time = picture[0];
            assertTrue(picture[2] <= picture[1] && picture[1] <= picture[3], () -> "Not between two steps " + time);
            assertEquals(SPEED * Math.max(0.0, time - Scale.STEP_SECONDS), picture[1], PRECISION, () -> "At " + time);
            assertEquals(Scale.toPixels(picture[1]) + offset, picture[4], PRECISION);
            assertEquals(picture[4], backend.getFrame(i).get(0).getX(), PIXEL_PRECISION);
        }
    }

    /**
     * Test the drawing at 60 pictures per second.
     */
    @Test
    void testSixty()
    {
        assertInterpolation(60);
    }

    /**
     * Test the drawing at 144 pictures per second.
     */
    @Test
    void testHundredFortyFour()
    {
        assertInterpolation(144);
    }
}
