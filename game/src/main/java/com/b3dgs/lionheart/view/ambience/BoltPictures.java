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

/**
 * The pieces of a lightning: a piece goes down by {@value #HEIGHT} lines and aside by its lean, with an angle on its
 * way ({@link #getColumn(int, int, int)}), so pieces put end to end are one jagged line. Those of the bolt have a gleam
 * on both sides, those of a branch are thin.
 */
final class BoltPictures
{
    /** Lines of a piece. */
    static final int HEIGHT = 16;
    /** Most columns that a piece goes aside. */
    static final int LEAN = 9;
    /** Number of shapes of a piece of the same lean. */
    static final int SHAPES = 4;
    /** Width of the cell of a piece, pixels. */
    static final int CELL = 32;
    /** Width of the picture: a cell by lean. */
    static final int WIDTH = (2 * LEAN + 1) * CELL;
    /** The line of the angle of each shape. */
    private static final int[] ANGLES = {5, 9, 12, 7};
    /** The columns of the angle of each shape from the middle of its lean. */
    private static final int[] SIDES = {4, -4, 3, -2};
    /** The part of the opacity of the gleam beside the bolt. */
    private static final double GLEAM = 0.55;

    /**
     * Create the picture of the pieces: a column of cells by lean, a line of cells by shape, those of the bolt, then
     * those of a branch.
     * 
     * @param light The register of the line.
     * @param gleam The register of the gleam.
     * @return The picture.
     */
    static TilePicture create(int light, int gleam)
    {
        final byte[] registers = new byte[WIDTH * 2 * SHAPES * HEIGHT];
        final byte[] opacities = new byte[registers.length];
        for (int i = 0; i < registers.length; i++)
        {
            final int row = i / WIDTH / HEIGHT;
            final int line = i / WIDTH % HEIGHT;
            final int lean = i % WIDTH / CELL - LEAN;
            final int column = i % CELL - CELL / 2;
            final int here = getColumn(lean, row % SHAPES, line);
            final int next = getColumn(lean, row % SHAPES, line + 1);
            final int left = next > here ? here : Math.min(here, next + 1);
            final int right = next > here ? next - 1 : here;
            if (Math.clamp(column, left, right) == column)
            {
                registers[i] = (byte) light;
                opacities[i] = (byte) TilePicture.OPAQUE;
            }
            else if (row < SHAPES && Math.clamp(column, left - 1, right + 1) == column)
            {
                registers[i] = (byte) gleam;
                opacities[i] = (byte) Math.round(GLEAM * TilePicture.OPAQUE);
            }
        }
        return new TilePicture(WIDTH, 2 * SHAPES * HEIGHT, registers, opacities);
    }

    /**
     * Get the column of a piece on one of its lines.
     * 
     * @param lean The columns it goes aside, positive to the right, at most {@value #LEAN} on both sides.
     * @param shape The shape.
     * @param line The line, from 0 to {@value #HEIGHT}, the start of the next piece.
     * @return The column, from the one where the piece starts.
     */
    static int getColumn(int lean, int shape, int line)
    {
        final int angle = ANGLES[shape];
        final double side = (double) lean * angle / HEIGHT + SIDES[shape];
        final double column = line < angle ? side * line / angle
                                           : side + (lean - side) * (line - angle) / (HEIGHT - angle);
        return (int) Math.round(column);
    }

    /**
     * No instance.
     */
    private BoltPictures()
    {
        throw new UnsupportedOperationException();
    }
}
