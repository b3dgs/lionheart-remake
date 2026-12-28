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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link FrameRender} on the wiring of the engine: the time a load of a stage took is not caught up, so the fade
 * in of the loading picture is seen from its first step (hud-text.md, "FadePictureIn": 15 levels of 2 frames), and the
 * first frame of another scene after a play zoomed is black.
 */
final class FrameRenderTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Nanoseconds of a second. */
    private static final long SECOND = 1_000_000_000L;
    /** Nanoseconds of a step. */
    private static final long STEP = SECOND / Scale.RATE;

    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The time of the clock of the loop, nanoseconds. */
    private long now;

    /**
     * Create what a start is wired on, silent and without device.
     * 
     * @param platform The platform.
     * @return The front-end.
     */
    private FrontEnd createFrontEnd(HeadlessPlatform platform)
    {
        return FrontEnd.of(platform,
                           renderer,
                           new Launch(inbox -> DeviceSet.of(),
                                      inbox -> new SilentAudioBackend(),
                                      new MemoryProvider(),
                                      DeveloperMode.OFF,
                                      null,
                                      () -> now,
                                      LoopDriver.UNCAPPED,
                                      false,
                                      null,
                                      DisplayMode.UNKNOWN,
                                      LOG));
    }

    /**
     * Create the services of a play, silent.
     * 
     * @return The services.
     */
    private static PlayServices createServices()
    {
        return new PlayServices(RESOURCES,
                                new RecordingBackend(),
                                Strings.load(RESOURCES, Strings.REFERENCE),
                                AudioSetup.createSilent(RESOURCES),
                                null,
                                null,
                                false,
                                new Saves(new MemoryProvider(), LOG));
    }

    /**
     * Create the scene of the play of the story, at the start of a new game: the loading picture of 1-1.
     * 
     * @param frame The frame to draw in.
     * @return The scene.
     */
    private static PlayScene createScene(CommandBuffer frame)
    {
        final List<Player> players = Actions.createPlayers(1);
        return new PlayScene(frame,
                             SIZE,
                             players,
                             createServices(),
                             PlaySetup.ORIGINAL_STORY);
    }

    /**
     * Run the loop of a scene entered by its first rendering, the load taking one second: count the time dropped by
     * the lag cap at the next frame.
     * 
     * @param drop {@code true} with {@link FrameRender} around the scenes, {@code false} with the scenes alone.
     * @return The times the loop dropped a lag.
     */
    private long run(boolean drop)
    {
        final FrontEnd frontEnd = createFrontEnd(new HeadlessPlatform(SIZE.width(), SIZE.height()));
        final GameWiring wiring = frontEnd.wiring();
        final SceneManager scenes = wiring.getScenes();
        final PlayScene scene = createScene(wiring.getCommands());
        scenes.switchTo(scene);
        if (drop)
        {
            wiring.setLoopHook(new FrameRender(frontEnd, null, Actions.createPlayers(1).get(0).getState()));
        }
        final GameLoop loop = wiring.getLoop();
        try
        {
            loop.iterate();
            assertTrue(scene.isLoading());
            now += SECOND;
            loop.iterate();
            now += STEP;
            loop.iterate();
            assertTrue(scene.isLoading());
            return loop.getDroppedLagCount();
        }
        finally
        {
            loop.stop();
            scenes.clear();
        }
    }

    /**
     * Test that the second of the load is dropped with the hook of the start, and capped and caught up without.
     */
    @Test
    void testLoadNotCaughtUp()
    {
        assertEquals(0L, run(true));
        assertEquals(1L, run(false));
    }

    /**
     * Test that the scene tells a load once: at its entry, then not again until the next load.
     */
    @Test
    void testTakeLoaded()
    {
        final PlayScene scene = createScene(new CommandBuffer(SIZE.width(), SIZE.height(), 1024));
        try
        {
            scene.enter();
            assertTrue(scene.takeLoaded());
            assertFalse(scene.takeLoaded());
        }
        finally
        {
            scene.exit();
        }
    }

    /**
     * Create a scene that draws one picture in its frame.
     * 
     * @param frame The frame.
     * @return The scene.
     */
    private Scene createDrawing(CommandBuffer frame)
    {
        final int texture = renderer.create(1, 1, new int[]
        {
            0xFFFFFFFF
        });
        return new Scene()
        {
            @Override
            public void enter()
            {
                // Nothing to load
            }

            @Override
            public void update(double stepSeconds)
            {
                // Nothing moves
            }

            @Override
            public void render(double alpha, double unscaledDeltaSeconds)
            {
                frame.add(texture, 0, 0, 1, 1);
            }

            @Override
            public void exit()
            {
                // Nothing to release
            }
        };
    }

    /**
     * Test the scene that follows a play zoomed: black while the window still stretches the frame, since it would be
     * drawn out of its proportion, then drawn in the scaling of the options.
     */
    @Test
    void testBlackAfterZoom()
    {
        final HeadlessPlatform platform = new HeadlessPlatform(SIZE.width(),
                                                               SIZE.height(),
                                                               Game.display(),
                                                               LOG.getSink());
        final FrontEnd frontEnd = createFrontEnd(platform);
        final GameWiring wiring = frontEnd.wiring();
        final CommandBuffer frame = wiring.getCommands();
        final List<Player> players = Actions.createPlayers(1);
        final DeviceEvents mouse = new DeviceEvents(wiring.getInbox());
        DeviceSet.of(mouse).assign(players);
        final MenuScenes menus = new MenuScenes(createServices(), scene ->
        {
            // No other scene
        }, FrameSwitch.frame(platform, frame, SIZE), players, false, filter -> true, Scale.RATE);
        wiring.setLoopHook(new FrameRender(frontEnd, null, players.get(0).getState()));
        wiring.getScenes().switchTo(new PlayScene(frame, SIZE, players, menus.getServices(), PlaySetup.TEST));
        wiring.start();
        platform.resize(SIZE.width() * 4, SIZE.height() * 3);
        iterate(platform, 2);
        mouse.wheel(1.0);
        iterate(platform, 10);
        assertEquals(ScalingPolicy.STRETCH, platform.getEffectiveResult().effective().scalingPolicy());
        assertFalse(renderer.getLastFrame().isEmpty());

        wiring.getScenes().switchTo(createDrawing(frame));
        iterate(platform, 1);
        assertTrue(renderer.getLastFrame().isEmpty(), "black");
        iterate(platform, 1);
        assertEquals(ViewSize.SCALING, platform.getEffectiveResult().effective().scalingPolicy());
        assertEquals(1, renderer.getLastFrame().size());
        wiring.close();
    }

    /**
     * Run frames of a step.
     * 
     * @param platform The platform.
     * @param count The number of frames.
     */
    private void iterate(HeadlessPlatform platform, int count)
    {
        for (int i = 0; i < count; i++)
        {
            now += STEP;
            platform.iterate();
        }
    }
}
