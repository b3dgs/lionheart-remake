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

import com.b3dgs.lionengine.editor.PlayStart;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.runtime.RenderCallback;
import com.b3dgs.lionengine.runtime.UpdateCallback;
import com.b3dgs.lionheart.scene.PlayScene;
import com.b3dgs.lionheart.scene.PlayServices;
import com.b3dgs.lionheart.scene.PlaySetup;
import com.b3dgs.lionheart.scene.StagePlay;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The play scene of a play from the cursor: the stage of the level alone, without sound, entered at the first update
 * on the runtime thread (the owner of its textures), the hero of the first player then placed at the point; each
 * frame drawn once the scene is entered.
 */
final class CursorScene implements UpdateCallback, RenderCallback
{
    /** The level, its resources as edited and the point. */
    private final PlayStart start;
    /** The stage of the level. */
    private final LevelStage stage;
    /** The commands of the frame. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The players. */
    private final List<Player> players;
    /** The renderer presenting the frames. */
    private final RenderBackend renderer;
    /** Ends the play, nothing until bound. */
    private Runnable quit = () ->
    {
        // Bound by the window once its loop exists
    };
    /** The play scene, {@code null} before the first update. */
    private PlayScene scene;

    /**
     * Create the scene, not entered.
     * 
     * @param start The level, its resources as edited and the point.
     * @param stage The stage of the level.
     * @param frame The commands of the frame.
     * @param size The size of the frame.
     * @param players The players.
     * @param renderer The renderer presenting the frames.
     */
    CursorScene(PlayStart start,
                LevelStage stage,
                CommandBuffer frame,
                ViewSize size,
                List<Player> players,
                RenderBackend renderer)
    {
        super();

        this.start = start;
        this.stage = stage;
        this.frame = frame;
        this.size = size;
        this.players = players;
        this.renderer = renderer;
    }

    /**
     * Bind the end of the play, asked by the play scene when it wants to quit.
     * 
     * @param stop Stops the loop of the window.
     */
    void bindQuit(Runnable stop)
    {
        quit = stop;
    }

    /**
     * Get the play of the stage.
     * 
     * @return The play, {@code null} before the first update.
     */
    StagePlay getPlay()
    {
        return scene == null ? null : scene.getPlay();
    }

    @Override
    public void update(double stepSeconds)
    {
        if (scene == null)
        {
            final PlayServices services = new PlayServices(start.resources(),
                                                           renderer.getTextureStore(),
                                                           Strings.load(start.resources(), Strings.REFERENCE),
                                                           AudioSetup.createSilent(start.resources()),
                                                           () -> quit.run(),
                                                           null,
                                                           false);
            // The level of a difficulty names its version of the stage, the normal one is played from its stage file
            final ResourceKey played = stage.difficulty() == null ? stage.key() : start.level();
            scene = new PlayScene(frame, size, players, services, new PlaySetup(played, null, null));
            scene.enter();
            scene.getPlay().place(0, start.x(), start.y());
        }
        scene.update(stepSeconds);
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (scene != null)
        {
            frame.clear();
            scene.render(alpha, unscaledDeltaSeconds);
            renderer.present(frame);
        }
    }

    /**
     * Leave the scene once the play ended or failed, if its entry was asked, also when that entry failed.
     */
    void exit()
    {
        if (scene != null)
        {
            scene.exit();
        }
    }
}
