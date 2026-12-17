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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link Game}.
 */
final class GameTest
{
    /** Width of a screen of 16:9. */
    private static final int SCREEN_WIDTH = 1920;
    /** Height of a screen of 16:9. */
    private static final int SCREEN_HEIGHT = 1080;
    /** Width of the wide view on a screen of 16:9. */
    private static final int WIDE_WIDTH = 426;
    /** Height of the wide view. */
    private static final int WIDE_HEIGHT = 240;
    /** Frames run on the headless platform: two seconds at 60 frames per second. */
    private static final int FRAMES = 120;
    /** Simulated duration of a frame at 60 frames per second, in nanoseconds. */
    private static final long FRAME_NANOS = 16_666_667L;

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
     * Test that the video mode and the window size are left to the display, the frame fitted with black borders.
     */
    @Test
    void testDisplay()
    {
        final DisplayRequest request = Game.display();

        assertEquals(ScreenMode.FULL_WINDOW, request.screenMode());
        assertNull(request.displayMode());
        assertNull(request.windowSize());
        assertEquals(ViewSize.SCALING, request.scalingPolicy());
        assertTrue(request.filters().isEmpty());
    }

    /**
     * Test that the logical frame is the one of the view of the game for the screen.
     */
    @Test
    void testFrame()
    {
        assertEquals(new ViewSize(WIDE_WIDTH, WIDE_HEIGHT), Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT));
        assertEquals(Game.VIEW.size(SCREEN_HEIGHT, SCREEN_WIDTH), Game.frame(SCREEN_HEIGHT, SCREEN_WIDTH));
    }

    /**
     * Test that the loop of the game updates at {@link Scale#RATE} with the engine defaults otherwise.
     */
    @Test
    void testLoop()
    {
        final LoopConfig config = Game.loop(Scale.RATE);

        assertEquals(Scale.RATE, config.updateRate());
        assertEquals(Scale.STEP_SECONDS, config.stepSeconds());
        assertEquals(LoopConfig.DEFAULT.lagCapSeconds(), config.lagCapSeconds());
        assertEquals(LoopConfig.DEFAULT.inboxCapacity(), config.inboxCapacity());
    }

    /**
     * Test that the game resources are read from the root of the class path.
     */
    @Test
    void testResources()
    {
        assertEquals("", Game.RESOURCES);
        assertTrue(Game.createResources().exists(Strings.key(Strings.REFERENCE)));
    }

    /**
     * Test the start of the game on a headless platform: the empty world steps at {@link Scale#RATE} and each frame is
     * presented black.
     */
    @Test
    void testStart()
    {
        final long[] nanos =
        {
            0L
        };
        final ViewSize frame = Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT);
        final HeadlessPlatform platform = new HeadlessPlatform(frame.width(),
                                                               frame.height(),
                                                               Game.display(),
                                                               new Log().getSink());
        final RecordingBackend backend = new RecordingBackend();

        Game.start(platform, backend, inbox -> List.of(), () -> nanos[0]);
        for (int i = 0; i < FRAMES; i++)
        {
            platform.iterate();
            nanos[0] += FRAME_NANOS;
        }

        assertTrue(backend.getFrameCount() >= FRAMES - 1, () -> "Frames " + backend.getFrameCount());
        assertTrue(backend.getLastFrame().isEmpty());
    }
}
