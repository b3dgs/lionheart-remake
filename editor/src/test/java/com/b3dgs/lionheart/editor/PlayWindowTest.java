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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.editor.PlayStart;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the end of a play from the cursor ({@link PlayWindow}) without a window: its scene is left also when the loop
 * fails.
 */
final class PlayWindowTest
{
    /** The level of the stage 1-1. */
    private static final ResourceKey LEVEL = new ResourceKey("worlds/world-1/levels/1-1/level.json");
    /** Most textures looked at. */
    private static final int TEXTURES = 10_000;
    /** Duration of a step, nanoseconds. */
    private static final long STEP_NANOS = 20_000_000L;

    /**
     * Count the textures not released.
     * 
     * @param backend The renderer.
     * @return The count.
     */
    private static int countAlive(RecordingBackend backend)
    {
        int alive = 0;
        for (int texture = 0; texture < TEXTURES; texture++)
        {
            if (backend.isAlive(texture))
            {
                alive++;
            }
        }
        return alive;
    }

    /**
     * Test a platform that fails after the scene was entered: the failure is told, and the scene has released its
     * textures.
     */
    @Test
    void testFailureLeavesScene()
    {
        final Resources resources = Game.createResources();
        final ViewSize size = Game.frameOriginal();
        final Log log = new Log((level, message, error) ->
        {
            // Silent
        });
        final HeadlessPlatform platform = new HeadlessPlatform(size.width(),
                                                               size.height(),
                                                               CursorPlay.request(),
                                                               log.getSink());
        final RecordingBackend backend = new RecordingBackend();
        platform.attach(backend);
        final CursorScene scene = new CursorScene(new PlayStart(LEVEL, resources, 10.5, 2.0),
                                                  LevelStage.find(resources, LEVEL),
                                                  new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY),
                                                  size,
                                                  Actions.createPlayers(Game.PLAYERS),
                                                  backend);
        final long[] nanos = new long[1];
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, Scale.RATE), () -> nanos[0], log, scene, scene);
        platform.start(loop, loop.getInbox());
        for (int i = 0; i < 3; i++)
        {
            platform.iterate();
            nanos[0] += STEP_NANOS;
        }
        assertTrue(countAlive(backend) > 0, "the scene is entered");

        // A second start is refused: a start that fails
        assertThrows(IllegalStateException.class, () -> PlayWindow.play(platform, loop, scene));
        assertEquals(0, countAlive(backend), "the scene is left");
    }
}
