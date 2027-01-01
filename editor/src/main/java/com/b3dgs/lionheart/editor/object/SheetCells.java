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

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * The cells of a sheet.
 * 
 * @param image The image of the sheet.
 * @param width The width of a cell, pixels.
 * @param height The height of a cell, pixels.
 * @param columns The number of cells in a row.
 */
record SheetCells(BufferedImage image, int width, int height, int columns)
{
    /** Shift of the alpha of a pixel. */
    private static final int ALPHA = 24;

    /**
     * Get the fullest cell, the first one among equals.
     * 
     * @param cells The cells compared.
     * @return The cell with the most pixels, -1 if they are all empty.
     */
    int getFullest(List<Integer> cells)
    {
        int best = -1;
        int most = 0;
        for (final Integer cell : cells)
        {
            final int count = getBounds(cell.intValue()).pixels();
            if (count > most)
            {
                most = count;
                best = cell.intValue();
            }
        }
        return best;
    }

    /**
     * Get the pixels of a cell.
     * 
     * @param cell The cell.
     * @return Their number and the rectangle that holds them, in the image.
     */
    Bounds getBounds(int cell)
    {
        final int left = cell % columns * width;
        final int top = cell / columns * height;
        final Rectangle bounds = new Rectangle(-1, -1);
        int pixels = 0;
        for (int y = top; y < Math.min(top + height, image.getHeight()); y++)
        {
            for (int x = left; x < Math.min(left + width, image.getWidth()); x++)
            {
                if (image.getRGB(x, y) >>> ALPHA != 0)
                {
                    pixels++;
                    bounds.add(new Rectangle(x, y, 1, 1));
                }
            }
        }
        return new Bounds(pixels, bounds);
    }

    /**
     * Cut a cell.
     * 
     * @param cell The cell, not empty.
     * @return Its pixels, without the empty space around.
     */
    BufferedImage cut(int cell)
    {
        final Rectangle bounds = getBounds(cell).area();
        final BufferedImage cut = new BufferedImage(bounds.width, bounds.height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = cut.createGraphics();
        graphics.drawImage(image, -bounds.x, -bounds.y, null);
        graphics.dispose();
        return cut;
    }

    /**
     * The pixels of a cell.
     * 
     * @param pixels Their number.
     * @param area The rectangle that holds them.
     */
    private record Bounds(int pixels, Rectangle area)
    {
        // Data only.
    }
}
