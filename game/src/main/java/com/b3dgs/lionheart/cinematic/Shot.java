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
 * 
 * <p>
 * With the dynamic effects of the remake, a shot also holds effects ({@link Effect}), each applied to what is drawn
 * before it, and the step of the cinematic, their clock. An effect is shown once: one added again replaces the first.
 * A picture that covers the whole screen removes the effects before it, which it hides.
 * </p>
 */
public final class Shot
{
    /** Colours above the split: those of the fifth bit plane (specs/cinematics.md 4.1). */
    public static final int UPPER = 16;
    /** Width of the screen (specs/cinematics.md 3). */
    private static final int WIDTH = 320;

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
    /** The step of the cinematic, from 0. */
    private int step;
    /** The columns shown at each side of the screen. */
    private int margin;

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
        margin = 0;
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
     * Set the columns shown at each side of the screen, where the pictures of the scene go on. Set it before the
     * pictures.
     * 
     * @param columns The columns, 0 for the screen of the original alone.
     */
    public void setMargin(int columns)
    {
        margin = columns;
    }

    /**
     * Get the columns shown at each side of the screen: a picture there has a place under 0, or from the width of the
     * screen.
     * 
     * @return The columns, 0 for the screen of the original alone.
     */
    public int getMargin()
    {
        return margin;
    }

    /**
     * Set the step of the cinematic that the shot shows.
     * 
     * @param current The step, from 0.
     */
    public void setStep(int current)
    {
        step = current;
    }

    /**
     * Get the step of the cinematic that the shot shows: the clock of its effects, at 50 steps per second.
     * 
     * @return The step, from 0.
     */
    public int getStep()
    {
        return step;
    }

    /**
     * Tell if a picture covers the whole screen.
     * 
     * @param draw The picture.
     * @return {@code true} if nothing drawn before it shows.
     */
    private boolean covers(Draw draw)
    {
        final boolean opaque = !draw.zero() && draw.flat() == Draw.PICTURE && draw.alpha() >= 1.0F;
        final boolean wide = draw.x() <= -margin && draw.x() + draw.width() >= WIDTH + margin;
        return opaque && wide && draw.y() <= 0 && draw.y() + draw.height() >= lines;
    }

    /**
     * Add a picture or a text, drawn over those before, or an effect on those before.
     * 
     * @param draw The picture, the text or the effect.
     */
    public void add(Item draw)
    {
        if (draw instanceof final Draw picture && covers(picture))
        {
            items.removeIf(Effect.class::isInstance);
        }
        else if (draw instanceof final Effect effect)
        {
            items.removeIf(item -> item instanceof final Effect other && other.filter() == effect.filter());
        }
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
    int getSplit()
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
    List<Text> getTexts()
    {
        return items.stream().filter(Text.class::isInstance).map(Text.class::cast).toList();
    }

    /**
     * Get the effects.
     * 
     * @return The effects, in the order applied.
     */
    public List<Effect> getEffects()
    {
        return items.stream().filter(Effect.class::isInstance).map(Effect.class::cast).toList();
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
