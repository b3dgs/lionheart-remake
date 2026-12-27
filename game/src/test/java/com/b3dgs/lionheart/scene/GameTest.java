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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.VerticalSync;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.menu.MenuFade;
import com.b3dgs.lionheart.menu.MenuScreen;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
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
    /** Frames of the intro run to see its landscape lit: six seconds, one frame per step. */
    private static final int INTRO_FRAMES = 300;
    /** Simulated duration of a step, in nanoseconds. */
    private static final long STEP_NANOS = 20_000_000L;
    /** A silent log. */
    private static final Log SILENT = new Log((level, message, error) ->
    {
        // Silent
    });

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
        assertEquals(VerticalSync.DEFAULT, request.verticalSync());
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
     * Test the options saved by the player at the start: the frame has the size of their view, the one of the original
     * with the option "Original game", and the display request their filter and their scaling; their vertical
     * synchronization is given apart, for the platform that turns it on and off.
     * 
     * @throws IOException If the options cannot be written.
     */
    @Test
    void testSavedOptions() throws IOException
    {
        final Options base = readOptions("\"view\": \"base\", \"filter\": \"lionengine:crt\", \"wholeScaling\": true");
        assertEquals(new ViewSize(320, WIDE_HEIGHT), Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT, base));
        assertEquals(List.of(OutputFilter.CRT), Game.display(base).filters());
        assertEquals(ScalingPolicy.INTEGER, Game.display(base).scalingPolicy());
        assertEquals(ScreenMode.FULL_WINDOW, Game.display(base).screenMode());

        final Options original = readOptions("\"view\": \"base\", \"originalGame\": true, \"filter\": \"lionengine:none\"");
        assertEquals(new ViewSize(280, 208), Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT, original));
        assertEquals(List.of(), Game.display(original).filters());
        assertEquals(ViewSize.SCALING, Game.display(original).scalingPolicy());

        assertEquals(VerticalSync.ON, Game.getVerticalSync(base));
        final Options unsynchronized = readOptions("\"verticalSync\": false");
        assertEquals(VerticalSync.OFF, Game.getVerticalSync(unsynchronized));
        assertEquals(VerticalSync.DEFAULT, Game.display(unsynchronized).verticalSync(), "left to the launcher");

        final Options wide = readOptions("\"view\": \"wide\"");
        assertEquals(new ViewSize(WIDE_WIDTH, WIDE_HEIGHT), Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT, wide));
    }

    /**
     * Read options as a launcher does before it creates the platform.
     * 
     * @param members The members of the options file.
     * @return The options.
     * @throws IOException If the options cannot be written.
     */
    private static Options readOptions(String members) throws IOException
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 1, " + members + "}")
                                                                                              .getBytes(StandardCharsets.UTF_8));
        }
        return Game.readOptions(storage, SILENT);
    }

    /**
     * Test that the loop of the game updates at {@link Scale#RATE} with the engine defaults otherwise.
     */
    @Test
    void testLoop()
    {
        final LoopConfig config = Game.loop(Scale.RATE, LoopDriver.UNCAPPED);

        assertEquals(Scale.RATE, config.updateRate());
        assertEquals(Scale.STEP_SECONDS, config.stepSeconds());
        assertEquals(LoopConfig.DEFAULT.lagCapSeconds(), config.lagCapSeconds());
        assertEquals(LoopConfig.DEFAULT.inboxCapacity(), config.inboxCapacity());
        assertEquals(LoopDriver.UNCAPPED, config.maxFrameRate());
        assertEquals(Scale.RATE, Game.loop(Scale.RATE, Scale.RATE).maxFrameRate());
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
     * Get the warnings of a start on this machine about the music: the tests of this module run without the natives of
     * the music, which the launchers bring.
     * 
     * @return One warning without the natives, none with them.
     */
    private static List<String> getMusicWarnings()
    {
        return AudioSetup.createDecoder(Game.createResources(), SILENT) == null ? List.of(AudioSetup.NO_MUSIC) : List.of();
    }

    /**
     * Run the game on a headless platform for {@link #FRAMES} frames.
     * 
     * @param storage The storage of the player.
     * @param developer What is added for a developer.
     * @param warnings The warnings logged by the game.
     * @return The renderer, with the frames presented.
     */
    private static RecordingBackend run(MemoryProvider storage, DeveloperMode developer, List<String> warnings)
    {
        final long[] nanos =
        {
            0L
        };
        final Log log = new Log((level, message, error) ->
        {
            if (level == LogLevel.WARNING)
            {
                warnings.add(message.toString());
            }
        });
        final ViewSize frame = Game.frame(SCREEN_WIDTH, SCREEN_HEIGHT);
        final HeadlessPlatform platform = new HeadlessPlatform(frame.width(),
                                                               frame.height(),
                                                               Game.display(),
                                                               log.getSink());
        final RecordingBackend backend = new RecordingBackend();

        Game.start(platform,
                   backend,
                   new Launch(inbox -> DeviceSet.of(),
                              inbox -> new SilentAudioBackend(),
                              storage,
                              developer,
                              null,
                              () -> nanos[0],
                              LoopDriver.UNCAPPED,
                              false,
                              null,
                              0,
                              log));
        for (int i = 0; i < FRAMES; i++)
        {
            platform.iterate();
            nanos[0] += FRAME_NANOS;
        }
        return backend;
    }

    /**
     * Test the start of the game on a headless platform: the play of the test level steps at {@link Scale#RATE} and
     * each frame is presented with its picture; nothing is written in the storage.
     */
    @Test
    void testStart()
    {
        final MemoryProvider storage = new MemoryProvider();
        final List<String> warnings = new ArrayList<>();

        final RecordingBackend backend = run(storage, DeveloperMode.OFF, warnings);

        assertTrue(backend.getFrameCount() >= FRAMES - 1, () -> "Frames " + backend.getFrameCount());
        assertFalse(backend.getLastFrame().isEmpty());
        assertTrue(storage.list("").isEmpty(), storage.list("").toString());
        assertEquals(getMusicWarnings(), warnings);
        assertEquals(Options.DEFAULT_VIEW, Game.VIEW);
    }

    /**
     * Test that a broken options file never stops the game: it starts with the defaults and a warning.
     * 
     * @throws IOException If the file cannot be written.
     */
    @Test
    void testStartBrokenOptions() throws IOException
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write("{\"format\": \"lionheart.options\", \"version\": 9}".getBytes(StandardCharsets.UTF_8));
        }
        final List<String> warnings = new ArrayList<>();

        final RecordingBackend backend = run(storage, DeveloperMode.OFF, warnings);

        assertTrue(backend.getFrameCount() >= FRAMES - 1, () -> "Frames " + backend.getFrameCount());
        assertTrue(warnings.containsAll(getMusicWarnings()), warnings.toString());
        warnings.removeAll(getMusicWarnings());
        assertEquals(1, warnings.size(), warnings.toString());
    }

    /**
     * Test that a development build starts on the gallery, which draws the place in its list.
     */
    @Test
    void testStartDevelopment()
    {
        final RecordingBackend backend = run(new MemoryProvider(), DeveloperMode.DEVELOPMENT, new ArrayList<>());

        assertTrue(backend.getFrameCount() >= FRAMES - 1, () -> "Frames " + backend.getFrameCount());
        assertTrue(!backend.getLastFrame().isEmpty());
    }

    /**
     * Test that the debug view alone changes nothing of the start: the launcher menu, as for a player.
     */
    @Test
    void testStartDebug()
    {
        final RecordingBackend player = run(new MemoryProvider(), DeveloperMode.OFF, new ArrayList<>());
        final RecordingBackend debug = run(new MemoryProvider(), DeveloperMode.DEBUG, new ArrayList<>());
        final RecordingBackend development = run(new MemoryProvider(), DeveloperMode.DEVELOPMENT, new ArrayList<>());

        assertEquals(player.getFrameCount(), debug.getFrameCount());
        assertEquals(player.getLastFrame().size(), debug.getLastFrame().size());
        assertNotEquals(player.getLastFrame().size(), development.getLastFrame().size());
    }

    /**
     * Start the game with members of the options file, start the story from the
     * launcher menu, run the intro past the fade in of its landscape, and count the effects of its last frame.
     * 
     * @param members The members of the options file.
     * @param original {@code true} for the original display.
     * @return The number of effects the last frame gave the renderer.
     * @throws IOException If the options cannot be written.
     */
    private static int effects(String members, boolean original) throws IOException
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 2, " + members + "}")
                                                                                                           .getBytes(StandardCharsets.UTF_8));
        }
        final long[] nanos =
        {
            0L
        };
        final ViewSize frame = Game.frameOriginal();
        final HeadlessPlatform platform = new HeadlessPlatform(frame.width(),
                                                               frame.height(),
                                                               Game.display(),
                                                               (level, message, error) ->
                                                               {
                                                                   // Silent
                                                               });
        final RecordingBackend backend = new RecordingBackend();
        final Keys keys = new Keys();
        Game.start(platform,
                   backend,
                   new Launch(inbox -> DeviceSet.of(keys),
                              inbox -> new SilentAudioBackend(),
                              storage,
                              DeveloperMode.OFF,
                              null,
                              () -> nanos[0],
                              Scale.RATE,
                              original,
                              null,
                              DisplayMode.UNKNOWN,
                              SILENT));
        final Runnable step = () ->
        {
            platform.iterate();
            nanos[0] += STEP_NANOS;
        };
        startStory(keys, step);
        for (int i = 0; i < INTRO_FRAMES; i++)
        {
            step.run();
        }
        assertFalse(backend.getLastFrame().isEmpty());
        return backend.getStages(backend.getFrameCount() - 1).size();
    }

    /**
     * Start the story from the launcher menu, the first scene: once its fade up is over, the cursor goes down from the
     * mode to the start, over the story set and the difficulty, and the confirmation starts the introduction after
     * the fade down.
     * 
     * @param keys The keyboard of the player.
     * @param frame Runs a frame.
     */
    private static void startStory(Keys keys, Runnable frame)
    {
        for (int i = 0; i < MenuFade.STEPS + 2; i++)
        {
            frame.run();
        }
        for (final int key : new int[]
        {
            Key.DOWN, Key.DOWN, Key.DOWN, Key.SPACE
        })
        {
            keys.states.forEach(state -> state.press(key));
            frame.run();
            keys.states.forEach(state -> state.release(key));
            frame.run();
        }
        for (int i = 0; i < MenuFade.STEPS + 2; i++)
        {
            frame.run();
        }
    }

    /**
     * Test the dynamic effects of the cinematics at the start: chosen in the options, the intro gives the rays of its
     * landscape to the renderer; none once off, in the original game nor on the original display.
     * 
     * @throws IOException If the options cannot be written.
     */
    @Test
    void testCinematicEffects() throws IOException
    {
        assertEquals(5, effects("\"dynamicEffects\": true", false));
        assertEquals(0, effects("\"dynamicEffects\": false", false));
        assertEquals(0, effects("\"dynamicEffects\": true, \"originalGame\": true", false));
        assertEquals(0, effects("\"dynamicEffects\": true", true));
    }

    /**
     * Test the frame of the original display: the base view of 320 x 240 whatever the screen, the screen of the
     * loading pictures, not the picture of 280 x 208 of the play.
     */
    @Test
    void testFrameOriginal()
    {
        assertEquals(new ViewSize(320, 240), Game.frameOriginal());
    }

    /**
     * Test the start in the original display: the platform of 320 x 240, the intro first, black for its setup
     * (specs/cinematics.md 4.1): no picture of the main menu.
     */
    @Test
    void testStartOriginal()
    {
        final ViewSize frame = Game.frameOriginal();
        final HeadlessPlatform platform = new HeadlessPlatform(frame.width(),
                                                               frame.height(),
                                                               Game.display(),
                                                               (level, message, error) ->
                                                               {
                                                                   // Silent
                                                               });
        final RecordingBackend backend = new RecordingBackend();

        Game.start(platform,
                   backend,
                   new Launch(inbox -> DeviceSet.of(),
                              inbox -> new SilentAudioBackend(),
                              new MemoryProvider(),
                              DeveloperMode.OFF,
                              null,
                              System::nanoTime,
                              Scale.RATE,
                              true,
                              null,
                              Scale.RATE,
                              SILENT));
        for (int i = 0; i < FRAMES / 10; i++)
        {
            platform.iterate();
        }

        assertTrue(backend.getFrameCount() > 0);
        final List<RecordedCommand> menu = backend.getLastFrame()
                                                  .stream()
                                                  .filter(command -> command.getLayer() == MenuScreen.LAYER_BACKGROUND)
                                                  .toList();
        assertEquals(List.of(), menu);
    }

    /**
     * A keyboard whose keys the test presses on the state of the player it is given to.
     */
    private static final class Keys implements InputDevice
    {
        /** The states of the players it is given to. */
        private final List<InputState> states = new ArrayList<>();

        /**
         * Create the keyboard.
         */
        Keys()
        {
            super();
        }

        @Override
        public void attach(InputState player)
        {
            states.clear();
            states.add(player);
        }

        @Override
        public void share(InputState player)
        {
            states.add(player);
        }

        @Override
        public void detach(InputState player)
        {
            states.remove(player);
        }

        @Override
        public void detach()
        {
            states.clear();
        }

        @Override
        public boolean isAttached()
        {
            return !states.isEmpty();
        }

        @Override
        public boolean isAttachedTo(InputState player)
        {
            return states.contains(player);
        }

        @Override
        public int getIndex()
        {
            return 0;
        }

        @Override
        public boolean isConnected()
        {
            return true;
        }
    }
}
