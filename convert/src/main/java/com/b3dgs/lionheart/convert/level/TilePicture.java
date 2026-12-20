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

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

import javax.imageio.ImageIO;

/**
 * The picture of the tiles of a tileset with its variants ({@link Tilesets#getVariantTiles()}): the picture of the
 * original, then rows of the copies of the tiles of the variants, in their order, so that the variant {@code n} is the
 * cell {@code cells + n} of the picture.
 * 
 * <p>
 * The colour registers of the pixels are the indexes of the palette, which the copper effects of the game read: the
 * picture is written again with the chunks of the original (its palette and transparency as they are), only its
 * header and its data change. A PNG writer of the platform would sort the palette.
 * </p>
 */
final class TilePicture
{
    /** Signature of a PNG file. */
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    /** Bytes of the length and the type of a chunk. */
    private static final int CHUNK_HEAD = 8;
    /** Bytes of the check of a chunk. */
    private static final int CHUNK_CHECK = 4;
    /** Bytes of the data of the header. */
    private static final int HEADER_BYTES = 13;
    /** Depth of the pixels of the original: one byte. */
    private static final int DEPTH = 8;
    /** Colour type of a palette. */
    private static final int PALETTE = 3;
    /** Offset of the depth in the header. */
    private static final int AT_DEPTH = 8;
    /** Offset of the colour type in the header. */
    private static final int AT_TYPE = 9;
    /** Size of the buffer of the compression. */
    private static final int BUFFER = 8192;
    /** Type of the chunk of the data. */
    private static final String DATA = "IDAT";
    /** Type of the chunk of the end. */
    private static final String END = "IEND";

    /**
     * Get the picture of a tileset with its variants.
     * 
     * @param picture The bytes of the picture of the original, a PNG of a palette of 8 bits.
     * @param variants The tiles copied by the variants, in their order.
     * @param columns The columns of the picture, in tiles.
     * @param size The size of a tile, in pixels.
     * @return The bytes of the picture: the same bytes without variant, else a PNG with the rows of the copies.
     * @throws IOException If the picture cannot be read or is not a PNG of a palette of 8 bits.
     */
    static byte[] withVariants(byte[] picture, List<Integer> variants, int columns, int size) throws IOException
    {
        if (variants.isEmpty())
        {
            return picture.clone();
        }
        final BufferedImage image = ImageIO.read(new ByteArrayInputStream(picture));
        final int width = image.getWidth();
        final int rows = image.getHeight() / size;
        final int height = (rows + (variants.size() + columns - 1) / columns) * size;
        final byte[] pixels = new byte[width * height];
        final Raster source = image.getRaster();
        for (int y = 0; y < image.getHeight(); y++)
        {
            copyLine(source, 0, y, width, pixels, y * width);
        }
        final int cells = columns * rows;
        for (int i = 0; i < variants.size(); i++)
        {
            final int tile = variants.get(i).intValue();
            final int to = cells + i;
            for (int y = 0; y < size; y++)
            {
                copyLine(source,
                         tile % columns * size,
                         tile / columns * size + y,
                         size,
                         pixels,
                         (to / columns * size + y) * width + to % columns * size);
            }
        }
        return write(picture, width, height, pixels);
    }

    /**
     * Copy a line of pixels.
     * 
     * @param source The pixels of the original.
     * @param x The first column.
     * @param y The line.
     * @param count The pixels.
     * @param pixels The pixels of the new picture.
     * @param at The index of the first one.
     */
    private static void copyLine(Raster source, int x, int y, int count, byte[] pixels, int at)
    {
        for (int i = 0; i < count; i++)
        {
            pixels[at + i] = (byte) source.getSample(x + i, y, 0);
        }
    }

    /**
     * Write the new picture with the chunks of the original in their order but its header, its data (in place of the
     * first chunk of data) and its end.
     * 
     * @param picture The original.
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param pixels The indexes of the palette, line by line.
     * @return The bytes of the PNG.
     * @throws IOException If the original is not a PNG of a palette of 8 bits.
     */
    private static byte[] write(byte[] picture, int width, int height, byte[] pixels) throws IOException
    {
        final ByteBuffer input = ByteBuffer.wrap(picture);
        for (final byte expected : SIGNATURE)
        {
            if (input.get() != expected)
            {
                throw new IOException("Not a PNG");
            }
        }
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(SIGNATURE);
        boolean written = false;
        while (input.remaining() >= CHUNK_HEAD + CHUNK_CHECK)
        {
            final int length = input.getInt();
            final byte[] type = new byte[CHUNK_CHECK];
            input.get(type);
            final byte[] data = new byte[length];
            input.get(data);
            input.getInt();
            final String name = new String(type, StandardCharsets.US_ASCII);
            if ("IHDR".equals(name))
            {
                chunk(output, name, header(data, width, height));
            }
            else if (DATA.equals(name))
            {
                if (!written)
                {
                    chunk(output, DATA, compress(width, height, pixels));
                    written = true;
                }
            }
            else if (!END.equals(name))
            {
                chunk(output, name, data);
            }
        }
        chunk(output, END, new byte[0]);
        return output.toByteArray();
    }

    /**
     * Change the size of the header of the original.
     * 
     * @param data The data of the header.
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @return The data of the new header.
     * @throws IOException If the original is not a PNG of a palette of 8 bits.
     */
    private static byte[] header(byte[] data, int width, int height) throws IOException
    {
        if (data.length != HEADER_BYTES || data[AT_DEPTH] != DEPTH || data[AT_TYPE] != PALETTE)
        {
            throw new IOException("Not a PNG of a palette of 8 bits");
        }
        final byte[] header = data.clone();
        ByteBuffer.wrap(header).putInt(width).putInt(height);
        return header;
    }

    /**
     * Compress the lines, each after the filter 0 (none).
     * 
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param pixels The indexes of the palette, line by line.
     * @return The compressed data.
     */
    private static byte[] compress(int width, int height, byte[] pixels)
    {
        final byte[] lines = new byte[(width + 1) * height];
        for (int y = 0; y < height; y++)
        {
            System.arraycopy(pixels, y * width, lines, y * (width + 1) + 1, width);
        }
        final Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try
        {
            deflater.setInput(lines);
            deflater.finish();
            final ByteArrayOutputStream output = new ByteArrayOutputStream();
            final byte[] buffer = new byte[BUFFER];
            while (!deflater.finished())
            {
                output.write(buffer, 0, deflater.deflate(buffer));
            }
            return output.toByteArray();
        }
        finally
        {
            deflater.end();
        }
    }

    /**
     * Write a chunk: its length, type, data and check.
     * 
     * @param output The output.
     * @param name The type.
     * @param data The data.
     */
    private static void chunk(ByteArrayOutputStream output, String name, byte[] data)
    {
        final byte[] type = name.getBytes(StandardCharsets.US_ASCII);
        final CRC32 check = new CRC32();
        check.update(type);
        check.update(data);
        output.writeBytes(ByteBuffer.allocate(CHUNK_CHECK).putInt(data.length).array());
        output.writeBytes(type);
        output.writeBytes(data);
        output.writeBytes(ByteBuffer.allocate(CHUNK_CHECK).putInt((int) check.getValue()).array());
    }

    /**
     * No instance.
     */
    private TilePicture()
    {
        throw new UnsupportedOperationException();
    }
}
