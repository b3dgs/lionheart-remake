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
 * A picture of the stage given to the renderer: its texture, and the index map that gives each pixel the colour of
 * its line.
 * 
 * @param texture The handle of the texture.
 * @param indexMap The handle of the index map, 0 for none: the picture is drawn as it is.
 * @param width The width of the picture.
 * @param height The height of the picture.
 */
record IndexedPicture(int texture, int indexMap, int width, int height)
{
    // Record
}
