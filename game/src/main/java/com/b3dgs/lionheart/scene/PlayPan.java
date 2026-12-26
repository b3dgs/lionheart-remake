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

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.sound.SoundPan;

/**
 * Where the effects of a play are heard (docs/remake/sound.md, "Stereo"): the place of the source in the view of the
 * player who hears it, the shared one when the players share it. Two players side by side before the same screen hear a
 * source in the view that shows it, or in the one it is nearest to. The effects of the hero of the view are in the
 * middle. It only reads the play.
 */
final class PlayPan implements SoundPan
{
    /** Every view drawn on this machine. */
    private static final int DRAWN = -1;

    /** The views. */
    private final PlayViews views;
    /** The view of the player who hears, {@link #DRAWN} for those drawn here. */
    private final int heard;
    /** The numbers of a camera. */
    private final CameraView camera = new CameraView();

    /**
     * Create the pan.
     * 
     * @param views The views of the play.
     * @param heard The view of the player who hears, {@link #DRAWN} for those drawn here.
     */
    private PlayPan(PlayViews views, int heard)
    {
        super();

        this.views = views;
        this.heard = heard;
    }

    /**
     * Create the pan of the players of this machine.
     * 
     * @param views The views of the play.
     * @return The pan.
     */
    static PlayPan ofDrawn(PlayViews views)
    {
        return new PlayPan(views, DRAWN);
    }

    /**
     * Create the pan of the player of a view, whatever machine draws it.
     * 
     * @param views The views of the play.
     * @param view The index of the view.
     * @return The pan.
     */
    static PlayPan of(PlayViews views, int view)
    {
        return new PlayPan(views, view);
    }

    /**
     * Tell if a view is the one of the hero of a player: his own, the one that shows him while its own hero is not
     * there, or the one that all share.
     * 
     * @param view The index of the view.
     * @param player The index of the player, {@link Event#NONE} for an effect of no hero.
     * @return {@code true} if so.
     */
    private boolean isHero(int view, int player)
    {
        return player != Event.NONE
               && (views.isViewShared() || view == player || views.getWatched(view) == player);
    }

    @Override
    public double getPan(int player, double sourceX, double sourceY)
    {
        final int count = heard == DRAWN ? views.getDrawnCount() : 1;
        double nearest = Double.POSITIVE_INFINITY;
        double side = CENTER;
        for (int i = 0; i < count; i++)
        {
            final int view = heard == DRAWN ? views.getDrawnIndex(i) : heard;
            if (isHero(view, player))
            {
                return CENTER;
            }
            camera.sample(views.get(view).getCamera(), 1.0);
            final double x = getSide(sourceX, camera.getLeft(), camera.getWidth());
            final double y = getSide(sourceY, camera.getBottom(), camera.getHeight());
            final double distance = Math.max(Math.abs(x), Math.abs(y));
            if (distance < nearest)
            {
                nearest = distance;
                side = x;
            }
        }
        return Math.clamp(side, -1.0, 1.0) * MOST;
    }

    /**
     * Get a place in a view, from the middle.
     * 
     * @param place The place, meters.
     * @param start The start of the view, meters.
     * @param size The size of the view, meters.
     * @return 0 in the middle, -1 at the start, 1 at the end, more outside.
     */
    private static double getSide(double place, double start, double size)
    {
        return (place - start) / size * 2.0 - 1.0;
    }
}
