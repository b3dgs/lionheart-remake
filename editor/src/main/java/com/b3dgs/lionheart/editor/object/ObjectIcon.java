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
package com.b3dgs.lionheart.editor.object;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import javax.swing.Icon;

/**
 * The icon of an object: its picture in the middle of a square, its pixels kept sharp; the icon of its group without
 * picture.
 */
final class ObjectIcon implements Icon
{
    /** The largest scale of a picture. */
    private static final int LARGEST = 3;

    /** The picture, {@code null} for none. */
    private final BufferedImage image;
    /** The icon without picture. */
    private final Icon other;
    /** The side of the square. */
    private final int size;

    /**
     * Create the icon.
     * 
     * @param object The object.
     * @param size The side of the square.
     */
    ObjectIcon(StageObject object, int size)
    {
        super();
        image = object.picture() == null ? null : object.picture().image();
        other = object.kind().text().group().getIcon();
        this.size = size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y)
    {
        if (image == null)
        {
            other.paintIcon(component,
                            graphics,
                            x + (size - other.getIconWidth()) / 2,
                            y + (size - other.getIconHeight()) / 2);
        }
        else
        {
            final double fitting = (double) size / Math.max(image.getWidth(), image.getHeight());
            final double scale = fitting >= 1.0 ? Math.min(LARGEST, Math.floor(fitting)) : fitting;
            final int width = Math.max(1, (int) (image.getWidth() * scale));
            final int height = Math.max(1, (int) (image.getHeight() * scale));
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                               scale < 1.0 ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                                           : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(image, x + (size - width) / 2, y + (size - height) / 2, width, height, null);
            g.dispose();
        }
    }

    @Override
    public int getIconWidth()
    {
        return size;
    }

    @Override
    public int getIconHeight()
    {
        return getIconWidth();
    }
}
