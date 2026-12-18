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
package com.b3dgs.lionheart.convert.picture;

/**
 * The key of the image of a sheet file ({@code lionengine.sheet}).
 */
final class SheetImages
{
    /**
     * Get the key of an image.
     * 
     * @param folder The folder of the sheet file under the resources.
     * @param name The name of the image file.
     * @return The key, the path of the image under the resources.
     */
    static String key(String folder, String name)
    {
        return folder + "/" + name;
    }

    /**
     * Create the helper, never used.
     */
    private SheetImages()
    {
        throw new UnsupportedOperationException();
    }
}
