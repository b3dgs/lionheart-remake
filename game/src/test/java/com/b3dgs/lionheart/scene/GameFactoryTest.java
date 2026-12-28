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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.PlatformEvent;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the game started by a launcher of the engine ({@link Game#createFactory}), through the launch of the engine on a
 * headless platform: the same frames as with the launcher of the game ({@link Game#create}), the end of the game run
 * once, and the sound and the devices left to the launcher.
 */
final class GameFactoryTest
{
    /** Frames run to see the launcher menu, past its fade up. */
    private static final int FRAMES = 40;
    /** Duration of a step, nanoseconds. */
    private static final long STEP_NANOS = 20_000_000L;
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });
    /** The size of the frame. */
    private static final ViewSize SIZE = Game.frameOriginal();

    /** The time of the clock, nanoseconds. */
    private long nanos;
    /** The platform. */
    private final HeadlessPlatform platform = createPlatform();
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The storage of the options and the saves. */
    private final MemoryProvider storage = new MemoryProvider();
    /** The launch of the engine. */
    private final GameLaunch launch = new GameLaunch(LaunchOptions.of(Saves.GAME_ID, SIZE.width(), SIZE.height())
                                                                  .withLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED))
                                                                  .withCommandCapacity(Game.COMMAND_CAPACITY)
                                                                  .withLog(LOG),
                                                     platform,
                                                     renderer,
                                                     () -> nanos);
    /** The audio backend of the launcher. */
    private final FakeAudioBackend audio = new FakeAudioBackend(launch.getInbox());
    /** The keyboard of the launcher. */
    private final DeviceEvents keyboard = new DeviceEvents(launch.getInbox());

    /**
     * Create a platform.
     * 
     * @return The platform.
     */
    private static HeadlessPlatform createPlatform()
    {
        return new HeadlessPlatform(SIZE.width(), SIZE.height(), Game.display(), LOG.getSink());
    }

    /**
     * Start the game as a launcher of the engine does.
     * 
     * @param device The keyboard, {@code null} for none.
     */
    private void start(InputDevice device)
    {
        if (device != null)
        {
            launch.setDevice(device);
        }
        launch.setAudioBackend(audio);
        launch.start(Game.createFactory(new GameSetup(storage,
                                                      DeveloperMode.OFF,
                                                      null,
                                                      false,
                                                      null,
                                                      DisplayMode.UNKNOWN,
                                                      null,
                                                      null)));
    }

    /**
     * Run frames of a step.
     * 
     * @param target The platform.
     * @param count The number of frames.
     */
    private void frames(HeadlessPlatform target, int count)
    {
        for (int i = 0; i < count; i++)
        {
            target.iterate();
            nanos += STEP_NANOS;
        }
    }

    /**
     * Describe the commands of a frame.
     * 
     * @param frame The commands.
     * @return The picture drawn by each command, and its place.
     */
    private static List<String> describe(List<RecordedCommand> frame)
    {
        final List<String> commands = new ArrayList<>();
        for (final RecordedCommand command : frame)
        {
            commands.add(command.getTexture() + " "
                         + command.getSourceX()
                         + " "
                         + command.getSourceY()
                         + " "
                         + command.getX()
                         + " "
                         + command.getY()
                         + " "
                         + command.getTint()
                         + " "
                         + command.getAlpha()
                         + " "
                         + command.getLayer());
        }
        return commands;
    }

    /**
     * Test the first scene: the launcher menu, drawn by the same commands as with the launcher of the game.
     */
    @Test
    void testFirstScene()
    {
        start(keyboard);
        frames(platform, FRAMES);
        assertInstanceOf(LauncherScene.class, launch.getContext().getWiring().getScenes().getActive());
        final List<String> drawn = describe(renderer.getLastFrame());
        final int count = renderer.getFrameCount();
        launch.close();

        nanos = 0L;
        final HeadlessPlatform other = createPlatform();
        final RecordingBackend expected = new RecordingBackend();
        try (GameRun run = Game.start(other,
                                      expected,
                                      new Launch(inbox -> DeviceSet.of(new DeviceEvents(inbox)),
                                                 FakeAudioBackend::new,
                                                 new MemoryProvider(),
                                                 DeveloperMode.OFF,
                                                 null,
                                                 () -> nanos,
                                                 LoopDriver.UNCAPPED,
                                                 false,
                                                 null,
                                                 DisplayMode.UNKNOWN,
                                                 LOG)))
        {
            frames(other, FRAMES);
        }
        assertFalse(drawn.isEmpty());
        assertEquals(describe(expected.getLastFrame()), drawn);
        assertEquals(expected.getFrameCount(), count);
    }

    /**
     * Test the devices and the sound of the launcher: its keyboard moves the cursor of the menu, its sound is paused in
     * the background.
     */
    @Test
    void testDevices()
    {
        start(keyboard);
        frames(platform, FRAMES);
        final List<String> before = describe(renderer.getLastFrame());
        keyboard.press(Key.DOWN);
        frames(platform, 1);
        keyboard.release(Key.DOWN);
        frames(platform, 2);
        assertNotEquals(before, describe(renderer.getLastFrame()), "the cursor moved");

        platform.post(PlatformEvent.Kind.BACKGROUND);
        frames(platform, 1);
        assertTrue(audio.isOutputPaused());
        platform.post(PlatformEvent.Kind.FOREGROUND);
        frames(platform, 1);
        assertFalse(audio.isOutputPaused());
        launch.close();
    }

    /**
     * Test the end: the scenes left and the options held in memory written, once however often the launch is closed;
     * the audio backend, given by the launcher, is not closed by the game.
     */
    @Test
    void testClose()
    {
        start(keyboard);
        frames(platform, FRAMES);
        final GameWiring wiring = launch.getContext().getWiring();
        final LauncherModel model = assertInstanceOf(LauncherScene.class, wiring.getScenes().getActive()).getModel();
        model.getPicture().toggleVerticalSync();
        assertEquals(List.of(), storage.list(""), "held in memory");

        launch.close();
        assertNull(wiring.getScenes().getActive(), "the scenes are left");
        assertTrue(storage.list("").contains(Saves.OPTIONS_KEY), "written at the end");
        assertFalse(audio.isClosed(), "left to the launcher");

        storage.delete(Saves.OPTIONS_KEY);
        launch.close();
        assertEquals(List.of(), storage.list(""), "the end is run once");
        assertFalse(audio.isClosed());
    }

    /**
     * Test a front-end without a built-in device, as a headless one: the game starts, no key plays.
     */
    @Test
    void testWithoutDevice()
    {
        start(null);
        frames(platform, FRAMES);
        assertInstanceOf(LauncherScene.class, launch.getContext().getWiring().getScenes().getActive());
        launch.close();
    }
}
