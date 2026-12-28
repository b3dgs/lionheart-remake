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
package com.b3dgs.lionheart.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.VerticalSync;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the start in an OpenGL window: the screen is read from the platform, never from AWT: once it has started,
 * the OpenGL window hangs on macOS.
 */
final class OpenGlStartTest
{
    /** The log. */
    private static final Log LOG = new Log();

    /** The refresh rate given to the game. */
    private final AtomicInteger rate = new AtomicInteger(-1);

    /**
     * Start the game on a screen.
     * 
     * @param original {@code true} for the original display.
     * @param width The width of the screen.
     * @param height The height of the screen.
     * @return The context given to the game.
     */
    private GameContext start(boolean original, int width, int height)
    {
        final ViewSize frame = OpenGlStart.getFrame(original, Options.DEFAULT);
        final DisplayRequest display = OpenGlStart.getDisplay(original, Options.DEFAULT);
        final HeadlessPlatform platform = new HeadlessPlatform(frame.width(), frame.height(), display, LOG.getSink());
        final DisplayMode screen = new DisplayMode(width, height, 120, 32);
        platform.setDisplayModes(List.of(screen));
        platform.apply(display.withDisplayMode(screen));
        final GameContext context = new GameContext(Desktop.createOptions(frame, original, null, LOG),
                                                    platform,
                                                    new RecordingBackend(),
                                                    System::nanoTime);
        platform.start(context.getWiring().getLoop(), context.getWiring().getInbox());
        platform.iterate();
        new OpenGlStart(original, Options.DEFAULT, value ->
        {
            rate.set(value);
            return started -> null;
        }).create(context);
        assertEquals(platform.getLogicalWidth(), context.getWiring().getCommands().getLogicalWidth());
        assertEquals(platform.getLogicalHeight(), context.getWiring().getCommands().getLogicalHeight());
        return context;
    }

    /**
     * Test that the frame takes the shape of the screen, and the game its refresh rate.
     */
    @Test
    void testShapeOfTheScreen()
    {
        for (final int[] screen : new int[][]
        {
            {1920, 1080}, {1280, 1024}, {2880, 1800}, {5120, 1440}
        })
        {
            final ViewSize wanted = Game.frame(screen[0], screen[1], Options.DEFAULT);
            final Platform platform = start(false, screen[0], screen[1]).getPlatform();
            assertEquals(wanted, new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight()));
            assertEquals(ScreenMode.FULL_WINDOW, platform.getDisplayRequest().screenMode());
            assertEquals(120, rate.get());
        }
    }

    /**
     * Test that the original display keeps its frame, in a window of the largest scale the screen allows.
     */
    @Test
    void testOriginal()
    {
        final Platform platform = start(true, 1920, 1080).getPlatform();
        assertEquals(Game.frameOriginal(), new ViewSize(platform.getLogicalWidth(), platform.getLogicalHeight()));
        assertEquals(ScreenMode.WINDOWED, platform.getDisplayRequest().screenMode());
        assertEquals(new WindowSize(320 * 4, 240 * 4), platform.getDisplayRequest().windowSize());
    }

    /**
     * Test the vertical synchronization of the first request: on by default and the one of the options.
     */
    @Test
    void testVerticalSync()
    {
        final Options off = Options.DEFAULT.change().verticalSync(false).build();
        assertEquals(VerticalSync.ON, OpenGlStart.getDisplay(false, Options.DEFAULT).verticalSync());
        assertEquals(VerticalSync.OFF, OpenGlStart.getDisplay(false, off).verticalSync());
        assertEquals(VerticalSync.OFF, OpenGlStart.getDisplay(true, off).verticalSync());
    }
}
