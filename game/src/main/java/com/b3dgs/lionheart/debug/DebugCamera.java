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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.PlayerView;

/**
 * The camera the debug view draws the map with: a copy of the one of a view at the part of the step drawn, on the whole
 * column and line where the tiles are drawn ({@link PlayerView#getPixelLeft(double)}), so that a line of the debug view
 * stays on its tile between two steps. The camera of the view is read, never moved.
 */
final class DebugCamera
{
    /** What the camera shows. */
    private final CameraView numbers = new CameraView();
    /** The camera, of the size of the view, {@code null} until sampled. */
    private Camera camera;

    /**
     * Create the camera.
     */
    DebugCamera()
    {
        super();
    }

    /**
     * Place the camera on a view.
     * 
     * @param view The view.
     * @param alpha The part of a step elapsed since the last step.
     * @return What the view shows, valid until the next call.
     */
    CameraView sample(PlayerView view, double alpha)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        if (camera == null || camera.getFrameWidth() != width || camera.getFrameHeight() != height)
        {
            camera = new Camera(width, height, Scale.toMeters(width));
        }
        camera.setPosition(Scale.toMeters(view.getPixelLeft(alpha) + width / 2.0),
                           Scale.toMeters(view.getPixelTop(alpha) - height / 2.0));
        camera.capture();
        numbers.sample(camera, 1.0);
        return numbers;
    }
}
