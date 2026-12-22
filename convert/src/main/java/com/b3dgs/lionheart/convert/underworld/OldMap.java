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
package com.b3dgs.lionheart.convert.underworld;

import java.io.IOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * A map of the old remake, a file {@code .lvl} (docs/remake/underworld.md, "Format of a .lvl"): big endian, the size of
 * a tile and of the map, one block of tiles, each its place in the sheet and its cell, y from the bottom.
 * 
 * @param width The width in tiles.
 * @param height The height in tiles.
 * @param tiles The tiles, row by row from the bottom: the place in the sheet plus 1, {@value #EMPTY} for a cell without
 *            tile, as the first tile of the sheet is a real one.
 */
record OldMap(int width, int height, int[] tiles)
{
    /** A cell without tile. */
    static final int EMPTY = 0;
    /** Pixels of a tile. */
    static final int TILE = 16;
    /** Offset of the coordinates of a cell, one signed byte each. */
    private static final int OFFSET = 128;
    /** Mask of an unsigned word. */
    private static final int WORD = 0xFFFF;

    /**
     * Read a map.
     * 
     * @param file The file.
     * @return The map.
     * @throws IOException If the file cannot be read or is not such a map.
     */
    static OldMap read(Path file) throws IOException
    {
        try
        {
            return read(ByteBuffer.wrap(Files.readAllBytes(file)));
        }
        catch (final BufferUnderflowException | IllegalArgumentException | IndexOutOfBoundsException exception)
        {
            throw new IOException(file + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Read a map.
     * 
     * @param buffer The bytes of the file.
     * @return The map.
     * @throws IllegalArgumentException If it is not a map of one block of tiles of 16 pixels.
     */
    private static OldMap read(ByteBuffer buffer)
    {
        check(buffer.getShort() == TILE && buffer.getShort() == TILE, "Not tiles of 16 pixels");
        final int width = buffer.getInt();
        final int height = buffer.getInt();
        check(buffer.getShort() == 1 && buffer.getShort() == 1, "Not one block of tiles");
        final int count = buffer.getShort() & WORD;
        check(width > 0 && width <= 2 * OFFSET && height > 0 && height <= 2 * OFFSET, "Not a size of one block");
        final int[] tiles = new int[width * height];
        for (int i = 0; i < count; i++)
        {
            final int tile = buffer.getShort() & WORD;
            final int tx = buffer.get() + OFFSET;
            final int ty = buffer.get() + OFFSET;
            check(tx < width && ty < height, "A tile out of the map");
            tiles[ty * width + tx] = tile + 1;
        }
        check(buffer.getInt() == 0 && !buffer.hasRemaining(), "Bytes after the tiles");
        return new OldMap(width, height, tiles);
    }

    /**
     * Refuse a file.
     * 
     * @param valid {@code true} if it is as expected.
     * @param message The refusal.
     * @throws IllegalArgumentException If it is not as expected.
     */
    private static void check(boolean valid, String message)
    {
        if (!valid)
        {
            throw new IllegalArgumentException(message);
        }
    }

    /**
     * Get a tile.
     * 
     * @param tx The column.
     * @param ty The row from the bottom.
     * @return The tile, {@value #EMPTY} for none or out of the map.
     */
    int get(int tx, int ty)
    {
        final boolean inside = tx >= 0 && tx < width && ty >= 0 && ty < height;
        return inside ? tiles[ty * width + tx] : EMPTY;
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof OldMap(int otherWidth, int otherHeight, int[] otherTiles)
               && width == otherWidth
               && height == otherHeight
               && Arrays.equals(tiles, otherTiles);
    }

    @Override
    public int hashCode()
    {
        return Arrays.hashCode(tiles);
    }

    @Override
    public String toString()
    {
        return "OldMap[" + width + "x" + height + "]";
    }
}
