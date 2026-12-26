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
package com.b3dgs.lionheart.view.ambience;

/**
 * What the ambience reads of the view of a player: its place in the level and its size, in pixels.
 */
public interface AmbienceView
{
    /**
     * Get the column of the level at the left of the view.
     * 
     * @param alpha The part of a step elapsed since the last step.
     * @return The column, in pixels of the level from its left.
     */
    int getPixelLeft(double alpha);

    /**
     * Get the line of the level at the top of the view.
     * 
     * @param alpha The part of a step elapsed since the last step.
     * @return The line, in pixels of the level from its bottom, y upwards.
     */
    int getPixelTop(double alpha);

    /**
     * Get the width of the view.
     * 
     * @return The width in pixels.
     */
    int getWidth();

    /**
     * Get the height of the view.
     * 
     * @return The height in pixels.
     */
    int getHeight();

    /**
     * Get the columns drawn left of the view: a column {@code x} of the view is drawn at {@code x + getGuardLeft()}.
     * 
     * @return The columns, 0 for none.
     */
    int getGuardLeft();

    /**
     * Get the columns drawn right of the view.
     * 
     * @return The columns, 0 for none.
     */
    int getGuardRight();
}
