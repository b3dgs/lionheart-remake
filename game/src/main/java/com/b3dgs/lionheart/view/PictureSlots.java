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
package com.b3dgs.lionheart.view;

/**
 * The slots of the pixels of a picture, read from the registers or the colours it was drawn with.
 */
final class PictureSlots
{
    /**
     * Get the slots of the pixels of the tiles: the register of the palette the tileset was drawn with, the lowest of
     * the equal ones; 0 for a colour of no register. A pixel of the register 0 is made transparent: the playfields and
     * the sky behind it are seen (camera-display.md, "Layers, from front to back").
     * 
     * @param pixels The pixels of the tileset, ARGB, changed.
     * @param registers The registers the tileset was drawn with.
     * @return The slots, by row.
     */
    static byte[] slotsOfRegisters(int[] pixels, int[] registers)
    {
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final int rgb = pixels[i] & StagePicture.RGB;
            final int register = pixels[i] >>> StagePicture.ALPHA == 0 ? -1 : lowest(registers, rgb);
            if (register == 0)
            {
                pixels[i] = 0;
            }
            slots[i] = (byte) Math.max(0, register);
        }
        return slots;
    }

    /**
     * Get the lowest register of a colour.
     * 
     * @param registers The registers.
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The register, -1 if none.
     */
    static int lowest(int[] registers, int rgb)
    {
        int found = -1;
        for (int register = registers.length - 1; register >= 0; register--)
        {
            if (registers[register] == rgb)
            {
                found = register;
            }
        }
        return found;
    }

    /**
     * Get the slots of the pixels of a picture by its colours: the colour {@code k} of the list is the slot
     * {@code k + 1}. Any other pixel is of the index 0 of the picture, made transparent: the playfields and the sky
     * behind it are seen.
     * 
     * @param pixels The pixels of the picture, ARGB, changed.
     * @param colors The colours of the slots 1 and up, {@code 0xRRGGBB}.
     * @return The slots, by row.
     */
    static byte[] slotsOfColors(int[] pixels, int[] colors)
    {
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            final int slot;
            if (pixels[i] >>> StagePicture.ALPHA != 0)
            {
                slot = slotOf(colors, pixels[i] & StagePicture.RGB);
            }
            else
            {
                slot = 0;
            }
            if (slot == 0)
            {
                pixels[i] = 0;
            }
            slots[i] = (byte) slot;
        }
        return slots;
    }

    /**
     * Get the slot of a colour: its first index in the colours plus one.
     * 
     * @param colors The colours, {@code 0xRRGGBB}.
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The slot, 0 when the colour is not in the colours.
     */
    private static int slotOf(int[] colors, int rgb)
    {
        for (int i = 0; i < colors.length; i++)
        {
            if (colors[i] == rgb)
            {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * Not instantiable.
     */
    private PictureSlots()
    {
        throw new IllegalStateException();
    }
}
