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

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.stage.Arrivals;
import com.b3dgs.lionheart.view.PennantView;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * The pennant of each hero who waits for others at an exit or at the point of a boss (docs/remake/coop.md, "Arrivals"):
 * over his head and under his face in his panel. Nothing for a player alone nor in an arena, where nobody is awaited.
 * It reads the play and changes nothing in it.
 */
final class ReadyDrawing implements AutoCloseable
{
    /** The play. */
    private final StagePlay play;
    /** The pennants, {@code null} where nobody is awaited. */
    private final PennantView pennants;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param cache The images of the scene.
     * @param resources The resources of the game.
     */
    ReadyDrawing(StagePlay play, ImageCache cache, Resources resources)
    {
        super();

        this.play = play;
        final boolean awaiting = play.getPlayerCount() > 1 && play.getArena() == null;
        pennants = awaiting ? new PennantView(cache, resources, play.getPlayerCount()) : null;
    }

    /**
     * Tell if a hero waits for others.
     * 
     * @param player The index of his player.
     * @return {@code true} if his pennant is drawn.
     */
    private boolean isShown(int player)
    {
        return pennants != null && play.getArrivals().getMissing(player) != Arrivals.NONE;
    }

    /**
     * Draw the pennant of a hero over his head.
     * 
     * @param commands The buffer of the view.
     * @param player The index of his player.
     * @param x His middle in the view, pixels.
     * @param feet His feet in the view, pixels.
     */
    void renderHead(CommandBuffer commands, int player, double x, double feet)
    {
        if (isShown(player))
        {
            final double top = feet + play.getLook(player).mountOffset - PennantView.OVER - PennantView.HEIGHT;
            pennants.render(commands, player, x, top, StagePicture.LAYER_HERO, play.getSteps());
        }
    }

    /**
     * Draw the pennant of a player in his panel.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     * @param player The index of the player.
     * @param layout The layout of his panel.
     * @param view The place of his view in the frame.
     */
    void renderPanel(CommandBuffer frame, int player, PanelLayout layout, Viewport view)
    {
        if (isShown(player))
        {
            final double x = (double) view.x() + layout.getPennantX();
            final double y = (double) view.y() + layout.getPennantY();
            pennants.render(frame, player, x, y, PanelView.LAYER, play.getSteps());
        }
    }

    @Override
    public void close()
    {
        if (pennants != null)
        {
            pennants.close();
        }
    }
}
