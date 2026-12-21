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

import java.util.function.Supplier;

import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.PointerCapture;
import com.b3dgs.lionengine.platform.PresentationGeometry;

/**
 * The mouse held in the window of the desktop while the hero flies by the mouse in the cheat mode (owner, 2026-12-21:
 * lock the mouse on the fly cheat): its moves are read as motions in pixels of the frame, the pointer never leaves the
 * window, and the system cursor is not drawn. Released at once outside the flight: the pause, the quit dialogue, the
 * menus.
 */
public final class PlayPointer
{
    /** The capture of the platform. */
    private final PointerCapture capture;
    /** The geometry of the frame in the window, for the scale of the motions. */
    private final Supplier<PresentationGeometry> geometry;

    /**
     * Create the mouse held.
     * 
     * @param capture The capture of the platform.
     * @param geometry The geometry of the frame in the window.
     */
    PlayPointer(PointerCapture capture, Supplier<PresentationGeometry> geometry)
    {
        super();

        this.capture = capture;
        this.geometry = geometry;
    }

    /**
     * Create the mouse held of a platform.
     * 
     * @param platform The platform.
     * @return The mouse held, {@code null} where there is no mouse to hold (Android, the headless platform).
     */
    public static PlayPointer of(Platform platform)
    {
        final PointerCapture capture = platform.getCapability(PointerCapture.class);
        if (capture == null)
        {
            return null;
        }
        return new PlayPointer(capture, platform::getPresentationGeometry);
    }

    /**
     * Hold or release the mouse; asked only on a change. The motions before a hold are dropped.
     * 
     * @param held {@code true} to hold it in the window.
     */
    void hold(boolean held)
    {
        if (capture.isCaptured() != held)
        {
            capture.setCaptured(held);
            if (held)
            {
                capture.takeMotionX();
                capture.takeMotionY();
            }
        }
    }

    /**
     * Tell whether the mouse is held.
     * 
     * @return {@code true} while held.
     */
    boolean isHeld()
    {
        return capture.isCaptured();
    }

    /**
     * Take the horizontal motion since the last take.
     * 
     * @return The motion, pixels of the frame.
     */
    double takeX()
    {
        return capture.takeMotionX() / geometry.get().scaleX();
    }

    /**
     * Take the vertical motion since the last take.
     * 
     * @return The motion, pixels of the frame, y down.
     */
    double takeY()
    {
        return capture.takeMotionY() / geometry.get().scaleY();
    }
}
