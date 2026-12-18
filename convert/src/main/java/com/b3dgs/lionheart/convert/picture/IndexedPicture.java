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

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

import javax.imageio.ImageIO;

/**
 * A picture of palette indexes: the pixels as indexes of a palette, one of them transparent. It reads the PNG files of
 * {@code original/} without changing an index, and writes a PNG of 8 bits with its palette and its transparent index,
 * always the same bytes for the same picture (a fixed compression level, no date, no other chunk).
 */
public final class IndexedPicture
{
    /** Signature of a PNG file. */
    private static final byte[] SIGNATURE =
    {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };
    /** Compression level of the pictures written. */
    private static final int LEVEL = 9;
    /** Bits of a byte. */
    private static final int BYTE = 8;
    /** Size of a word. */
    private static final int WORD = 4;
    /** Mask of a byte. */
    private static final int MASK = 0xFF;
    /** Type of colour of a PNG with a palette. */
    private static final int PALETTED = 3;
    /** Mask of the colour part of an RGB value. */
    private static final int RGB = 0xFFFFFF;
    /** Shift of the red component. */
    private static final int RED = 16;
    /** Number of components of a colour. */
    private static final int CHANNELS = 3;
    /** Size of the buffer of the compression. */
    private static final int BUFFER = 8192;

    /** Width in pixels. */
    private final int width;
    /** Height in pixels. */
    private final int height;
    /** The indexes, row by row. */
    private final int[] pixels;
    /** The palette, one RGB value by index. */
    private final int[] palette;
    /** The transparent index, or -1. */
    private final int transparent;

    /**
     * Create a picture filled with its transparent index, or 0 when it has none.
     * 
     * @param width The width in pixels.
     * @param height The height in pixels.
     * @param palette The palette, one RGB value by index (copied).
     * @param transparent The transparent index, or -1.
     */
    public IndexedPicture(int width, int height, int[] palette, int transparent)
    {
        super();

        this.width = width;
        this.height = height;
        this.palette = palette.clone();
        this.transparent = transparent;
        pixels = new int[width * height];
        Arrays.fill(pixels, Math.max(0, transparent));
    }

    /**
     * Read a PNG file with a palette.
     * 
     * @param file The file.
     * @return The picture, its indexes and its palette as they are in the file.
     * @throws IOException If the file cannot be read or has no palette.
     */
    public static IndexedPicture read(Path file) throws IOException
    {
        final BufferedImage image = ImageIO.read(file.toFile());
        if (image == null || !(image.getColorModel() instanceof final IndexColorModel model))
        {
            throw new IOException("Not a picture with a palette: " + file);
        }
        final int[] palette = new int[model.getMapSize()];
        for (int i = 0; i < palette.length; i++)
        {
            palette[i] = model.getRGB(i) & RGB;
        }
        final IndexedPicture picture = new IndexedPicture(image.getWidth(),
                                                          image.getHeight(),
                                                          palette,
                                                          model.getTransparentPixel());
        for (int y = 0; y < picture.height; y++)
        {
            for (int x = 0; x < picture.width; x++)
            {
                picture.pixels[y * picture.width + x] = image.getRaster().getSample(x, y, 0);
            }
        }
        return picture;
    }

    /**
     * Get the width.
     * 
     * @return The width in pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height in pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the palette.
     * 
     * @return The palette, one RGB value by index (a copy).
     */
    public int[] getPalette()
    {
        return palette.clone();
    }

    /**
     * Get the transparent index.
     * 
     * @return The index, or -1 when none is transparent.
     */
    public int getTransparent()
    {
        return transparent;
    }

    /**
     * Get an index.
     * 
     * @param x The column.
     * @param y The row.
     * @return The index of the palette at this place.
     */
    public int get(int x, int y)
    {
        return pixels[y * width + x];
    }

    /**
     * Set an index.
     * 
     * @param x The column.
     * @param y The row.
     * @param index The index of the palette.
     */
    public void set(int x, int y, int index)
    {
        pixels[y * width + x] = index;
    }

