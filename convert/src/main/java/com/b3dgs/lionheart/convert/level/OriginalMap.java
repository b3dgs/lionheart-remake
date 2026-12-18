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
package com.b3dgs.lionheart.convert.level;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A map of the original, {@code .MAP} or {@code .HMA} (docs/reference/formats/map.md): all the tiles as big endian
 * words, then all the grounds as bytes, row by row from the top.
 * 
 * @param width The width in tiles.
 * @param height The height in tiles.
 * @param tiles The tile numbers (bits 0 to 10 of the word), row by row from the top.
 * @param flags The flags (bits 11 to 15 of the word, moved to bits 0 to 4), rope, climbing, damaging, deadly,
 *            destructible, in the order of the cells of {@code tiles}.
 * @param grounds The ground bytes, in the order of the cells of {@code tiles}.
 */
public record OriginalMap(int width, int height, int[] tiles, int[] flags, int[] grounds)
{
    /** Bits of the tile number in a word. */
    private static final int TILE_MASK = 0x7FF;
    /** Position of the flags in a word. */
    private static final int FLAGS_SHIFT = 11;
    /** Bytes of a cell: a word and a byte. */
    private static final int CELL_BYTES = 3;
    /** Bytes of a word. */
    private static final int WORD_BYTES = 2;
    /** Mask of an unsigned byte. */
    private static final int BYTE_MASK = 0xFF;

    /**
     * Read a map.
     * 
     * @param file The file of the map.
     * @param width The width in tiles, from {@code stages.tsv}.
     * @param height The height in tiles.
     * @return The map.
     * @throws IOException If the file cannot be read, or has not the size of its header.
     */
    public static OriginalMap read(Path file, int width, int height) throws IOException
    {
        final byte[] bytes = Files.readAllBytes(file);
        final int count = width * height;
        if (bytes.length != count * CELL_BYTES)
        {
            throw new IOException(file + ": " + bytes.length + " bytes, expected " + count * CELL_BYTES);
        }
        final ByteBuffer buffer = ByteBuffer.wrap(bytes);
        final int[] tiles = new int[count];
        final int[] flags = new int[count];
        final int[] grounds = new int[count];
        for (int i = 0; i < count; i++)
        {
            final int word = buffer.getShort(i * WORD_BYTES) & 0xFFFF;
            tiles[i] = word & TILE_MASK;
            flags[i] = word >>> FLAGS_SHIFT;
            grounds[i] = bytes[count * WORD_BYTES + i] & BYTE_MASK;
        }
        return new OriginalMap(width, height, tiles, flags, grounds);
    }

    /**
     * Get the index of a cell.
     * 
     * @param tx The column.
     * @param ty The row from the top.
     * @return The index in the arrays.
     */
    public int index(int tx, int ty)
    {
        return ty * width + tx;
    }

    /**
     * Check if another map has the same cells.
     * 
     * @param other The other map.
     * @return {@code true} if the size, the tiles, the flags and the grounds are the same.
     */
    public boolean sameCells(OriginalMap other)
    {
        return width == other.width && height == other.height && sameArrays(other);
    }

    /**
     * Check if another map has the same arrays.
     * 
     * @param other The other map.
     * @return {@code true} if they are the same.
     */
    private boolean sameArrays(OriginalMap other)
    {
        return java.util.Arrays.equals(tiles, other.tiles) && java.util.Arrays.equals(flags, other.flags)
               && java.util.Arrays.equals(grounds, other.grounds);
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof OriginalMap other && sameCells(other);
    }

    @Override
    public int hashCode()
    {
        return 31 * (31 * width + height) + java.util.Arrays.hashCode(tiles);
    }

    @Override
    public String toString()
    {
        return "OriginalMap[" + width + "x" + height + "]";
    }
}
