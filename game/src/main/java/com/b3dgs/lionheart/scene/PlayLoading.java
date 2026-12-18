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

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.LoadingFade;
import com.b3dgs.lionheart.panel.LoadingPicture;
import com.b3dgs.lionheart.stage.StageRules;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The loading picture of a stage, with its story, until the fire button (game-loop.md, "Load of a stage", step 3.2):
 * its fades step with the play scene, the jump or the attack of the first player is the button. Call {@link #close()}
 * at the end.
 */
final class PlayLoading implements AutoCloseable
{
    /** The picture. */
    private final LoadingPicture picture;
    /** Its fades. */
    private final LoadingFade fade = new LoadingFade();

    /**
     * Load the picture of a stage.
     * 
     * @param services The services of the launcher.
     * @param stage The stage loaded.
     * @param size The size of the frame.
     */
    PlayLoading(PlayServices services, PlayStage stage, ViewSize size)
    {
        super();

        final StageRules rules = stage.getPlay().getStage().getFile().rules();
        picture = new LoadingPicture(rules.loading(),
                                     rules.world(),
                                     size.height(),
                                     stage.getCache(),
                                     services.textures(),
                                     services.resources(),
                                     services.strings());
    }

    /**
     * Run a step: the fades, the button while it waits.
     * 
     * @param input The actions of the first player.
     * @return {@code true} once the picture has faded out.
     */
    boolean step(ActionFrame input)
    {
        if (input.wasPressed(Actions.ATTACK) || input.wasPressed(Actions.JUMP))
        {
            fade.stepPressed();
        }
        else
        {
            fade.step();
        }
        return fade.isDone();
    }

    /**
     * Draw the picture.
     * 
     * @param frame The frame.
     * @param size The size of the frame.
     */
    void render(CommandBuffer frame, ViewSize size)
    {
        picture.render(frame, fade, size.width(), size.height());
    }

    @Override
    public void close()
    {
        picture.close();
    }
}
