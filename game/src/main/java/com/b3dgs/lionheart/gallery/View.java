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
package com.b3dgs.lionheart.gallery;

/**
 * What the gallery shows of one file: updated at the fixed step, drawn on the canvas, closed when another file is
 * shown.
 */
interface View
{
    /**
     * Get the text under the picture.
     * 
     * @return The text, ASCII.
     */
    String label();

    /**
     * Advance in time.
     * 
     * @param stepSeconds The step, in seconds.
     */
    void update(double stepSeconds);

    /**
     * Draw what is shown.
     * 
     * @param canvas The canvas of the gallery.
     */
    void render(Canvas canvas);

    /**
     * Release what the view loaded.
     */
    void close();
}
