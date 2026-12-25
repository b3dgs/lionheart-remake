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

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.stage.ThemeChange;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * The other theme of a stage, to which the colours of its picture slide in a part of it
 * ({@link ThemeChange}).
 * 
 * @param change The part of the stage, and the key of the theme.
 * @param parts The theme.
 */
public record PictureChange(ThemeChange change, ThemeParts parts)
{
    /**
     * Load the other theme of a stage.
     * 
     * @param resources The resources of the game.
     * @param change The change of the stage file, {@code null} for none.
     * @return The theme, {@code null} for none.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the theme cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the theme is refused.
     */
    public static PictureChange load(Resources resources, ThemeChange change)
    {
        if (change == null)
        {
            return null;
        }
        return new PictureChange(change, ThemeParts.load(resources, change.theme()));
    }

    /**
     * Get the folder of the theme: the pictures of its layers are there.
     * 
     * @return The folder, ending with a slash.
     */
    String folder()
    {
        final String path = change.theme().path();
        return path.substring(0, path.lastIndexOf('/') + 1);
    }
}
