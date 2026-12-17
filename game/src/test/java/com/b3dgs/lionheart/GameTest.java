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
package com.b3dgs.lionheart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.LoopConfig;

/**
 * Test {@link Game}.
 */
final class GameTest
{
    /** Rate of a game that updates less often than the template. */
    private static final int SLOW_RATE = 50;
    /** Simulated duration of a run, in seconds. */
    private static final double RUN_SECONDS = 2.0;
    /** Simulated duration of a frame, in nanoseconds: 100 frames per second. */
    private static final long FRAME_NANOS = 10_000_000L;
    /** Precision of a simulated time, in seconds. */
    private static final double PRECISION = 1.0E-9;

    /**
     * Run the first scene in a game loop on a simulated clock.
     * 
     * @param rate The update rate.
     * @return The scene after {@link #RUN_SECONDS} of simulated frames.
     */
    private static FirstScene run(int rate)
    {
        final long[] nanos =
        {
            0L
        };
        final FirstScene scene = new FirstScene(1, 1);
        final GameLoop loop = new GameLoop(Game.loop(rate), () -> nanos[0], new Log(), scene::update, (a, d) ->
        {
            // Nothing drawn without a renderer.
        });
        loop.iterate();
        final long end = Math.round(RUN_SECONDS * 1.0E9);
        while (nanos[0] < end)
        {
            nanos[0] += FRAME_NANOS;
            loop.iterate();
        }
        return scene;
    }

    /**
     * Assert that the logic runs every whole step of the simulated time, each of the step of the rate.
     * 
     * @param rate The update rate.
     */
    private static void assertRate(int rate)
    {
        final LoopConfig config = Game.loop(rate);
        final FirstScene scene = run(rate);

        assertEquals(Math.round(RUN_SECONDS * 1.0E9) / config.stepNanos(), scene.getSteps());
        assertEquals(scene.getSteps() * config.stepSeconds(), scene.getTime(), PRECISION);
    }

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Game> constructor = Game.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test that the video mode and the window size are left to the display.
     */
    @Test
    void testDisplay()
    {
        final DisplayRequest request = Game.display();

        assertEquals(ScreenMode.FULL_WINDOW, request.screenMode());
        assertNull(request.displayMode());
        assertNull(request.windowSize());
        assertTrue(request.filters().isEmpty());
    }

    /**
     * Test that the loop of the game updates at {@link Game#RATE} with the engine defaults otherwise.
     */
    @Test
    void testLoop()
    {
        final LoopConfig config = Game.loop(Game.RATE);

        assertEquals(Game.RATE, config.updateRate());
        assertEquals(LoopConfig.DEFAULT.lagCapSeconds(), config.lagCapSeconds());
        assertEquals(LoopConfig.DEFAULT.inboxCapacity(), config.inboxCapacity());
    }

    /**
     * Test that the logic runs at {@link Game#RATE} steps per simulated second.
     */
    @Test
    void testLogicAtGameRate()
    {
        assertRate(Game.RATE);
    }

    /**
     * Test that the logic follows another rate: the same simulated time in fewer, longer steps.
     */
    @Test
    void testLogicAtFifty()
    {
        assertRate(SLOW_RATE);
        assertEquals(Math.round(RUN_SECONDS * SLOW_RATE), run(SLOW_RATE).getSteps());
    }

    /**
     * Test that the game resources are read from the folder of its package.
     */
    @Test
    void testResources()
    {
        assertEquals(Game.class.getPackageName().replace('.', '/'), Game.RESOURCES);
        assertTrue(Game.createResources().exists(Strings.key(Strings.REFERENCE)));
    }
}
