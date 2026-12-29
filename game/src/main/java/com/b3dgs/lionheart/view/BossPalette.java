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

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.theme.ThemePulse;
import com.b3dgs.lionheart.theme.ThemeTint;

/**
 * The colours of a boss in a view, a line palette: its body and the objects of its set are drawn from the pictures of
 * their sheets, each pixel of a colour of the boss as the slot of its register, so that a change of the colours of the
 * boss, at each hit and each flash, writes this palette and makes no picture ({@link BossColours}). The slots
 * 1 to {@value #REGISTERS} are the registers the boss writes, the same on every line; {@value #PULSE} is the register
 * of the pulse of the theme, which keeps the colour of its line; {@value #FLASH} is the silhouette of a flash. Runtime
 * thread only.
 */
public final class BossPalette implements AutoCloseable
{
    /** Colours of a line. */
    public static final int COLORS = BossBody.COLOURS + 1;

    /** Registers the boss writes, from 1. */
    static final int REGISTERS = BossBody.COLOURS - 1;
    /** Slot of the register of the pulse of the theme. */
    static final int PULSE = REGISTERS + 1;
    /** Slot of the silhouette of a flash. */
    static final int FLASH = COLORS;

    /** The store of the textures. */
    private final TextureStore textures;
    /** The colours, by line of the frame then by slot from 1, {@code 0xRRGGBB}. */
    private final int[] table;
    /** The line palette. */
    private final int handle;

    /**
     * Get the slots of the pixels of a sheet in the colours of a boss.
     * 
     * @param pixels The pixels, ARGB.
     * @param keys The colours of the registers 1 and up in the sheet, 12-bit words {@code 0xRGB}
     *            ({@link BossBody#PALETTE}).
     * @return The slots, by row: the register of the colour of the pixel, 0 for a pixel drawn as it is.
     */
    public static byte[] getSlots(int[] pixels, int[] keys)
    {
        final int count = Math.min(keys.length, REGISTERS);
        final int[] colours = new int[count];
        for (int i = 0; i < count; i++)
        {
            colours[i] = BossColours.toArgb(keys[i]);
        }
        final byte[] slots = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            slots[i] = (byte) (PictureSlots.lowest(colours, pixels[i]) + 1);
        }
        return slots;
    }

    /**
     * Create the palette, black.
     * 
     * @param textures The texture store of the renderer.
     * @param lines The height of the logical frame.
     */
    BossPalette(TextureStore textures, int lines)
    {
        super();

        this.textures = textures;
        table = new int[lines * COLORS];
        handle = textures.createLinePalette(COLORS, lines, table);
    }

    /**
     * Write the colours of a frame.
     * 
     * @param colours The colours 0 to 15 of the boss, 12-bit words {@code 0xRGB}.
     * @param flash The colour of the silhouette of a flash, {@code 0xRRGGBB}.
     * @param tint The tint of the objects of the theme, given to the colours of the boss and of the flash.
     * @param objects The colours of the registers of the objects, by line of the frame then by register from 1, their
     *            tint given.
     * @param pulse The pulse of the theme, {@code null} for none.
     */
    void update(int[] colours, int flash, ThemeTint tint, int[] objects, ThemePulse pulse)
    {
        for (int register = 1; register <= REGISTERS; register++)
        {
            fill(register, tint.apply(BossColours.toArgb(colours[register]) & StagePicture.RGB));
        }
        fill(FLASH, tint.apply(flash));
        if (pulse != null)
        {
            final int lines = table.length / COLORS;
            for (int line = 0; line < lines; line++)
            {
                table[line * COLORS + PULSE - 1] = objects[line * Copper.FOREGROUND_COLORS + pulse.register() - 1];
            }
        }
        textures.update(handle);
    }

    /**
     * Give a slot the same colour on every line.
     * 
     * @param slot The slot.
     * @param rgb The colour, {@code 0xRRGGBB}.
     */
    private void fill(int slot, int rgb)
    {
        for (int i = slot - 1; i < table.length; i += COLORS)
        {
            table[i] = rgb;
        }
    }

    /**
     * Get the line palette.
     * 
     * @return Its handle, {@value #COLORS} colours by line.
     */
    int getHandle()
    {
        return handle;
    }

    @Override
    public void close()
    {
        textures.release(handle);
    }
}
