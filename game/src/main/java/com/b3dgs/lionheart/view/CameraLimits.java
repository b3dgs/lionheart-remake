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
 * The limits of the camera of a player in its map ({@link StageCamera}): those of the camera of the logic
 * (docs/reference/specs/camera-display.md, "Limits of the camera") and those of the views drawn, which keep inside what
 * the original can show and never move by themselves at a start, a switch or a left limit set in the play
 * (docs/remake/views.md, "Decisions", 4 and 7). In pixels of the map from its top left corner, Y down.
 */
final class CameraLimits
{
    /** Most columns a view shows left of the picture of the original: those of {@link StageCamera#FARTHEST}. */
    private static final int WIDEST_SHIFT = ViewShift.getX(StageCamera.FARTHEST.width());
    /**
     * Least of the most columns a view shows left of the picture of the original in the ride: those of the base view,
     * whatever the start.
     */
    private static final int RIDE_SHIFT = ViewShift.getX(ViewMode.BASE.getMaxWidth());

    /** Width of the map, in pixels. */
    private int mapWidth;
    /** Height of the map, in pixels. */
    private int mapHeight;
    /** Left limit of the camera, pixels: 0, or the one a boss part sets (camera-display.md, 9136 in 1_e). */
    private int leftLimit;
    /**
     * Lowest place of the picture of the original for the left of a view, pixels: {@link #leftLimit}, or a lower one
     * until the camera went far enough from a limit set in the play ({@link #setLeftLimit(int)}) or from the start of
     * the map of the airship ({@link #open()}). It only goes up to the limit, with the camera, so it never moves a
     * view.
     */
    private int viewLimit;
    /** {@code true} for the camera of the ride of world 5. */
    private boolean ride;
    /** {@code true} in the map of the boss part of the ride: without a tile at its left, a view may start before it. */
    private boolean leftOpen;
    /** Most columns a view shows left of the picture of the original: fewer at the start of the ride. */
    private int mostShift = WIDEST_SHIFT;
    /** {@link #mostShift} at the start of the ride. */
    private int startShift = WIDEST_SHIFT;
    /** Camera of the logic at the start of the ride. */
    private int startX;