    /**
     * Check if a pixel is transparent.
     * 
     * @param x The column.
     * @param y The row.
     * @return {@code true} if it has the transparent index.
     */
    public boolean isTransparent(int x, int y)
    {
        return get(x, y) == transparent;
    }

    /**
     * Get the box of the pixels that are not transparent.
     * 
     * @return The box, or {@code null} if all are transparent.
     */
    public Bounds bounds()
    {
        int minX = width;
        int maxX = -1;
        int minY = height;
        int maxY = -1;
        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                if (!isTransparent(x, y))
                {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0)
        {
            return null;
        }
        return new Bounds(minX, maxX, minY, maxY);
    }

    /**
     * Copy a part of a picture of the same palette into this one, transparent pixels included.
     * 
     * @param source The source picture.
     * @param sx The column of the part in the source.
     * @param sy The row of the part in the source.
     * @param w The width of the part.
     * @param h The height of the part.
     * @param dx The column of its place here.
     * @param dy The row of its place here.
     */
    public void copy(IndexedPicture source, int sx, int sy, int w, int h, int dx, int dy)
    {
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                set(dx + x, dy + y, source.get(sx + x, sy + y));
            }
        }
    }

    /**
     * Write the picture as a PNG file.
     * 
     * @return The bytes of the file.
     * @throws IOException If the compression fails.
     */
    public byte[] toPng() throws IOException
    {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(SIGNATURE);
        final ByteArrayOutputStream header = new ByteArrayOutputStream();
        writeInt(header, width);
        writeInt(header, height);
        header.write(BYTE);
        header.write(PALETTED);
        header.write(0);
        header.write(0);
        header.write(0);
        writeChunk(out, "IHDR", header.toByteArray());

        final byte[] colors = new byte[palette.length * CHANNELS];
        for (int i = 0; i < palette.length; i++)
        {
            colors[i * CHANNELS] = (byte) (palette[i] >> RED);
            colors[i * CHANNELS + 1] = (byte) (palette[i] >> BYTE);
            colors[i * CHANNELS + 2] = (byte) palette[i];
        }
        writeChunk(out, "PLTE", colors);
        if (transparent >= 0)
        {
            final byte[] alpha = new byte[transparent + 1];
            Arrays.fill(alpha, (byte) MASK);
            alpha[transparent] = 0;
            writeChunk(out, "tRNS", alpha);
        }
        writeChunk(out, "IDAT", compress());
        writeChunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    /**
     * Compress the rows, each preceded by the filter 0.
     * 
     * @return The data of the compressed stream.
     * @throws IOException If the compression fails.
     */
    private byte[] compress() throws IOException
    {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final Deflater deflater = new Deflater(LEVEL);
        try (DeflaterOutputStream stream = new DeflaterOutputStream(bytes, deflater, BUFFER))
        {
            final byte[] row = new byte[width + 1];
            for (int y = 0; y < height; y++)
            {
                for (int x = 0; x < width; x++)
                {
                    row[x + 1] = (byte) pixels[y * width + x];
                }
                stream.write(row);
            }
        }
        finally
        {
            deflater.end();
        }
        return bytes.toByteArray();
    }

    /**
     * Write a chunk.
     * 
     * @param out The output.
     * @param type The type of four letters.
     * @param data The data.
     * @throws IOException If the output fails.
     */
    private static void writeChunk(ByteArrayOutputStream out, String type, byte[] data) throws IOException
    {
        writeInt(out, data.length);
        final byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        out.write(name);
        out.write(data);
        final CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        writeInt(out, (int) crc.getValue());
    }

    /**
     * Write an integer of four bytes, the most significant first.
     * 
     * @param out The output.
     * @param value The value.
     */
    private static void writeInt(ByteArrayOutputStream out, int value)
    {
        for (int i = WORD - 1; i >= 0; i--)
        {
            out.write(value >> i * BYTE & MASK);
        }
    }

    /**
     * The box of the pixels that are not transparent.
     * 
     * @param minX The first column.
     * @param maxX The last column.
     * @param minY The first row.
     * @param maxY The last row.
     */
    public record Bounds(int minX, int maxX, int minY, int maxY)
    {
    }
}
