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

import java.util.Arrays;

import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeList;

/**
 * The colour registers of the original while {@link Copper} runs a list line by line (docs/reference/formats/
 * copper.md, "Colours"): a register keeps its colour until an entry changes it. The entry of a line that loses its
 * colours does not reach its register, which gets its colour back a cycle later ("Lines that lose their colours").
 */
final class CopperRegisters
{
    /** The colour of each register, {@code 0xRRGGBB}. */
    private final int[] colors = new int[ThemeColor.REGISTER_COUNT];
    /** Line where a register gets back the colour of its lost entry, -1 for none. */
    private final int[] pendingLines = new int[ThemeColor.REGISTER_COUNT];
    /** Colour a register gets back. */
    private final int[] pendingColors = new int[ThemeColor.REGISTER_COUNT];

    /**
     * Create the registers.
     */
    CopperRegisters()
    {
        super();
    }

    /**
     * Start a list: the registers take the palette, then the entries of the list before its first line, and no colour
     * is waiting.
     * 
     * @param palette The palette of the theme, one colour by register.
     * @param list The list.
     * @param listLine The first line of the list computed.
     */
    void start(int[] palette, ThemeList list, int listLine)
    {
        System.arraycopy(palette, 0, colors, 0, colors.length);
        list.applyBefore(listLine, colors);
        Arrays.fill(pendingLines, -1);
    }

    /**
     * Apply the entries of a line of a list. The entry of a lost line does not reach its register, which gets its
     * colour back at its next entry, a cycle later ({@link ThemeList#getCycle(int)}), unless the list changes it
     * before.
     * 
     * @param list The list.
     * @param change The index of the next change.
     * @param listLine The line of the list.
     * @param skip {@code true} if the entries of the line are lost.
     * @return The index of the next change after the line.
     */
    int applyLine(ThemeList list, int change, int listLine, boolean skip)
    {
        for (int register = 0; register < pendingLines.length; register++)
        {
            if (pendingLines[register] >= 0 && pendingLines[register] <= listLine)
            {
                colors[register] = pendingColors[register];
                pendingLines[register] = -1;
            }
        }
        int next = change;
        while (next < list.size() && list.getLine(next) <= listLine)
        {
            final int register = list.getRegister(next);
            if (skip && list.getLine(next) == listLine)
            {
                pendingLines[register] = listLine + list.getCycle(next);
                pendingColors[register] = list.getColor(next);
            }
            else
            {
                colors[register] = list.getColor(next);
                pendingLines[register] = -1;
            }
            next++;
        }
        return next;
    }

    /**
     * Write colours into registers, as a layer writes its own.
     * 
     * @param source The colours.
     * @param first The first register written.
     * @param count The number of colours written.
     */
    void write(int[] source, int first, int count)
    {
        System.arraycopy(source, 0, colors, first, count);
    }

    /**
     * Copy the colours of registers.
     * 
     * @param first The first register copied.
     * @param target The table that receives them.
     * @param offset The index of the first colour in the table.
     * @param count The number of registers copied.
     */
    void copyTo(int first, int[] target, int offset, int count)
    {
        System.arraycopy(colors, first, target, offset, count);
    }
}
