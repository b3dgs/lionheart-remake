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
package com.b3dgs.lionheart.cinematic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What a step of a cinematic shows: the screen of the part, its colours and what is drawn on it, in order.
 * 
 * <p>
 * The colours are those of the program, 12 bits each: 32 for every line, and the colours 16 to 31 of the lines above
 * a split, which the first part of the intro changes at the raster line $9E (specs/cinematics.md 4.1, 14). The
 * screen is black where nothing is drawn.
 * </p>
 */
public final class Shot
{
    /** Colours above the split: those of the fifth bit plane. */
    public static final int UPPER = 16;

    /** The colours of every line. */
    private final int[] colors = new int[Palettes.COLORS];
    /** The colours 16 to 31 of the lines above the split. */
    private final int[] upperColors = new int[UPPER];
    /** The pictures and the texts, in the order drawn. */
    private final List<Item> items = new ArrayList<>();
    /** The first line whose colours 16 to 31 are those of every line, 0 for none above. */
    private int split;
    /** The first raster line of the screen. */
    private int top;
    /** The lines of the screen. */
    private int lines;
    /** The colours of each line, {@link #lineColors} per line from the top of the screen, {@code null} for none. */
    private int[] perLine;
    /** The first colours that {@link #perLine} gives, from 0. */
    private int lineColors;

    /**
     * Create an empty shot.
     */
    public Shot()
    {
        super();
    }

    /**
     * Forget the drawings and the texts, and set the screen.
     * 
     * @param firstLine The first raster line of the screen.
     * @param count The lines of the screen.
     */
    public void clear(int firstLine, int count)
    {
        top = firstLine;
        lines = count;
        split = 0;
        perLine = null;
        lineColors = 0;
        items.clear();
    }

    /**
     * Set the colours.
     * 
     * @param all The colours of every line, 32.
     */
    public void setColors(int[] all)
    {
        System.arraycopy(all, 0, colors, 0, colors.length);
    }

    /**
     * Set the first colours of each line, which the program changes at each line (extro 1 and 2, specs/cinematics.md
     * 9, 10, 14). The table is kept, not copied: it must not change before the drawing.
     * 
     * @param table The colours, 12 bits each, {@code count} per line from the top of the screen.
     * @param count The colours of a line, from 0.
     */
    public void setLines(int[] table, int count)
    {
        perLine = table;
        lineColors = count;
    }

    /**
     * Set the colours 16 to 31 of the lines above a split.
     * 
     * @param above The 16 colours.
     * @param line The first line below them.
     */
    public void setUpper(int[] above, int line)
    {
        System.arraycopy(above, 0, upperColors, 0, upperColors.length);
        split = line;
    }

    /**
     * Add a picture or a text, drawn over those before.
     * 
     * @param draw The picture or the text.
     */
    public void add(Item draw)
    {
        items.add(draw);
    }

    /**
     * Get the colour of a line.
     * 
     * @param line The line of the screen.
     * @param index The index of the colour, from 0 to 31.
     * @return The colour, 12 bits.
     */
    public int getColor(int line, int index)
    {
        final int color;
        if (perLine != null && index < lineColors && line >= 0 && (line + 1) * lineColors <= perLine.length)
        {
            color = perLine[line * lineColors + index];
        }
        else if (index >= UPPER && line < split)
        {
            color = upperColors[index - UPPER];
        }
        else
        {
            color = colors[index];
        }
        return color;
    }

    /**
     * Get the colours of every line.
     * 
     * @return The colours, a copy.
     */
    public int[] getColors()
    {
        return colors.clone();
    }

    /**
     * Get the first line whose colours 16 to 31 are those of every line.
     * 
     * @return The line, 0 for none above.
     */
    public int getSplit()
    {
        return split;
    }

    /**
     * Get the pictures and the texts.
     * 
     * @return The items, in the order drawn, a view of the list of the shot.
     */
    public List<Item> getItems()
    {
        return Collections.unmodifiableList(items);
    }

    /**
     * Get the pictures.
     * 
     * @return The pictures, in the order drawn.
     */
    public List<Draw> getDraws()
    {
        return items.stream().filter(Draw.class::isInstance).map(Draw.class::cast).toList();
    }

    /**
     * Get the texts.
     * 
     * @return The texts, in the order drawn.
     */
    public List<Text> getTexts()
    {
        return items.stream().filter(Text.class::isInstance).map(Text.class::cast).toList();
    }

    /**
     * Get the first raster line of the screen.
     * 
     * @return The line.
     */
    public int getTop()
    {
        return top;
    }

    /**
     * Get the lines of the screen.
     * 
     * @return The lines.
     */
    public int getLines()
    {
        return lines;
    }

    @Override
    public String toString()
    {
        return String.format("Shot %d %d %s %s",
                             Integer.valueOf(top),
                             Integer.valueOf(lines),
                             Arrays.toString(colors),
                             items);
    }
}
