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

import java.io.IOException;
import java.nio.file.Path;

/**
 * The sword of the panel, an option of the remake (requirement S1): the sword of its pickup, object 54 of world 3
 * ({@code original/objects/3_x/54.png}), as large as the pictures of the panel, without the glow around it, one cell
 * for each level.
 * 
 * <p>
 * The colours are the three of the trail of the level ({@link HeroData#getSwordColors(int)}): the lightest for the edge
 * at the left and at the top, the second for the middle, the darkest for the edge at the right and at the bottom. A
 * black outline of a pixel keeps the sword apart from the picture behind it, as the digits and the crystal have.
 * </p>
 */
final class SwordPicture
{
    /** Name of the files. */
    static final String NAME = "sword";
    /** Width of a cell: the sword and its outline. */
    static final int WIDTH = 11;
    /** Height of a cell: the sword and its outline. */
    static final int HEIGHT = 18;
    /** Number of levels, a cell for each. */
    static final int LEVELS = 4;
    /** Colours of a level. */
    static final int COLORS = 3;
    /** The picture of the pickup, in the original material. */
    static final String SOURCE = "objects/3_x/54.png";
    /** Left of the outline of the sword in the picture: in its second frame, the one with the least glow. */
    private static final int LEFT = 19;
    /** Top of the outline of the sword in the picture: a line over it. */
    private static final int TOP = -1;
    /** Index of the edge of the sword in the picture. */
    private static final int EDGE = 11;
    /** Index of the middle of the sword in the picture. */
    private static final int MIDDLE = 5;
    /** Index of the outline. */
    private static final int OUTLINE = 1;
    /** Index of the lightest colour of the first level. */
    private static final int FIRST = 2;

    /**
     * Create the helper, never used.
     */
    private SwordPicture()
    {
        super();
    }

    /**
     * Create the cells of the levels, side by side.
     * 
     * @param original The folder {@code original}.
     * @return The picture, the colour 0 transparent.
     * @throws IOException If the picture of the pickup cannot be read.
     */
    static IndexedPicture create(Path original) throws IOException
    {
        final IndexedPicture source = IndexedPicture.read(original.resolve(SOURCE));
        final int[] palette = new int[FIRST + LEVELS * COLORS];
        for (int level = 0; level < LEVELS; level++)
        {
            System.arraycopy(HeroData.getSwordColors(level + 1), 0, palette, FIRST + level * COLORS, COLORS);
        }
        final IndexedPicture picture = new IndexedPicture(WIDTH * LEVELS, HEIGHT, palette, 0);
        for (int i = 0; i < WIDTH * LEVELS * HEIGHT; i++)
        {
            final int x = i % (WIDTH * LEVELS);
            final int y = i / (WIDTH * LEVELS);
            picture.set(x, y, getColor(source, x % WIDTH, y, x / WIDTH));
        }
        return picture;
    }

    /**
     * Get the colour of a pixel of a cell.
     * 
     * @param source The picture of the pickup.
     * @param x The column in the cell.
     * @param y The line in the cell.
     * @param level The level, from 0.
     * @return The index of the colour, 0 out of the sword and of its outline.
     */
    private static int getColor(IndexedPicture source, int x, int y, int level)
    {
        final int color;
        if (isPart(source, x, y, MIDDLE))
        {
            color = FIRST + level * COLORS + 1;
        }
        else if (isPart(source, x, y, EDGE))
        {
            final boolean dark = isPart(source, x - 1, y, MIDDLE) || isPart(source, x, y - 1, MIDDLE);
            color = FIRST + level * COLORS + (dark ? 2 : 0);
        }
        else if (isSword(source, x - 1, y)
                 || isSword(source, x + 1, y)
                 || isSword(source, x, y - 1)
                 || isSword(source, x, y + 1))
        {
            color = OUTLINE;
        }
        else
        {
            color = 0;
        }
        return color;
    }

    /**
     * Tell if a pixel is one of the sword.
     * 
     * @param source The picture of the pickup.
     * @param x The column in the cell.
     * @param y The line in the cell.
     * @return {@code true} for its edge and its middle, {@code false} for the glow and out of the picture.
     */
    private static boolean isSword(IndexedPicture source, int x, int y)
    {
        return isPart(source, x, y, EDGE) || isPart(source, x, y, MIDDLE);
    }

    /**
     * Tell if a pixel is one of a part of the sword.
     * 
     * @param source The picture of the pickup.
     * @param x The column in the cell.
     * @param y The line in the cell.
     * @param index The index of the part in the picture.
     * @return {@code true} if the pixel has this index.
     */
    private static boolean isPart(IndexedPicture source, int x, int y, int index)
    {
        final int line = TOP + y;
        return line >= 0 && line < HEIGHT - 2 && source.get(LEFT + x, line) == index;
    }
}
