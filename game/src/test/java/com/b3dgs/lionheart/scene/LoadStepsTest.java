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
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link LoadSteps}: the time a load of a stage took is not caught up, so the fade in of the loading
 * picture is seen from its first step (hud-text.md, "FadePictureIn": 15 levels of 2 frames).
 */
final class LoadStepsTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Frame size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Nanoseconds of a second. */
    private static final long SECOND = 1_000_000_000L;
    /** Nanoseconds of a step. */
    private static final long STEP = SECOND / Scale.RATE;

    /** The time of the clock of the loop, nanoseconds. */
    private long now;

    /**
     * Create the scene of the play of the story, at the start of a new game: the loading picture of 1-1.
     * 
     * @return The scene.
     */
    private static PlayScene createScene()
    {
        final Log log = new Log((level, message, error) ->
        {
            // Silent
        });
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       new Saves(new MemoryProvider(), log));
        final List<Player> players = Actions.createPlayers(1);
        return new PlayScene(new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                             SIZE,
                             players,
                             services,
                             PlaySetup.ORIGINAL_STORY);
    }

    /**
     * Run the loop of a scene entered by its first rendering, the load taking one second: count the time dropped by
     * the lag cap at the next frame.
     * 
     * @param drop {@code true} to step the scenes with {@link LoadSteps}, {@code false} with the scenes alone.
     * @return The times the loop dropped a lag.
     */
    private long run(boolean drop)
    {
        final SceneManager scenes = new SceneManager();
        final PlayScene scene = createScene();
        scenes.switchTo(scene);
        final LoadSteps steps = new LoadSteps(scenes, scenes, () -> { });
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED),
                                           () -> now,
                                           new Log((level, message, error) ->
                                           {
                                               // Silent
                                           }),
                                           drop ? steps : scenes,
                                           drop ? steps : scenes);
        steps.setLoop(loop);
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
     * Test that the second of the load is dropped with the steps of the loads, and capped and caught up without.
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
        final PlayScene scene = createScene();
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
}