    /**
     * Create the limits of a map.
     * 
     * @param mapWidth The width of the map, in pixels.
     * @param mapHeight The height of the map, in pixels.
     */
    CameraLimits(int mapWidth, int mapHeight)
    {
        super();

        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    /**
     * Set the size of the map, the left limits kept.
     * 
     * @param width The width of the map, in pixels.
     * @param height The height of the map, in pixels.
     */
    void setMap(int width, int height)
    {
        mapWidth = width;
        mapHeight = height;
    }

    /**
     * Put the left limits of the camera and of the views on the left of the map.
     */
    void reset()
    {
        leftLimit = 0;
        viewLimit = 0;
    }

    /**
     * Start the views at a place of the camera of the logic, at once.
     * 
     * @param screenX The horizontal camera of the logic, kept in the limits.
     */
    void start(int screenX)
    {
        viewLimit = leftOpen ? Math.min(leftLimit, screenX - WIDEST_SHIFT) : leftLimit;
        mostShift = ride && !leftOpen ? Math.clamp(screenX, RIDE_SHIFT, WIDEST_SHIFT) : WIDEST_SHIFT;
        startShift = mostShift;
        startX = screenX;
    }

    /**
     * Let the views start before the left of the map in the ride: the map of the airship has no tile there. Call it
     * before {@link #start(int)}, and {@link #keepShift(int)} after it.
     * 
     * @return The most columns a view shows left of the picture of the original now.
     */
    int open()
    {
        leftOpen = ride;
        return mostShift;
    }

    /**
     * Keep the place of the picture of the original in the views after a start.
     * 
     * @param shift The most columns a view shows left of the picture of the original, given by {@link #open()}.
     */
    void keepShift(int shift)
    {
        mostShift = shift;
        startShift = shift;
    }

    /**
     * Let the limits of the views follow the camera of the logic, never faster than it, so that no view moves by
     * itself: the lowest left of the views to the left limit, and in the ride the columns shown left of the picture of
     * the original by the part of the map covered since the start.
     * 
     * @param screenX The horizontal camera of the logic after its step.
     */
    void follow(int screenX)
    {
        viewLimit = Math.clamp((long) screenX - WIDEST_SHIFT, viewLimit, leftLimit);
        if (mostShift < WIDEST_SHIFT && screenX > startX)
        {
            final int covered = (WIDEST_SHIFT - startShift) * (screenX - startX) / (getRightLimit() - startX);
            mostShift = Math.max(mostShift, startShift + covered);
        }
    }

    /**
     * Keep a horizontal camera in the limits.
     * 
     * @param x The camera.
     * @return The camera kept.
     */
    int limitX(int x)
    {
        return Math.clamp(x, leftLimit, Math.max(leftLimit, getRightLimit()));
    }

    /**
     * Keep a vertical camera in the limits: the lower one, then the upper one.
     * 
     * @param y The camera.
     * @return The camera kept.
     */
    int limitY(int y)
    {
        return Math.clamp(y, 0, Math.max(0, getLowerLimit()));
    }

    /**
     * Tell if a view of a width fits between the first and the last column the original can show: from the left limit
     * plus the margin to the right limit plus the margin and the width of the picture of the original.
     * 
     * @param width The width of the view, pixels.
     * @return {@code true} if it fits, else it is kept inside the map only.
     */
    boolean fitsWidth(int width)
    {
        return (long) getRightLimit() + PlayerView.ORIGINAL_WIDTH - leftLimit >= width;
    }

    /**
     * Get the lowest left of a view inside the map: the left of the map, or with a left limit the column where the
     * picture of the original starts at that limit; lower until the views went that far ({@link #viewLimit}).
     * 
     * @param margin The columns of the map left of the picture of the original.
     * @return The lowest left, pixels of the map.
     */
    int getMapLow(int margin)
    {
        return Math.min(viewLimit + margin, leftLimit > 0 ? leftLimit + margin : 0);
    }

    /**
     * Get the lowest left of a view of a width: the column where the picture of the original starts at the limit of
     * the views, or the left of the map ({@link #getMapLow(int)}) if the view does not fit ({@link #fitsWidth(int)}).
     * 
     * @param width The width of the view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @return The lowest left, pixels of the map.
     */
    int getLow(int width, int margin)
    {
        return fitsWidth(width) ? viewLimit + margin : getMapLow(margin);
    }

    /**
     * Get the highest left of a view of a width: its right at the last column the original shows, or at the right of
     * the map if the view does not fit ({@link #fitsWidth(int)}), never left of the lowest left.
     * 
     * @param width The width of the view, pixels.
     * @param margin The columns of the map left of the picture of the original.
     * @return The highest left, pixels of the map.
     */
    int getHigh(int width, int margin)
    {
        final int high;
        if (fitsWidth(width))
        {
            high = getRightLimit() + margin + PlayerView.ORIGINAL_WIDTH - width;
        }
        else
        {
            high = Math.max(getMapLow(margin), mapWidth - width);
        }
        return high;
    }

    /**
     * Get the highest top of a view of a height kept below the line {@value StageCamera#TOP}: its bottom at the bottom
     * of the map, never above the line 0.
     * 
     * @param height The height of the view, pixels.
     * @return The highest top, pixels from the top of the map.
     */
    int getTopHigh(int height)
    {
        return Math.max(0, mapHeight - height);
    }

    /**
     * Get the lowest top of a view of a height: the line {@value StageCamera#TOP}, or the line 0 for a map too low for
     * it.
     * 
     * @param height The height of the view, pixels.
     * @return The lowest top, pixels from the top of the map.
     */
    int getTopLow(int height)
    {
        return mapHeight - height >= StageCamera.TOP ? StageCamera.TOP : 0;
    }

    /**
     * Use the limits of the ride of world 5, or not ({@link StageCamera#setRide(boolean)}).
     * 
     * @param ride {@code true} for the ride.
     */
    void setRide(boolean ride)
    {
        this.ride = ride;
    }

    /**
     * Tell whether the limits are those of the ride.
     * 
     * @return {@code true} for the ride.
     */
    boolean isRide()
    {
        return ride;
    }

    /**
     * Set the left limit of the camera, the views not moved ({@link StageCamera#setLeftLimit(int)}).
     * 
     * @param leftLimit The limit, pixels from the left of the map.
     */
    void setLeftLimit(int leftLimit)
    {
        this.leftLimit = leftLimit;
        viewLimit = Math.min(viewLimit, leftLimit);
    }

    /**
     * Get the left limit of the camera.
     * 
     * @return The limit, pixels from the left of the map, 0 by default.
     */
    int getLeftLimit()
    {
        return leftLimit;
    }

    /**
     * Get the right limit of the camera.
     * 
     * @return The limit, {@code mapW x 16 - 304}.
     */
    int getRightLimit()
    {
        return mapWidth - StageCamera.RIGHT;
    }

    /**
     * Get the lower limit of the camera.
     * 
     * @return The limit, {@code mapH x 16 - 224}.
     */
    int getLowerLimit()
    {
        return mapHeight - StageCamera.BOTTOM;
    }

    /**
     * Get the most columns a view shows left of the picture of the original.
     * 
     * @return The columns, fewer at the start of the ride.
     */
    int getMostShift()
    {
        return mostShift;
    }

    /**
     * Get the width of the map.
     * 
     * @return The width, in pixels.
     */
    int getMapWidth()
    {
        return mapWidth;
    }

    /**
     * Get the height of the map.
     * 
     * @return The height, in pixels.
     */
    int getMapHeight()
    {
        return mapHeight;
    }

    /**
     * Get the left limit of a view wider than the original.
     * 
     * @return The limit, in pixels.
     */
    int getViewLimit()
    {
        return viewLimit;
    }

    /**
     * Bring a speed towards a wanted one by a step at most.
     * 
     * @param speed The speed.
     * @param wanted The wanted speed.
     * @param change The step.
     * @return The new speed.
     */
    static int approach(int speed, int wanted, int change)
    {
        if (speed < wanted)
        {
            return Math.min(wanted, speed + change);
        }
        return Math.max(wanted, speed - change);
    }

    /**
     * Keep a side of a view between the farthest places that show the hero.
     * 
     * @param side The side, pixels of the map.
     * @param most The highest place.
     * @param least The lowest place.
     * @return The side.
     */
    static int see(int side, int most, int least)
    {
        return Math.clamp(side, least, Math.max(least, most));
    }

    /**
     * Check if a value is in a range.
     * 
     * @param value The value.
     * @param low The lowest one.
     * @param high The highest one.
     * @return {@code true} if it is.
     */
    private static boolean isIn(int value, int low, int high)
    {
        return value >= low && value <= high;
    }

    /**
     * Show the limits of another camera.
     * 
     * @param left The left limit, in pixels.
     * @param view The left limit of a wider view, in pixels.
     * @param shift The most a wider view is shifted, in pixels.
     * @throws IllegalStateException If no view can be placed between them in this map.
     */
    void show(int left, int view, int shift)
    {
        final boolean inside = isIn(left, 0, Math.max(0, getRightLimit())) && isIn(view, -WIDEST_SHIFT, left);
        if (!inside || !isIn(shift, 0, WIDEST_SHIFT))
        {
            throw new IllegalStateException("Not of this stage: camera " + left + " (" + view + ") + " + shift);
        }
        leftLimit = left;
        viewLimit = view;
        mostShift = shift;
    }
}
