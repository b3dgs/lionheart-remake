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
import com.b3dgs.lionheart.panel.HintView;
import com.b3dgs.lionheart.stage.Arrivals;

/**
 * The text of a hero ready for the exit or the boss while another one is awaited (docs/remake/coop.md, "Arrivals"), at
 * the bottom of his view. It decides nothing. Call {@link #close()} when the stage is left.
 */
final class WaitDrawing implements AutoCloseable
{
    /** The play. */
    private final StagePlay play;
    /** The services of the launcher. */
    private final PlayServices services;
    /** The drawing of a text. */
    private final HintView view;

    /** The text of each player awaited, {@code null} until shown. */
    private final String[] texts;

    /**
     * Create the drawing.
     * 
     * @param play The play.
     * @param services The services of the launcher.
     * @param cache The images of the scene.
     */
    private WaitDrawing(StagePlay play, PlayServices services, ImageCache cache)
    {
        super();

        this.play = play;
        this.services = services;
        texts = new String[play.getPlayerCount()];
        view = new HintView(cache, services.resources(), services.textures());
    }

    /**
     * Create the drawing of a stage.
     * 
     * @param play The play.
     * @param services The services of the launcher.
     * @param cache The images of the scene.
     * @return The drawing, {@code null} for a player alone and in an arena, where nobody is awaited.
     */
    static WaitDrawing of(StagePlay play, PlayServices services, ImageCache cache)
    {
        return play.getPlayerCount() > 1 && play.getArena() == null ? new WaitDrawing(play, services, cache) : null;
    }

    /**
     * Get the player awaited by the one a view shows, the first one who waits in a view of all.
     * 
     * @param play The play.
     * @param index The index of the view.
     * @return The index of the player awaited, {@link Arrivals#NONE} for nobody.
     */
    static int getMissing(StagePlay play, int index)
    {
        int missing = Arrivals.NONE;
        for (int player = play.getPlayerCount() - 1; player >= 0; player--)
        {
            final int other = play.getArrivals().getMissing(player);
            if (other != Arrivals.NONE && play.getViews().isWatched(index, player))
            {
                missing = other;
            }
        }
        return missing;
    }

    /**
     * Get the text of a player awaited, who has no seconds left to answer in, written once.
     * 
     * @param missing The index of the player awaited.
     * @return The text.
     */
    private String getText(int missing)
    {
        if (texts[missing] == null)
        {
            texts[missing] = NetworkView.getWait(services, missing, 0);
        }
        return texts[missing];
    }

    /**
     * Draw the text in the views of those who wait; nothing while the play is black ({@link StagePlay#isBlack()}).
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        final PlayViews views = play.getViews();
        for (int drawn = 0; drawn < views.getDrawnCount() && !play.isBlack(); drawn++)
        {
            final int missing = getMissing(play, views.getDrawnIndex(drawn));
            if (missing != Arrivals.NONE)
            {
                view.render(frame,
                            getText(missing),
                            views.getDrawnView(drawn).getView().getViewport());
            }
        }
    }

    @Override
    public void close()
    {
        view.close();
    }
}
