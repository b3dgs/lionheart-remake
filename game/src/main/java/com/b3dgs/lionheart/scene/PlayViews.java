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

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The views of a play and their cameras: one for each player, side by side, or one that all of them share; which hero
 * each one shows, and which of them are drawn on this machine (docs/remake/coop.md, "Split screen",
 * docs/remake/versus.md, "View").
 */
final class PlayViews
{
    /** The play. */
    private final StagePlay play;
    /** The view of each player, or the only one, which all of them share. */
    private final List<PlayerView> views;
    /** The camera of the original of each view. */
    private final PlayCameras cameras;

    /**
     * Create the views of a play.
     * 
     * @param play The play.
     * @param views The view of each player, or one that all of them share.
     * @param cameras The cameras of the views.
     */
    private PlayViews(StagePlay play, List<PlayerView> views, PlayCameras cameras)
    {
        super();

        this.play = play;
        this.views = List.copyOf(views);
        this.cameras = cameras;
    }

    /**
     * Create the views of a play.
     * 
     * @param play The play.
     * @param views The view of each player, or one that all of them share.
     * @param cameras The cameras of the views.
     * @return The views.
     */
    static PlayViews create(StagePlay play, List<PlayerView> views, PlayCameras cameras)
    {
        return new PlayViews(play, views, cameras);
    }

    /**
     * Get the view of a player.
     * 
     * @param player The index of the player.
     * @return The view.
     */
    PlayerView get(int player)
    {
        return views.get(getViewIndex(player));
    }

    /**
     * Get the count of views.
     * 
     * @return The count of players, 1 when they share a view.
     */
    int getViewCount()
    {
        return views.size();
    }

    /**
     * Tell if several players share the only view.
     * 
     * @return {@code true} if they share it.
     */
    boolean isViewShared()
    {
        return views.size() < play.getPlayerCount();
    }

    /**
     * Tell if each of several players has a view of his own, side by side (docs/remake/coop.md, "Split screen").
     * 
     * @return {@code true} if they have.
     */
    boolean isApart()
    {
        return views.size() > 1;
    }

    /**
     * Tell if several heroes scroll together: they share a view, or the stage is the ride or the flight, whose forced
     * scrolling is one for all, its boss part included. Their cameras then have the same column, and each of them comes
     * back beside another one.
     * 
     * @return {@code true} if they do, {@code false} for a hero alone and for heroes each free in the stage.
     */
    boolean isTogether()
    {
        return isViewShared() || isApart() && (play.isRide() || play.isFlight());
    }

    /**
     * Tell if a view shows the place of the hero of a player: each hero of the play in a shared view, else its own one,
     * or a companion while he is not there.
     * 
     * @param view The index of the view.
     * @param player The index of the player.
     * @return {@code true} if it does.
     */
    boolean isWatched(int view, int player)
    {
        return play.isIn(player) && (isViewShared() || getWatched(view) == player);
    }

    /**
     * Tell if the hero of a player moves the camera of a view from a side to the other: each hero of the play when they
     * scroll together, else the one it shows.
     * 
     * @param view The index of the view.
     * @param player The index of the player.
     * @return {@code true} if he does.
     */
    boolean isFollowed(int view, int player)
    {
        return play.isIn(player) && (isTogether() || isWatched(view, player));
    }

    /**
     * Get the place a view shows, for what its picture tells by place.
     * 
     * @param view The index of the view.
     * @return The middle of its hero, or of the heroes who share it, meters.
     */
    double getShownX(int view)
    {
        if (!isViewShared())
        {
            return play.getPlace(getWatched(view)).getX();
        }
        return Scale.toMeters(cameras.getFocus().getX() / (double) (1 << Short.SIZE) + StageLevel.HERO_MIDDLE);
    }

    /**
     * Get the player whose hero the camera of a view that is not shared follows.
     * 
     * @param view The index of the view.
     * @return The player of the view, the first one whose hero is there while his own is not.
     */
    int getWatched(int view)
    {
        int watched = view;
        for (int player = play.getPlayerCount() - 1; player >= 0 && !play.isIn(view); player--)
        {
            if (play.isIn(player))
            {
                watched = player;
            }
        }
        return watched;
    }

    /**
     * Get the index of the view of a player: the view of an index is the one of the player of this index.
     * 
     * @param player The index of the player.
     * @return The index of the view, 0 when the players share it.
     */
    int getViewIndex(int player)
    {
        return isViewShared() ? 0 : player;
    }

    /**
     * Change the size of the view of a player, for the picture only ({@link PlayZoom}).
     * 
     * @param player The index of the player.
     * @param size The size of the view, pixels.
     */
    void resizeView(int player, ViewSize size)
    {
        cameras.resize(getViewIndex(player), size);
    }

    /**
     * Get the number of views drawn on this machine.
     * 
     * @return The number.
     */
    int getDrawnCount()
    {
        return isOwnDrawn() ? 1 : views.size();
    }

    /**
     * Tell if one view of several is drawn on this machine.
     * 
     * @return {@code true} if so.
     */
    private boolean isOwnDrawn()
    {
        return play.getShown().getOwn() != PlayShown.EVERY && isApart();
    }

    /**
     * Get the index of a view drawn on this machine.
     * 
     * @param drawn The place among the views drawn.
     * @return The index of the view.
     */
    int getDrawnIndex(int drawn)
    {
        return isOwnDrawn() ? play.getShown().getOwn() : drawn;
    }

    /**
     * Get a view drawn on this machine.
     * 
     * @param drawn The place among the views drawn.
     * @return The view.
     */
    PlayerView getDrawnView(int drawn)
    {
        return views.get(getDrawnIndex(drawn));
    }

    /**
     * Get the view where the panel of a player is drawn.
     * 
     * @param player The index of the player.
     * @return His view, or the only one drawn.
     */
    PlayerView getPanelView(int player)
    {
        return isOwnDrawn() ? views.get(play.getShown().getOwn()) : get(player);
    }

    /**
     * Get the camera of a view.
     * 
     * @param view The index of the view.
     * @return The camera.
     */
    StageCamera getViewCamera(int view)
    {
        return cameras.get(view);
    }

    /**
     * Get the cameras.
     * 
     * @return The cameras.
     */
    PlayCameras getCameras()
    {
        return cameras;
    }
}
