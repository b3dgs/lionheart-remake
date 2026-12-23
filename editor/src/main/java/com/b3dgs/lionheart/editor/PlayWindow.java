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

import java.util.List;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.editor.PlayStart;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.input.awt.AwtInput;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.awt.AwtRenderBackend;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The window of a play from the cursor: the stage of the level alone ({@link CursorScene}) in a window of the original
 * frame ({@link CursorPlay#request()}), one frame per update step, the keys of the first player bound as in the default
 * options. Closing the window stops the loop and ends the play.
 */
final class PlayWindow implements Runnable
{
    /** The level, its resources as edited and the point. */
    private final PlayStart start;
    /** The stage of the level. */
    private final LevelStage stage;

    /**
     * Create the window of a play.
     * 
     * @param start The level, its resources as edited and the point.
     * @param stage The stage of the level.
     */
    PlayWindow(PlayStart start, LevelStage stage)
    {
        super();

        this.start = start;
        this.stage = stage;
    }

    /**
     * Get the stage played.
     * 
     * @return The stage of the level.
     */
    LevelStage getStage()
    {
        return stage;
    }

    /**
     * Open the window and play until it is closed.
     */
    @Override
    public void run()
    {
        final ViewSize size = Game.frameOriginal();
        final Log log = new Log();
        final AwtPlatform platform = new AwtPlatform(size.width(),
                                                     size.height(),
                                                     CursorPlay.request(),
                                                     log.getSink());
        final AwtRenderBackend renderer = new AwtRenderBackend(platform);
        platform.attach(renderer);
        final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        final List<Player> players = Actions.createPlayers(Game.PLAYERS);
        for (int i = 0; i < players.size(); i++)
        {
            players.get(i).getState().setBindings(Options.DEFAULT.getBindings(i));
        }
        final CursorScene scene = new CursorScene(start, stage, frame, size, players, renderer);
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, Scale.RATE), log, scene, scene);
        scene.bindQuit(loop::stop);
        players.get(0).assign(new AwtInput(platform, loop.getInbox()));
        play(platform, loop, scene);
    }

    /**
     * Play until the loop stops or fails, then leave the scene. The loop ran on the thread of the platform, which has
     * ended: nothing else uses the textures any more, so the scene is left on this one.
     * 
     * @param platform The platform of the window, whose start returns when the loop stops.
     * @param loop The loop.
     * @param scene The scene.
     */
    static void play(Platform platform, GameLoop loop, CursorScene scene)
    {
        try
        {
            platform.start(loop, loop.getInbox());
        }
        finally
        {
            scene.exit();
        }
    }
}
