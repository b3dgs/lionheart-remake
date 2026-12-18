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
package com.b3dgs.lionheart.theme;

import java.util.Arrays;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * A list of colour changes, {@code .FOR} or {@code .BCK} of the original (docs/reference/formats/colors.md): by colour
 * register, the lines where its colour changes, each with its new colour. One change at most by line, as one entry
 * of the original changes one colour. The lines are those of the list, from its entry 16.
 * 
 * <p>
 * The original sets the registers in turn, one by line, the same colour again where it does not change; the file keeps
 * only the changes. The entries of a register thus come back after a cycle of as many lines as the list has registers
 * set by then ({@link #getCycle(int)}, docs/reference/formats/colors.md).
 * </p>
 * 
 * <pre>
 * {"1": [{"line": 16, "color": "ccc"}, {"line": 30, "color": "bbb"}], "2": [{"line": 17, "color": "8a4"}]}
 * </pre>
 */
public final class ThemeList
{

    /** Mask of the index of a change in its sort key. */
    private static final int INDEX = 0xFFFF;
    /** Refusal of a name that is not a register. */
    private static final String NOT_REGISTER = "Not a colour register: ";
    /** A list without change. */
    public static final ThemeList NONE = new ThemeList(new int[0], new int[0], new int[0]);

    /** Lines of the changes, increasing. */
    private final int[] lines;
    /** Register of each change. */
    private final int[] registers;
    /** Colour of each change, {@code 0xRRGGBB}. */
    private final int[] colors;

    /**
     * Create a list.
     * 
     * @param lines The lines of the changes, increasing.
     * @param registers The register of each change.
     * @param colors The colour of each change, {@code 0xRRGGBB}.
     */
    private ThemeList(int[] lines, int[] registers, int[] colors)
    {
        super();

        this.lines = lines;
        this.registers = registers;
        this.colors = colors;
    }

    /**
     * Read a list of the gradation.
     * 
     * @param list The list, {@code null} for none.
     * @return The list.
     * @throws com.b3dgs.lionengine.DefinitionException If the list is refused.
     */
    public static ThemeList read(JsonValue list)
    {
        if (list == null)
        {
            return NONE;
        }
        final JsonObject object = ThemeJson.object(list);
        int count = 0;
        for (int i = 0; i < object.size(); i++)
        {
            count += ThemeJson.array(object, object.getKey(i)).size();
        }
        final long[] changes = new long[count];
        final int[] colors = new int[count];
        int index = 0;
        for (int i = 0; i < object.size(); i++)
        {
            final int register = register(object, object.getKey(i));
            final JsonArray array = ThemeJson.array(object, object.getKey(i));
            for (int j = 0; j < array.size(); j++)
            {
                final JsonObject change = ThemeJson.object(array.get(j));
                final int line = ThemeJson.integer(change, "line");
                colors[index] = ThemeJson.color(change, "color");
                changes[index] = (long) line << Integer.SIZE | (long) register << Short.SIZE | index;
                index++;
            }
        }
        Arrays.sort(changes);
        final int[] lines = new int[count];
        final int[] registers = new int[count];
        final int[] sorted = new int[count];
        for (int i = 0; i < count; i++)
        {
            lines[i] = (int) (changes[i] >> Integer.SIZE);
            registers[i] = (int) (changes[i] >> Short.SIZE & INDEX);
            sorted[i] = colors[(int) (changes[i] & INDEX)];
        }
        return new ThemeList(lines, registers, sorted);
    }

    /**
     * Read the name of a register.
     * 
     * @param object The list.
     * @param name The name of the member.
     * @return The register.
     * @throws com.b3dgs.lionengine.DefinitionException If the name is not a register.
     */
    private static int register(JsonObject object, String name)
    {
        final int register;
        try
        {
            register = Integer.parseInt(name);
        }
        catch (final NumberFormatException exception)
        {
            throw ThemeJson.refuse(object.get(name), NOT_REGISTER + name);
        }
        if (register < 1 || register >= ThemeColor.REGISTER_COUNT)
        {
            throw ThemeJson.refuse(object.get(name), NOT_REGISTER + name);
        }
        return register;
    }

    /**
     * Get the number of changes.
     * 
     * @return The number of changes.
     */
    public int size()
    {
        return lines.length;
    }

    /**
     * Get the line of a change.
     * 
     * @param index The index of the change, by increasing line.
     * @return The line.
     */
    public int getLine(int index)
    {
        return lines[index];
    }

    /**
     * Get the register of a change.
     * 
     * @param index The index of the change, by increasing line.
     * @return The register.
     */
    public int getRegister(int index)
    {
        return registers[index];
    }

    /**
     * Get the colour of a change.
     * 
     * @param index The index of the change, by increasing line.
     * @return The colour, {@code 0xRRGGBB}.
     */
    public int getColor(int index)
    {
        return colors[index];
    }

    /**
     * Get the first change at or after a line.
     * 
     * @param line The line.
     * @return The index of the change, {@link #size()} if none.
     */
    public int first(int line)
    {
        int low = 0;
        int high = lines.length;
        while (low < high)
        {
            final int middle = (low + high) >>> 1;
            if (lines[middle] < line)
            {
                low = middle + 1;
            }
            else
            {
                high = middle;
            }
        }
        return low;
    }

    /**
     * Get the cycle of the list at a change: the number of registers changed at or before its line, the lines after
     * which the original sets its register again.
     * 
     * @param index The index of the change.
     * @return The cycle, in lines, at least 1.
     */
    public int getCycle(int index)
    {
        long seen = 0L;
        for (int i = 0; i < lines.length && lines[i] <= lines[index]; i++)
        {
            seen |= 1L << registers[i];
        }
        return Math.max(1, Long.bitCount(seen));
    }

    /**
     * Apply the changes before a line: each register takes the colour of its last change before the line, or keeps
     * its value.
     * 
     * @param line The line, excluded.
     * @param registers The registers, {@code 0xRRGGBB}, changed.
     */
    public void applyBefore(int line, int[] registers)
    {
        final int end = first(line);
        for (int i = 0; i < end; i++)
        {
            registers[this.registers[i]] = colors[i];
        }
    }
}
