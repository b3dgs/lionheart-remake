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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ambience.AmbienceView;

/**
 * The opacity of the pictures of the actors at the edges of a view larger than the window of the logic, when the
 * picture of the play is zoomed out (docs/remake/views.md, "Zoom"). The actors are created 16 pixels outside that
 * window at most ({@link com.b3dgs.lionheart.actor.ActorSpawn#CREATION}), less the pixels the camera moved by in the
 * step: their pictures come with the distance, from {@value #REACH} pixels, instead of appearing at once. Any part
 * inside the window shows the whole picture; the view of the logic changes nothing.
 */
public final class EdgeFade
{
    /** Distance from the window where nothing is seen, pixels. */
    public static final int REACH = 13;
    /** Distance from there to the whole picture, pixels. */
    public static final int RAMP = 8;

    /** Left of the window, pixels from the left of the view. */
    private double left;
    /** Right of the window, pixels from the left of the view. */
    private double right;
    /** Top of the window, pixels from the top of the view. */
    private double top;
    /** Bottom of the window, pixels from the top of the view. */
    private double bottom;
    /** {@code true} if the view is larger than the window. */
    private boolean wide;

    /**
     * Create the opacity of the pictures of a view.
     */
    public EdgeFade()
    {
        super();
    }

    /**
     * Place the window of the logic in the view, for the pictures of a frame.
     * 
     * @param window The window of the logic, now.
     * @param view The view.
     */
    public void place(CameraView window, AmbienceView view)
    {
        wide = view.getWidth() > StageCamera.WINDOW.width() || view.getHeight() > StageCamera.WINDOW.height();
        if (wide)
        {
            left = Scale.toPixels(window.getLeft()) - view.getPixelLeft(1.0) + view.getGuardLeft();
            right = left + Scale.toPixels(window.getWidth());
            bottom = view.getPixelTop(1.0) - Scale.toPixels(window.getBottom());
            top = bottom - Scale.toPixels(window.getHeight());
        }
    }

    /**
     * Tell if a picture may not be drawn whole.
     * 
     * @return {@code true} if the view is larger than the window.
     */
    public boolean isWide()
    {
        return wide;
    }

    /**
     * Get the opacity of a picture.
     * 
     * @param x Its left, pixels from the left of the drawing of the view.
     * @param y Its top, pixels from the top of the view.
     * @param width Its width, pixels.
     * @param height Its height, pixels.
     * @return The opacity, from 0 to 1.
     */
    public float getOpacity(double x, double y, double width, double height)
    {
        if (!wide)
        {
            return 1.0F;
        }
        final double aside = Math.max(left - x - width, x - right);
        final double over = Math.max(top - y - height, y - bottom);
        return (float) Math.clamp((REACH - Math.max(aside, over)) / RAMP, 0.0, 1.0);
    }
}
