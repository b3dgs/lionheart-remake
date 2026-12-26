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

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The zoom of the picture of the play by the wheel of the mouse (docs/remake/views.md, "Zoom"): the frame takes fewer
 * or more lines of the map, at the proportion of the view, and the window shows it as large as before. Every pixel of
 * the map stays one pixel of the frame, so the layers, the colours of the lines, the water and the effects are drawn
 * as without zoom. It changes the size of the view drawn only: neither the simulation, nor the camera of the logic, nor
 * its window. Only the view of one player in the base and the wide modes zooms. The size goes to the one of a notch by
 * steps of an even number of lines, the largest first; it is kept from a stage to the next.
 */
final class PlayZoom
{
    /**
     * The lines of the frame of each notch, from the farthest: they divide 1080 or 2160, so a full screen of these
     * heights shows whole pixels. The farthest shows a little more than the window of the logic
     * ({@link StageCamera#WINDOW}), as far as the actors are created without being seen to.
     */
    private static final int[] NOTCHES =
    {
        StageCamera.FARTHEST.height(), 240, 216, 180, 160
    };
    /** The notch without zoom, {@link ViewMode#BASE} and {@link ViewMode#WIDE}. */
    private static final int OWN = 1;
    /** Part of the lines left covered by a step. */
    private static final int PART = 4;

    /** The view zoomed. */
    private final PlayerView view;
    /** The size of the frame without zoom. */
    private final ViewSize base;
    /** The notch asked for, {@link #OWN} without zoom. */
    private int notch = OWN;
    /** The first notch the platform and the mode allow. */
    private int first;
    /** The last notch the mode allows. */
    private final int last;
    /** The size of the frame. */
    private ViewSize size;

    /**
     * Create the zoom, the picture at its own size.
     * 
     * @param views The view of each player.
     * @param base The size of the frame without zoom.
     * @param allowed {@code true} if the frame can change its size and is not the one of the original display.
     */
    PlayZoom(List<PlayerView> views, ViewSize base, boolean allowed)
    {
        super();

        this.base = base;
        view = views.get(0);
        size = base;
        final boolean zooms = allowed && views.size() == 1 && base.height() == NOTCHES[OWN] && !view.isOriginal();
        first = zooms ? 0 : OWN;
        last = zooms ? NOTCHES.length - 1 : OWN;
        if (zooms)
        {
            view.setLargest(getSize(NOTCHES[0]));
        }
    }

    /**
     * Get the size of the frame of a number of lines, at the proportion of the frame without zoom: even numbers, so
     * the middle of the view is a whole pixel.
     * 
     * @param lines The lines.
     * @return The size, the one without zoom for its lines.
     */
    private ViewSize getSize(int lines)
    {
        if (lines == base.height())
        {
            return base;
        }
        final double half = lines * (double) base.width() / base.height() / 2.0;
        return new ViewSize(2 * Math.toIntExact(Math.round(half)), lines);
    }

    /**
     * Get the size of the frame.
     * 
     * @return The size, pixels.
     */
    ViewSize getSize()
    {
        return size;
    }

    /**
     * Read the wheel and move the size towards the notch, before the step of the play, the pause included.
     * 
     * @param play The play.
     * @param input The actions of the player.
     */
    void step(StagePlay play, ActionFrame input)
    {
        if (input.wasPressed(Actions.ZOOM_RESET))
        {
            notch = OWN;
        }
        if (input.wasPressed(Actions.ZOOM_IN))
        {
            notch = Math.min(notch + 1, last);
        }
        if (input.wasPressed(Actions.ZOOM_OUT))
        {
            notch = Math.max(notch - 1, hasRoom(play) ? first : Math.min(notch, OWN));
        }
        final int left = NOTCHES[notch] - size.height();
        if (left != 0 && last != OWN)
        {
            final int lines = Math.clamp(Math.ceilDiv(Math.abs(left), PART * 2) * 2L, 2, Math.abs(left));
            resize(play, getSize(size.height() + Integer.signum(left) * lines));
        }
    }

    /**
     * Give the picture its own size back at once where the map has no room for a larger one, after the step of the
     * play: another map, or the arena of a boss.
     * 
     * @param play The play.
     */
    void fit(StagePlay play)
    {
        if (size.height() > base.height() && !play.getCamera(0).hasRoom(view, size))
        {
            notch = OWN;
            resize(play, base);
        }
    }

    /**
     * Take the size without zoom back: the platform refused the present one, larger than its window. A larger one is
     * not asked again.
     * 
     * @param play The play.
     */
    void refuse(StagePlay play)
    {
        first = OWN;
        notch = OWN;
        resize(play, base);
    }

    /**
     * Tell if the map has room for the largest size.
     * 
     * @param play The play.
     * @return {@code true} if it has.
     */
    private boolean hasRoom(StagePlay play)
    {
        return play.getCamera(0).hasRoom(view, view.getLargest());
    }

    /**
     * Change the size.
     * 
     * @param play The play.
     * @param wanted The size.
     */
    private void resize(StagePlay play, ViewSize wanted)
    {
        size = wanted;
        play.getViews().resizeView(0, wanted);
    }
}
