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
package com.b3dgs.lionheart.editor.scenery;

import java.awt.Component;
import java.awt.Graphics;

import javax.swing.Icon;

/**
 * An icon in the middle of a larger place, so that the names beside icons of several sizes line up.
 * 
 * @param icon The icon.
 * @param width The width of the place.
 * @param height The height of the place.
 */
record CenteredIcon(Icon icon, int width, int height) implements Icon
{
    @Override
    public void paintIcon(Component component, Graphics g, int x, int y)
    {
        icon.paintIcon(component, g, x + (width - icon.getIconWidth()) / 2, y + (height - icon.getIconHeight()) / 2);
    }

    @Override
    public int getIconWidth()
    {
        return width;
    }

    @Override
    public int getIconHeight()
    {
        return height;
    }
}
