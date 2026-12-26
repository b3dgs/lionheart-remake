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

import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The pictures of the leaves that fall, drawn as the foliage of the tiles of the swamp: the same size, the side turned
 * to the sky in the light, a dark rib, a black stem and a dark edge below. A row by shape; in a row the pictures by
 * tilt, from a leaf lifted at the right to one lifted at the left, thin and flat between them.
 */
final class LeafPictures
{
    /** Number of pictures of a shape. */
    static final int COUNT = 9;
    /** The side of a picture, pixels, odd. */
    static final int SIZE = 11;
    /** Number of shapes. */
    static final int SHAPE_COUNT = 3;
    /** The small shape, the only one behind the tiles. */
    static final int SMALL = SHAPE_COUNT - 1;
    /** The picture of a flat leaf. */
    static final int FLAT = COUNT / 2;
    /** Number of pictures drawn, the others being their mirrors. */
    private static final int DRAWN = FLAT + 1;
    /** Number of tones of the drawings. */
    private static final int TONES = 6;
    /** A transparent pixel. */
    private static final char NONE = '.';
    /**
     * The drawings by shape, by line: five pictures side by side, from the flat leaf to the most tilted one. A digit is
     * a tone, from 1, the stem and the edge, to {@value #TONES}, the gleam.
     */
    private static final String[] SHAPES =
    {
        // A broad leaf of the bushes
        """
        ........... ........... ........... ........... ..1........
        ........... ........... ........... 1.......... ...15......
        ........... ........... 11......... .155....... ...3554....
        ........... 11......... .145554.... ..35554.... ..435654...
        ...45554... .1455554... ..4356554.. ..435654... ..4435554..
        11433333441 ..432344454 ..24435554. ..4435554.. ..4443555..
        ...22122... ...24433441 ...24443441 ...4443554. ..24443554.
        ........... .....22112. ....2244431 ...2444354. ...2444354.
        ........... ........... ......22111 ....244434. ....244434.
        ........... ........... ........... ......22241 .....22241.
        ........... ........... ........... .........11 .......21..
        """,
        // A leaflet of a palm
        """
        ........... ........... ........... ........... ...1.......
        ........... ........... ........... ..1........ ...145.....
        ........... ........... .11........ ..145...... ...2355....
        ........... 11......... ..145...... ..2355..... ....2355...
        ...45554... .1455...... ..23555.... ...23555... ....23555..
        .1443334441 ..234555... ....23555.. ....2355... .....2355..
        1.........1 ....234454. ......2354. .....2355.. .....2355..
        ........... .......2341 .......2341 ......2354. ......2354.
        ........... ........... .........11 .......244. ......2344.
        ........... ........... ........... ........11. .......244.
        ........... ........... ........... ........... ........1..
        """,
        // A small leaf
        """
        ........... ........... ........... ........... ...........
        ........... ........... ........... ........... ...........
        ........... ........... ........... ...1....... ....1......
        ........... ..1........ ...1....... ...454..... ....454....
        ....554.... ...4554.... ...4554.... ...43554... ...43554...
        ..1434554.. ...2434551. ...234554.. ...24355... ...44355...
        ....2221... .....2211.. ....24345.. ....24354.. ...24435...
        ........... ........... ......221.. .....2241.. ....2244...
        ........... ........... ........... .......1... ......1....
        ........... ........... ........... ........... ...........
        ........... ........... ........... ........... ...........
        """
    };

    /**
     * Create the pictures of all the shapes.
     * 
     * @param theme The ambience of the theme: the registers of the tones.
     * @return The pictures, a cell of {@value #SIZE} pixels by shape and by tilt.
     */
    static TilePicture create(ThemeAmbience theme)
    {
        final int width = SIZE * COUNT;
        final byte[] registers = new byte[width * SIZE * SHAPE_COUNT];
        for (int i = 0; i < registers.length; i++)
        {
            final int line = i / width;
            final int column = i % width;
            final int tone = getTone(line / SIZE, column / SIZE, column % SIZE, line % SIZE);
            registers[i] = (byte) (tone == 0 ? 0 : theme.getRegister(tone - 1, TONES));
        }
        return TilePicture.opaque(width, SIZE * SHAPE_COUNT, registers);
    }

    /**
     * Get the tone of a pixel.
     * 
     * @param shape The shape.
     * @param picture The picture.
     * @param column The column in the picture.
     * @param line The line in the picture.
     * @return The tone, 0 for a transparent pixel.
     */
    private static int getTone(int shape, int picture, int column, int line)
    {
        final int tilt = Math.abs(picture - FLAT);
        final int drawn = picture < FLAT ? SIZE - 1 - column : column;
        final char pixel = SHAPES[shape].charAt((line * DRAWN + tilt) * (SIZE + 1) + drawn);
        return pixel == NONE ? 0 : pixel - '0';
    }

    /**
     * No instance.
     */
    private LeafPictures()
    {
        throw new UnsupportedOperationException();
    }
}
