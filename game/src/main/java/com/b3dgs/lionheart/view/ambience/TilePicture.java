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

import java.util.Arrays;

/**
 * A picture of the ambience in the colours of the tiles (docs/remake/themes.md, "Colours of the ambience"): each pixel
 * has a register of the palette of the tiles, never a colour, and an opacity. It is drawn by {@link TilePictures}.
 */
final class TilePicture
{
    /** Opaque. */
    static final int OPAQUE = 0xFF;
    /** Shift of the opacity of a pixel. */
    private static final int ALPHA = 24;
    /** White, without its opacity: the line palette replaces it. */
    private static final int WHITE = 0xFFFFFF;

    /** The width, pixels. */
    private final int width;
    /** The height, pixels. */
    private final int height;
    /** The register of each pixel, 0 for a transparent one. */
    private final byte[] registers;
    /** The opacity of each pixel, from 0 to 255 in a byte. */
    private final byte[] opacities;

    /**
     * Create a picture.
     * 
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param registers The register of each pixel by line, 0 for a transparent one, not copied.
     * @param opacities The opacity of each pixel, from 0 to 255 in a byte, not copied.
     */
    TilePicture(int width, int height, byte[] registers, byte[] opacities)
    {
        super();

        this.width = width;
        this.height = height;
        this.registers = registers;
        this.opacities = opacities;
    }

    /**
     * Create a picture drawn as the tiles are, each pixel opaque or transparent: a leaf, a drop, a splash.
     * 
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param registers The register of each pixel by line, 0 for a transparent one, not copied.
     * @return The picture.
     */
    static TilePicture opaque(int width, int height, byte[] registers)
    {
        final byte[] opacities = new byte[registers.length];
        Arrays.fill(opacities, (byte) OPAQUE);
        return new TilePicture(width, height, registers, opacities);
    }

    /**
     * Create a picture of one register whose pixels are more or less thick: a fog, a cloud of dust.
     * 
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param register The register.
     * @param opacities The opacity of each pixel by line, from 0 to 255 in a byte, not copied.
     * @return The picture.
     */
    static TilePicture shaded(int width, int height, int register, byte[] opacities)
    {
        final byte[] registers = new byte[opacities.length];
        Arrays.fill(registers, (byte) register);
        return new TilePicture(width, height, registers, opacities);
    }

    /**
     * Create a picture of a row of pixels, one by register, to be stretched: a line of wind, a grain.
     * 
     * @param registers The registers.
     * @return The picture, a pixel by register.
     */
    static TilePicture dots(int... registers)
    {
        final byte[] pixels = new byte[registers.length];
        for (int i = 0; i < pixels.length; i++)
        {
            pixels[i] = (byte) registers[i];
        }
        return opaque(pixels.length, 1, pixels);
    }

    /**
     * Get the width.
     * 
     * @return The width, pixels.
     */
    int getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, pixels.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get the registers.
     * 
     * @return The register of each pixel by line, 0 for a transparent one, not to be changed.
     */
    byte[] getRegisters()
    {
        return registers;
    }

    /**
     * Get the pixels of the texture: what the line palette leaves of them is their opacity.
     * 
     * @return The pixels, ARGB.
     */
    int[] createPixels()
    {
        final int[] pixels = new int[registers.length];
        for (int i = 0; i < pixels.length; i++)
        {
            pixels[i] = registers[i] == 0 ? 0 : (opacities[i] & OPAQUE) << ALPHA | WHITE;
        }
        return pixels;
    }
}
