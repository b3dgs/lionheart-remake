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

import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.PresentationGeometry;
import com.b3dgs.lionengine.platform.SafeArea;
import com.b3dgs.lionheart.input.TouchControls;

/**
 * The borders of the screen where the system takes the gestures of its own navigation (back on the sides, home at the
 * bottom), kept clear of the touch controls: a thumb on the pad never leaves the play. A border beside the frame takes
 * its part of them, and a side without gesture moves nothing.
 */
public final class TouchSafeArea
{
    /** The platform, for the place of the frame on the screen. */
    private final Platform platform;
    /** The borders of the platform. */
    private final SafeArea area;

    /**
     * Create the borders.
     * 
     * @param platform The platform, for the place of the frame on the screen.
     * @param area The borders of the platform.
     */
    private TouchSafeArea(Platform platform, SafeArea area)
    {
        super();

        this.platform = platform;
        this.area = area;
    }

    /**
     * Create the borders of a platform.
     * 
     * @param platform The platform.
     * @return The borders, {@code null} where the system takes no gesture (the desktop).
     */
    public static TouchSafeArea of(Platform platform)
    {
        final SafeArea area = platform.getCapability(SafeArea.class);
        return area == null ? null : new TouchSafeArea(platform, area);
    }

    /**
     * Keep the controls clear of the borders as they are now: they change with a rotation or another navigation mode.
     * 
     * @param controls The controls, changed.
     */
    void clear(TouchControls controls)
    {
        final PresentationGeometry frame = platform.getPresentationGeometry();
        final int right = platform.getSurfaceWidth() - frame.x() - frame.width();
        final int bottom = platform.getSurfaceHeight() - frame.y() - frame.height();
        controls.keepClear(toPixels(area.getLeft(), frame.x(), frame.scaleX()),
                           toPixels(area.getRight(), right, frame.scaleX()),
                           toPixels(area.getBottom(), bottom, frame.scaleY()));
    }

    /**
     * Get the part of the frame that a border takes.
     * 
     * @param border The border, pixels of the screen, 0 without gesture.
     * @param beside What is between the side of the screen and the frame, pixels of the screen.
     * @param scale The pixels of the screen by pixel of the frame.
     * @return The whole pixels of the frame, 0 for a border that ends beside it.
     */
    private static int toPixels(int border, int beside, double scale)
    {
        return border == 0 ? 0 : Math.max(0, (int) Math.ceil((border - beside) / scale));
    }
}
