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
 * The sword of the panel, an option of the remake (requirement S1): the four swords of the picture of the panel of the
 * original ({@code original/unused/score.bmp}), which the game never shows, each with its level, 1 to 4.
 * 
 * <p>
 * A sword is a cell of 16 x 16 pixels of that picture, one cell for each level, side by side in the result. The colour
 * 0, the ground of the picture, is transparent. The other indexes are kept. The picture stores each component of the 12
 * bits of the original in the high four bits of a byte: it is spread to the 8 bits, as in the other pictures.
 * </p>
 */
final class SwordPicture
{
    /** Name of the files. */
    static final String NAME = "sword";
    /** Width of a cell. */
    static final int WIDTH = 16;
    /** Height of a cell. */
    static final int HEIGHT = 16;
    /** Number of levels, a cell for each. */
    static final int LEVELS = 4;
    /** The picture of the panel of the original, in the original material. */
    static final String SOURCE = "unused/score.bmp";
    /** Left of the cells in the picture. */
    private static final int LEFT = 155;
    /** Tops of the cells in the picture, by level. */
    private static final int[] TOPS =
    {
        14, 34, 55, 77
    };
    /** Mask of the high bits of a component. */
    private static final int HIGH = 0xF0F0F0;
    /** Shift of the bits of a component down to its low ones. */
    private static final int NIBBLE = 4;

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
     * @throws IOException If the picture of the panel cannot be read.
     */
    static IndexedPicture create(Path original) throws IOException
    {
        final IndexedPicture source = IndexedPicture.read(original.resolve(SOURCE));
        final int[] palette = source.getPalette();
        for (int i = 0; i < palette.length; i++)
        {
            final int high = palette[i] & HIGH;
            palette[i] = high | high >> NIBBLE;
        }
        final IndexedPicture picture = new IndexedPicture(WIDTH * LEVELS, HEIGHT, palette, 0);
        for (int level = 0; level < LEVELS; level++)
        {
            picture.copy(source, LEFT, TOPS[level], WIDTH, HEIGHT, level * WIDTH, 0);
        }
        return picture;
    }
}
