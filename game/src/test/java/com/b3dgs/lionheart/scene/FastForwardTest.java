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

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.SilentAudioBackend;
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.LoopConfig;
import com.b3dgs.lionengine.runtime.Scene;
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
 * Test {@link FastForward} on the wiring of the engine, with the key of the keyboard (docs/remake/debug-view.md, "Fast
 * forward").
 */
final class FastForwardTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Nanoseconds of a step. */
    private static final long STEP = 1_000_000_000L / Scale.RATE;
    /** Frames run with the key held. */
    private static final int FRAMES = 10;
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /** The time of the clock of the loop, nanoseconds. */
    private long now;
    /** The platform. */
    private final HeadlessPlatform platform = new HeadlessPlatform(SIZE.width(), SIZE.height());
    /** What the scenes are wired on. */
    private final FrontEnd frontEnd = FrontEnd.of(platform,
                                                  new RecordingBackend(),
                                                  new Launch(inbox -> DeviceSet.of(),
                                                             inbox -> new SilentAudioBackend(),
                                                             new MemoryProvider(),
                                                             DeveloperMode.DEBUG,
                                                             null,
                                                             () -> now,
                                                             LoopDriver.UNCAPPED,
                                                             false,
                                                             null,
                                                             DisplayMode.UNKNOWN,
                                                             LOG));
    /** The wiring. */
    private final GameWiring wiring = frontEnd.wiring();
    /** The keyboard. */
    private final DeviceEvents keyboard = new DeviceEvents(wiring.getInbox());
    /** The players. */
    private final List<Player> players = Actions.createPlayers(1);
    /** The play. */
    private final PlayScene play = new PlayScene(wiring.getCommands(),
                                                 SIZE,
                                                 players,
                                                 new PlayServices(RESOURCES,
                                                                  new RecordingBackend(),
                                                                  Strings.load(RESOURCES, Strings.REFERENCE),
                                                                  AudioSetup.createSilent(RESOURCES),
                                                                  null,
                                                                  null,
                                                                  false,
                                                                  new Saves(new MemoryProvider(), LOG)),
                                                 PlaySetup.TEST);
    /** The hook of the start. */
    private final FrameRender render = new FrameRender(frontEnd, null, players.get(0).getState());

    /**
     * Start the play of the test stage.
     */
    @BeforeEach
    void start()
    {
        DeviceSet.of(keyboard).assign(players);
        wiring.setLoopHook(render);
        wiring.getScenes().switchTo(play);
        wiring.start();
        iterate(2);
    }

    /**
     * Leave the scenes.
     */
    @AfterEach
    void close()
    {
        wiring.close();
    }

    /**
     * Run frames of a step.
     * 
     * @param count The number of frames.
     * @return The steps played in them.
     */
    private long iterate(int count)
    {
        final long before = play.getResult();
        for (int i = 0; i < count; i++)
        {
            now += STEP;
            platform.iterate();
        }
        return play.getResult() - before;
    }

    /**
     * Test the key held: the play runs more steps by frame until the first step that reads it released.
     */
    @Test
    void testHeld()
    {
        render.setFastForward(FastForward.create(wiring.getLoop(), players.get(0).getState()));
        assertEquals(FRAMES, iterate(FRAMES));

        keyboard.press(Key.TAB);
        assertEquals(1, iterate(1), "the step that reads the key");
        assertEquals(Math.round(FRAMES * FastForward.SPEED), iterate(FRAMES));

        keyboard.release(Key.TAB);
        assertEquals(1, iterate(1), "the step that reads the release");
        assertEquals(FRAMES, iterate(FRAMES));
    }

    /**
     * Test the key without the debug view: it does nothing.
     */
    @Test
    void testWithoutDebug()
    {
        keyboard.press(Key.TAB);

        assertEquals(1 + FRAMES, iterate(1 + FRAMES));
        assertEquals(LoopConfig.NO_FAST_FORWARD, wiring.getLoop().getFastForward());
    }

    /**
     * Test the key held while the play is left for another scene, such as a menu: it goes at its pace.
     */
    @Test
    void testOtherScene()
    {
        assertFalse(FastForward.isAllowed(null));
        render.setFastForward(FastForward.create(wiring.getLoop(), players.get(0).getState()));
        keyboard.press(Key.TAB);
        iterate(2);
        assertEquals(FastForward.SPEED, wiring.getLoop().getFastForward());

        wiring.getScenes().switchTo(new Scene()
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
                // Nothing to draw
            }

            @Override
            public void exit()
            {
                // Nothing to release
            }
        });
        iterateOther();
        assertEquals(LoopConfig.NO_FAST_FORWARD, wiring.getLoop().getFastForward());
    }

    /**
     * Run the frames that enter the other scene and its first steps.
     */
    private void iterateOther()
    {
        for (int i = 0; i < FRAMES; i++)
        {
            now += STEP;
            platform.iterate();
        }
    }
}
