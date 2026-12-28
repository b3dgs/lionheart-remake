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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.view.HeroColors;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The drawing of the panel of each player at the top of his view, its right group at the right border of the view, or
 * at his side of the view that the players share, or at the left of one of several views side by side: it keeps its
 * size while the picture is zoomed, or follows the border where the window has no room for that
 * ({@link PlayerView#getFront()}). With them, the pennant of each player who waits
 * for others, in his panel and over his head.
 */
final class PlayPanels implements AutoCloseable
{
    /** The play. */
    private final StagePlay play;
    /** The panels. */
    private final PanelView panel;
    /** The pennants of the heroes who wait for others. */
    private final ReadyDrawing ready;
    /** The layout of the panel of each view. */
    private final List<PanelLayout> layouts = new ArrayList<>();
    /** The width of the view of each layout. */
    private final int[] widths;

    /**
     * Create the panels.
     * 
     * @param play The play.
     * @param cache The images of the scene.
     * @param resources The resources of the game.
     */
    PlayPanels(StagePlay play, ImageCache cache, Resources resources)
    {
        super();

        this.play = play;
        ready = new ReadyDrawing(play, cache, resources);
        if (play.getPlayerCount() > 1)
        {
            final HeroColors colors = HeroColors.load(resources);
            panel = new PanelView(cache,
                                  resources,
                                  IntStream.range(0, play.getPlayerCount()).mapToObj(colors::getFace).toList());
        }
        else
        {
            panel = new PanelView(cache, resources);
        }
        widths = new int[play.getPlayerCount()];
        for (int player = 0; player < widths.length; player++)
        {
            final PlayerView view = play.getViews().getPanelView(player);
            layouts.add(getLayout(view, player));
            widths[player] = view.getFront().width();
        }
    }

    /**
     * Get the layout of the panel of a player in his view of its present size.
     * 
     * @param view The view.
     * @param player The index of the player.
     * @return The layout, his own part of a view that the players share, or the same panel at the left
     *         of a view of his own beside others, which has no room for the one of a whole view.
     */
    private PanelLayout getLayout(PlayerView view, int player)
    {
        if (play.getPlayerCount() > 1)
        {
            final PlayViews views = play.getViews();
            final int place = views.isViewShared() || views.getDrawnCount() < views.getViewCount() ? player : 0;
            return play.getArena() == null
                ? PanelLayout.ofStory(view.getWidth(), place)
                : PanelLayout.ofShared(view.getWidth(), place);
        }
        final int base = view.getBase().width();
        return PanelLayout.of(Game.VIEW, base).widen(view.getFront().width() - base);
    }

    /**
     * Draw the panels.
     * 
     * @param frame The frame, with the viewport of the whole frame.
     */
    void render(CommandBuffer frame)
    {
        for (int player = 0; player < widths.length; player++)
        {
            final PlayerView view = play.getViews().getPanelView(player);
            final Viewport viewport = view.getFront();
            if (widths[player] != viewport.width())
            {
                layouts.set(player, getLayout(view, player));
                widths[player] = viewport.width();
            }
            view.openFront(frame);
            panel.render(frame, play.getPanel(player), layouts.get(player), viewport.x(), viewport.y());
            ready.renderPanel(frame, player, layouts.get(player), viewport);
        }
        frame.resetViewport();
    }

    /**
     * Draw the pennant of a hero who waits for others over his head ({@link ReadyDrawing}).
     * 
     * @param commands The buffer of the view.
     * @param player The index of his player.
     * @param x His middle in the view, pixels.
     * @param feet His feet in the view, pixels.
     */
    void renderHead(CommandBuffer commands, int player, double x, double feet)
    {
        ready.renderHead(commands, player, x, feet);
    }

    @Override
    public void close()
    {
        ready.close();
        panel.close();
    }
}
