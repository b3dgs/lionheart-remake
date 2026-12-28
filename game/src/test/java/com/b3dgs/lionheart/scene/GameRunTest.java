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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.PlatformEvent;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link GameRun} and the sound of a start ({@link Startup}) on a headless platform: the sound paused while the
 * application is in the background, the scenes left and the audio backend closed at the end.
 */
final class GameRunTest
{
    /** Most textures looked at. */
    private static final int TEXTURES = 10_000;
    /** Duration of a step, nanoseconds. */
    private static final long STEP_NANOS = 20_000_000L;
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /** The size of the frame. */
    private final ViewSize size = Game.frameOriginal();
    /** The platform. */
    private final HeadlessPlatform platform = new HeadlessPlatform(size.width(),
                                                                   size.height(),
                                                                   Game.display(),
                                                                   LOG.getSink());
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The audio backends opened by the start. */
    private final List<FakeAudioBackend> opened = new ArrayList<>();
    /** The storage of the saves. */
    private final MemoryProvider storage = new MemoryProvider();
    /** What was released of the devices. */
    private final List<String> released = new ArrayList<>();
    /** The time of the clock, nanoseconds. */
    private long nanos;

    /**
     * Start the game on the platform.
     * 
     * @return The game, on the launcher menu.
     */
    private GameRun start()
    {
        final GameRun run = Game.start(platform, renderer, launch());
        frames(3);
        return run;
    }

    /**
     * Create what the launcher gives.
     * 
     * @return The launch, over the storage of the test.
     */
    private Launch launch()
    {
        return new Launch(inbox -> new DeviceSet(List.of(), () -> released.add("devices")), inbox ->
        {
            final FakeAudioBackend backend = new FakeAudioBackend(inbox);
            opened.add(backend);
            return backend;
        },
                          storage,
                          DeveloperMode.OFF,
                          null,
                          () -> nanos,
                          LoopDriver.UNCAPPED,
                          false,
                          null,
                          DisplayMode.UNKNOWN,
                          LOG);
    }

    /**
     * Run frames.
     * 
     * @param count The number of frames.
     */
    private void frames(int count)
    {
        for (int i = 0; i < count; i++)
        {
            platform.iterate();
            nanos += STEP_NANOS;
        }
    }

    /**
     * Count the textures not released.
     * 
     * @return The count.
     */
    private int countAlive()
    {
        int alive = 0;
        for (int texture = 0; texture < TEXTURES; texture++)
        {
            if (renderer.isAlive(texture))
            {
                alive++;
            }
        }
        return alive;
    }

    /**
     * Test the sound held while the application is in the background, and heard again when it comes back.
     */
    @Test
    void testBackground()
    {
        try (GameRun run = start())
        {
            final FakeAudioBackend audio = opened.get(0);
            assertFalse(audio.isOutputPaused());

            platform.post(PlatformEvent.Kind.BACKGROUND);
            frames(1);
            assertTrue(audio.isOutputPaused());

            platform.post(PlatformEvent.Kind.FOREGROUND);
            frames(1);
            assertFalse(audio.isOutputPaused());
        }
    }

    /**
     * Test the end of the game: the scene shown has released its textures, and the audio backend and the devices are closed;
     * ended twice, nothing more happens.
     */
    @Test
    void testClose()
    {
        final GameRun run = start();
        assertEquals(1, opened.size());
        assertFalse(opened.get(0).isClosed());
        assertEquals(List.of(), released);
        assertTrue(countAlive() > 0, "the launcher menu is shown");

        run.close();
        assertEquals(0, countAlive(), "the scenes are left");
        assertTrue(opened.get(0).isClosed());
        run.close();
        assertEquals(1, opened.size());
        assertEquals(List.of("devices"), released);
    }

    /**
     * Test the window closed during a stage, without any background before: the checkpoint and the options held in the
     * memory are written, so Continue goes on from there.
     */
    @Test
    void testCloseWrites()
    {
        final Saves saves = new Saves(storage, LOG);
        final Options options = saves.loadOptions();
        final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
        final Launch launch = launch();
        final FrontEnd frontEnd = FrontEnd.of(platform, renderer, launch);
        final GameRun run = new GameRun(frontEnd.wiring(),
                                        Startup.create(frontEnd, launch.setup(), saves, strings),
                                        frontEnd::close);
        run.start();
        frames(3);
        saves.setProgress("lionheart", "normal", new Progress("2-1", 1, 4, 4, 2, 3, 7, 2, 0L, false));
        saves.setOptions(options.change().seed(5).build());

        run.close();

        final Saves read = new Saves(storage, LOG);
        assertEquals("2-1", read.loadProgress("lionheart", "normal").map(Progress::stage).orElse(null));
        assertEquals(5, read.loadOptions().seed());
    }

    /**
     * Test a scene that fails when it is left: the failure is told, the audio backend is closed all the same.
     */
    @Test
    void testCloseFailure()
    {
        final IllegalStateException failure = new IllegalStateException("exit");
        final FrontEnd frontEnd = FrontEnd.of(platform, renderer, launch());
        frontEnd.wiring().getScenes().switchTo(new Failing(failure));
        final GameRun run = new GameRun(frontEnd.wiring(), () ->
        {
            // No sound of the menu
        }, frontEnd::close);
        run.start();
        frames(2);

        assertSame(failure, assertThrows(IllegalStateException.class, run::close));
        assertTrue(opened.get(0).isClosed());
        assertEquals(List.of("devices"), released);
    }

    /**
     * A scene that cannot be left.
     * 
     * @param failure Thrown when it is left.
     */
    private record Failing(RuntimeException failure) implements Scene
    {
        @Override
        public void enter()
        {
            // Nothing to show
        }

        @Override
        public void update(double stepSeconds)
        {
            // Nothing moves
        }

        @Override
        public void render(double alpha, double unscaledDeltaSeconds)
        {
            // Nothing to show
        }

        @Override
        public void exit()
        {
            throw failure;
        }
    }
}
