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
package com.b3dgs.lionheart.convert.theme;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.CRC32;

import com.b3dgs.lionheart.convert.picture.IndexedPicture;

/**
 * The keys of a picture of a layer: the colours by which the game finds the index of each pixel, and so its register
 * (the index {@code k} shows the register {@code 8 + k}). They are the colours of the palette of the picture, unless
 * two indexes that the pixels use have the same colour: the wood of the ride has the colour {@code 233} at the indexes
 * 3 and 5 (docs/reference/formats/plf.md, "Colours of the pictures of the ride"). Then each index after the first of a
 * colour takes a key of its own, the colour plus 1, 2, ... in the lowest byte, the first not in the palette, and the
 * picture is copied with these keys in place of its palette: the indexes and every other byte stay.
 */
final class LayerKeys
{
    /** Size of the signature of a PNG file. */
    private static final int SIGNATURE = 8;
    /** Size of a word of a PNG file. */
    private static final int WORD = 4;
    /** Number of components of a colour. */
    private static final int CHANNELS = 3;
    /** Mask of a byte. */
    private static final int BYTE_MASK = 0xFF;
    /** Bits of a byte. */
    private static final int BYTE = 8;
    /** Shift of the red component. */
    private static final int RED = 16;
    /** Type of the chunk of the palette. */
    private static final String PALETTE = "PLTE";

    /**
     * Get the keys of a picture: its palette, with a colour of its own for each index the pixels use after the first
     * one of its colour.
     * 
     * @param picture The picture.
     * @return The keys, one by index of the palette, equal to the palette when no index of a pixel shares a colour.
     */
    static int[] of(IndexedPicture picture)
    {
        final int[] palette = picture.getPalette();
        final boolean[] used = new boolean[palette.length];
        for (int y = 0; y < picture.getHeight(); y++)
        {
            for (int x = 0; x < picture.getWidth(); x++)
            {
                if (!picture.isTransparent(x, y))
                {
                    used[picture.get(x, y)] = true;
                }
            }
        }
        final Set<Integer> taken = new HashSet<>();
        for (final int color : palette)
        {
            taken.add(Integer.valueOf(color));
        }
        final int[] keys = palette.clone();
        final Set<Integer> seen = new HashSet<>();
        for (int i = 1; i < palette.length; i++)
        {
            if (used[i] && !seen.add(Integer.valueOf(palette[i])))
            {
                int key = palette[i];
                do
                {
                    key = key & ~BYTE_MASK | (key + 1) & BYTE_MASK;
                }
                while (taken.contains(Integer.valueOf(key)));
                taken.add(Integer.valueOf(key));
                keys[i] = key;
            }
        }
        return keys;
    }

    /**
     * Read a picture of a layer as the theme has it: the bytes of the file, with its keys in place of its palette if
     * they differ.
     * 
     * @param file The picture.
     * @return The bytes.
     * @throws IOException If the picture cannot be read.
     */
    static byte[] read(Path file) throws IOException
    {
        final byte[] bytes = Files.readAllBytes(file);
        final IndexedPicture picture = IndexedPicture.read(file);
        final int[] keys = of(picture);
        return Arrays.equals(keys, picture.getPalette()) ? bytes : replacePalette(bytes, keys);
    }

    /**
     * Replace the palette of a PNG file, every other chunk kept.
     * 
     * @param png The bytes of the file.
     * @param palette The colours, one by entry of the palette of the file at least (a decoder may give more).
     * @return The bytes of the new file.
     * @throws IOException If the file has no palette, or one larger than the colours.
     */
    static byte[] replacePalette(byte[] png, int[] palette) throws IOException
    {
        final ByteArrayOutputStream out = new ByteArrayOutputStream(png.length);
        out.write(png, 0, SIGNATURE);
        final ByteBuffer buffer = ByteBuffer.wrap(png);
        int offset = SIGNATURE;
        boolean replaced = false;
        while (offset < png.length)
        {
            final int length = buffer.getInt(offset);
            final String type = new String(png, offset + WORD, WORD, StandardCharsets.US_ASCII);
            final int size = WORD + WORD + length + WORD;
            if (PALETTE.equals(type))
            {
                final int count = length / CHANNELS;
                if (count > palette.length)
                {
                    throw new IOException("Palette of " + count + " colours, more than " + palette.length);
                }
                final byte[] chunk = new byte[WORD + length];
                System.arraycopy(png, offset + WORD, chunk, 0, WORD);
                for (int i = 0; i < count; i++)
                {
                    chunk[WORD + i * CHANNELS] = (byte) (palette[i] >> RED);
                    chunk[WORD + i * CHANNELS + 1] = (byte) (palette[i] >> BYTE);
                    chunk[WORD + i * CHANNELS + 2] = (byte) palette[i];
                }
                final CRC32 crc = new CRC32();
                crc.update(chunk);
                out.write(png, offset, WORD);
                out.write(chunk);
                out.write(ByteBuffer.allocate(WORD).putInt((int) crc.getValue()).array());
                replaced = true;
            }
            else
            {
                out.write(png, offset, size);
            }
            offset += size;
        }
        if (!replaced)
        {
            throw new IOException("No palette");
        }
        return out.toByteArray();
    }

    /**
     * Create the helper, never used.
     */
    private LayerKeys()
    {
        throw new UnsupportedOperationException();
    }
}
