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
 * The shift of a view from the view of the original (requirement V3, docs/remake/views.md): the columns and the lines
 * a larger view adds left of and above those of the original, so that the hero keeps his proportion of the view.
 * {@link StageCamera} places its views with them.
 */
public final class ViewShift
{
    /**
     * Get the shift of a view from the view of the original, so that the hero keeps his proportion of its width
     * (requirement V3).
     * 
     * @param view The view.
     * @return The columns added left of the column of the original, 0 in the view of the original.
     */
    public static int getX(PlayerView view)
    {
        return getX(view.getWidth());
    }

    /**
     * Get the shift of a view of a width from the view of the original, as {@link #getX(PlayerView)}.
     * 
     * @param width The width of the view, pixels.
     * @return The columns added left of the column of the original, 0 in the view of the original.
     */
    public static int getX(int width)
    {
        return (int) Math.floor(PlayerView.getAnchorX(width)) - PlayerView.HERO_X;
    }

    /**
     * Get the shift of a view from the view of the original, so that the hero keeps his proportion of its height.
     * 
     * @param view The view.
     * @param heroCenter The wanted {@code heroY - screenY}.
     * @return The lines added above the line of the original, 0 in the view of the original.
     */
    public static int getY(PlayerView view, int heroCenter)
    {
        return getY(view.getHeight(), heroCenter);
    }

    /**
     * Get the shift of a view of a height from the view of the original, as {@link #getY(PlayerView, int)}.
     * 
     * @param height The height of the view, pixels.
     * @param heroCenter The wanted {@code heroY - screenY}.
     * @return The lines added above the line of the original, 0 in the view of the original.
     */
    public static int getY(int height, int heroCenter)
    {
        return (int) Math.floor(PlayerView.getAnchorY(height, heroCenter)) - heroCenter;
    }

    /**
     * Private constructor: static methods only.
     */
    private ViewShift()
    {
        throw new UnsupportedOperationException();
    }
}
