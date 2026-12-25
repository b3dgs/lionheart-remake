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

import java.util.List;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.debug.DebugFamily;
import com.b3dgs.lionheart.debug.DebugPlay;
import com.b3dgs.lionheart.debug.DebugSwitches;
import com.b3dgs.lionheart.debug.DebugView;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The debug view of a play scene (docs/remake/debug-view.md): the families switched on, kept
 * from stage to stage, and the drawing of the stage loaded. It only reads the play.
 */
final class PlayDebug
{
    /** The services of the launcher. */
    private final PlayServices services;
    /** The families shown. */
    private final DebugSwitches switches = new DebugSwitches();
    /** The drawing of the stage loaded, {@code null} for none. */
    private DebugView view;

    /**
     * Create the debug view.
     * 
     * @param services The services of the launcher.
     */
    private PlayDebug(PlayServices services)
    {
        super();

        this.services = services;
    }

    /**
     * Create the debug view of a scene.
     * 
     * @param services The services of the launcher.
     * @return The debug view, {@code null} when it is not asked ({@link DeveloperMode#hasDebug}).
     */
    static PlayDebug create(PlayServices services)
    {
        return services.developer().hasDebug() ? new PlayDebug(services) : null;
    }

    /**
     * Get the switches of the families.
     * 
     * @return The switches; {@link DebugFamily#STATISTICS} is not drawn here ({@link FrameRender}).
     */
    DebugSwitches getSwitches()
    {
        return switches;
    }

    /**
     * Follow a stage loaded. Its font is in the sheets of the stage, which leave with it.
     * 
     * @param stage The stage.
     */
    void open(PlayStage stage)
    {
        final StagePlay play = stage.getPlay();
        view = new DebugView(services.resources(),
                             stage.getGroup(),
                             services.textures(),
                             new DebugPlay(play.getSimulation(), play.getHeroes(), play.getFights(), play.getActors()),
                             switches);
    }

    /**
     * Leave the stage loaded, if any.
     */
    void close()
    {
        if (view != null)
        {
            view.close();
            view = null;
        }
    }

    /**
     * Switch the families whose action was pressed in this step.
     * 
     * @param input The input of the first player, advanced.
     */
    void step(InputState input)
    {
        switches.step(input);
    }

    /**
     * Draw the debug view over the views of the players, once the stage is drawn; nothing while the play is black.
     * 
     * @param frame The frame.
     * @param stage The stage drawn.
     * @param views The view of each player.
     * @param alpha The part of a step elapsed since the last step.
     */
    void render(CommandBuffer frame, PlayStage stage, List<PlayerView> views, double alpha)
    {
        if (view == null || stage.getPlay().isBlack())
        {
            return;
        }
        final StageLevel level = stage.getPlay().getStage();
        final PlayDrawing drawing = stage.getDrawing();
        view.setLevel(level.getLevel(), level.getMap(), level.getParts());
        for (int player = 0; player < views.size(); player++)
        {
            view.render(frame,
                        views.get(player),
                        drawing.getPicture(player).getCopper(),
                        drawing.getShown(player, alpha));
        }
    }
}
