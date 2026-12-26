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

/**
 * The view of {@link Copper} on the map and the cameras of the original in it, in pixels.
 */
final class CopperCamera
{
    /** Left of the view, in pixels of the map. */
    private int left;
    /** Top of the view, in pixels of the map. */
    private int top;
    /** Columns of the view left of the picture of the original. */
    private int shiftX;
    /** Lines of the view above the picture of the original. */
    private int shiftY;
    /** Horizontal camera of the original. */
    private int cameraX;
    /** Vertical camera of the original. */
    private int cameraY;
    /** Horizontal camera of the layers: the camera, or the counter of the ride. */
    private int layersX;

    /**
     * Create the camera.
     */
    CopperCamera()
    {
        super();
    }

    /**
     * Place the view on the map, and the cameras of the original in it.
     * 
     * @param viewLeft The left of the view, in pixels of the map.
     * @param viewTop The top of the view, in pixels of the map.
     * @param viewShiftX The columns of the view left of the picture of the original.
     * @param viewShiftY The lines of the view above the picture of the original.
     * @param margin The columns of the map left of the picture of the original.
     * @param counters The counters of the layers.
     */
    void set(int viewLeft, int viewTop, int viewShiftX, int viewShiftY, int margin, LayerCounters counters)
    {
        left = viewLeft;
        top = viewTop;
        shiftX = viewShiftX;
        shiftY = viewShiftY;
        cameraX = left - margin + shiftX;
        cameraY = top - StageCamera.TOP + shiftY;
        layersX = counters.isRide() ? counters.getRide() : cameraX;
    }

    /**
     * Get the left of the view.
     * 
     * @return The pixels.
     */
    int getLeft()
    {
        return left;
    }

    /**
     * Get the top of the view.
     * 
     * @return The pixels.
     */
    int getTop()
    {
        return top;
    }

    /**
     * Get the columns of the view left of the picture of the original.
     * 
     * @return The pixels.
     */
    int getShiftX()
    {
        return shiftX;
    }

    /**
     * Get the lines of the view above the picture of the original.
     * 
     * @return The pixels.
     */
    int getShiftY()
    {
        return shiftY;
    }

    /**
     * Get the horizontal camera of the original.
     * 
     * @return The pixels.
     */
    int getCameraX()
    {
        return cameraX;
    }

    /**
     * Get the vertical camera of the original.
     * 
     * @return The pixels.
     */
    int getCameraY()
    {
        return cameraY;
    }

    /**
     * Get the horizontal camera of the layers.
     * 
     * @return The pixels.
     */
    int getLayersX()
    {
        return layersX;
    }
}
