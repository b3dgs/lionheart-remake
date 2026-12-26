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

import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * How the views of the players share the screens.
 */
enum ScreenPlan
{
    /** A view per player, side by side; the whole screen for one player. */
    SPLIT(PlayShown.EVERY),
    /** One view for every player. */
    SHARED(PlayShown.EVERY),
    /** A view per player, each as large as a screen; this machine draws the one of the first player. */
    HOST(0),
    /** A view per player, each as large as a screen; this machine draws the one of the second player. */
    GUEST(1);

    /** The only view drawn. */
    private final int own;

    /**
     * Create a plan.
     * 
     * @param own The only view drawn, {@link PlayShown#EVERY} for all of them.
     */
    ScreenPlan(int own)
    {
        this.own = own;
    }

    /**
     * Get the only view drawn on this machine.
     * 
     * @return The view, {@link PlayShown#EVERY} for all of them.
     */
    int getOwn()
    {
        return own;
    }

    /**
     * Create the views.
     * 
     * @param size The size of the screen.
     * @param players The number of players.
     * @param original {@code true} for the picture of the original in its frame.
     * @return The views.
     */
    List<PlayerView> createViews(ViewSize size, int players, boolean original)
    {
        final int count = this == SHARED ? 1 : players;
        if (!original && own == PlayShown.EVERY)
        {
            return PlayTouch.split(size, count);
        }
        final List<PlayerView> views = new ArrayList<>(count);
        for (int player = 0; player < count; player++)
        {
            views.add(original ? new PlayerView(player, getOriginal(OriginalScreen.getLeftTwo(), player, count))
                               : new PlayerView(player, size));
        }
        return views;
    }

    /**
     * Get the place of a view in the frame of the original.
     * 
     * @param left The left of the picture in the frame.
     * @param view The view.
     * @param views The number of views.
     * @return The place.
     */
    Viewport getOriginal(int left, int view, int views)
    {
        return own == PlayShown.EVERY ? OriginalScreen.getViewport(left, view, views)
                                      : OriginalScreen.getViewport(left, 0, 1);
    }
}
