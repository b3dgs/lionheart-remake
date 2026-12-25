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
package com.b3dgs.lionheart.editor.theme;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * The palette of a paletted PNG file changed in place: the pixels stay the bytes they are, so the same colours give the
 * same file on every machine.
 */
final class PngPalette
{
    /** Bytes of the signature of a PNG file. */
    private static final int SIGNATURE = 8;
    /** Bytes of the length and of the type of a chunk. */
    private static final int HEADER = 8;
    /** Bytes of the type of a chunk, and of its check. */
    private static final int WORD = 4;
    /** Type of the chunk of the palette. */
    private static final byte[] PLTE = "PLTE".getBytes(StandardCharsets.US_ASCII);

    /**
     * Change the colours of a palette. A colour that is not changed, and that is equal to a new one, moves to a
     * colour nearby: each index keeps a colour of its own among the new ones.
     * 
     * @param png The file.
     * @param changes The new colour of each colour, {@code 0xRRGGBB}.
     * @return The file changed.
     * @throws IllegalArgumentException If the file has no palette.
     */
    static byte[] recolor(byte[] png, Map<Integer, Integer> changes)
    {
        final byte[] changed = png.clone();
        int chunk = SIGNATURE;
        while (chunk + HEADER <= png.length)
        {
            final int length = readInt(png, chunk);
            final int data = chunk + HEADER;
            if (Arrays.equals(png, chunk + WORD, data, PLTE, 0, WORD))
            {
                final Set<Integer> taken = new HashSet<>(changes.values());
                for (int i = data; i < data + length; i += ThemeColors.COMPONENTS)
                {
                    writeColor(changed, i, change(readColor(png, i), changes, taken));
                }
                final CRC32 check = new CRC32();
                check.update(changed, chunk + WORD, WORD + length);
                writeInt(changed, data + length, (int) check.getValue());
                return changed;
            }
            chunk = data + length + WORD;
        }
        throw new IllegalArgumentException("The picture has no palette");
    }

    /**
     * Change a colour.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @param changes The new colour of each colour.
     * @param taken The new colours.
     * @return The colour changed.
     */
    private static int change(int rgb, Map<Integer, Integer> changes, Set<Integer> taken)
    {
        final Integer changed = changes.get(Integer.valueOf(rgb));
        if (changed != null)
        {
            return changed.intValue();
        }
        int free = rgb;
        while (taken.contains(Integer.valueOf(free)))
        {
            free ^= Integer.lowestOneBit(~(free ^ rgb));
        }
        return free;
    }

    /**
     * Read a colour.
     * 
     * @param bytes The bytes.
     * @param at The place of its red.
     * @return The colour, {@code 0xRRGGBB}.
     */
    private static int readColor(byte[] bytes, int at)
    {
        int rgb = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            rgb = rgb << ThemeColors.BYTE | bytes[at + i] & ThemeColors.COMPONENT;
        }
        return rgb;
    }

    /**
     * Write a colour.
     * 
     * @param bytes The bytes.
     * @param at The place of its red.
     * @param rgb The colour, {@code 0xRRGGBB}.
     */
    private static void writeColor(byte[] bytes, int at, int rgb)
    {
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            bytes[at + i] = (byte) ThemeColors.component(rgb, i);
        }
    }

    /**
     * Read an integer, its highest byte first.
     * 
     * @param bytes The bytes.
     * @param at The place.
     * @return The integer.
     */
    private static int readInt(byte[] bytes, int at)
    {
        int value = 0;
        for (int i = 0; i < WORD; i++)
        {
            value = value << ThemeColors.BYTE | bytes[at + i] & ThemeColors.COMPONENT;
        }
        return value;
    }

    /**
     * Write an integer, its highest byte first.
     * 
     * @param bytes The bytes.
     * @param at The place.
     * @param value The integer.
     */
    private static void writeInt(byte[] bytes, int at, int value)
    {
        for (int i = 0; i < WORD; i++)
        {
            bytes[at + i] = (byte) (value >> (WORD - 1 - i) * ThemeColors.BYTE);
        }
    }

    /**
     * No instance.
     */
    private PngPalette()
    {
        throw new UnsupportedOperationException();
    }
}
