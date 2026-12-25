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
package com.b3dgs.lionheart.debug;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.TextStyle;
import com.b3dgs.lionengine.render.CommandBuffer;

/**
 * The texts of the debug view: a text written in {@link #start()}, then drawn whole in lines that fit a width, or on
 * one line. It allocates nothing once its text is long enough. Developer text in English, not localized.
 */
final class DebugText
{
    /** The font. */
    private final BitmapFont font;
    /** The style of the texts. */
    private final TextStyle style = new TextStyle().layer(DebugView.LAYER);
    /** The text, reused. */
    private final StringBuilder text = new StringBuilder();
    /** A line of the text, reused. */
    private final StringBuilder line = new StringBuilder();

    /**
     * Create the texts.
     * 
     * @param font The font.
     */
    DebugText(BitmapFont font)
    {
        super();

        this.font = font;
    }

    /**
     * Start a text.
     * 
     * @return The text, empty, to write in.
     */
    StringBuilder start()
    {
        text.setLength(0);
        return text;
    }

    /**
     * Get the height of a line.
     * 
     * @return The height, pixels.
     */
    int getLineHeight()
    {
        return font.getLineHeight();
    }

    /**
     * Get the width of the text on one line.
     * 
     * @return The width, pixels.
     */
    int getWidth()
    {
        return font.getWidth(text, 1);
    }

    /**
     * Cut the end of the text that a line of a width does not hold.
     * 
     * @param width The width, pixels.
     */
    void cut(int width)
    {
        int length = text.length();
        while (length > 0 && getWidth() > width)
        {
            length--;
            text.setLength(length);
        }
    }

    /**
     * Draw the text on one line.
     * 
     * @param frame The frame.
     * @param x The left.
     * @param y The top.
     * @param color The colour.
     */
    void draw(CommandBuffer frame, double x, double y, int color)
    {
        font.draw(frame, text, x, y, style.tint(color));
    }

    /**
     * Draw the text in lines that fit a width, broken between words, so that no line is cut by the edge of a view of
     * 280, 320 or more columns, or of half of it with two players. A word wider than the width stays whole on its line.
     * 
     * @param frame The frame.
     * @param x The left of the lines.
     * @param top The top of the first line.
     * @param width The width of the lines at most.
     * @param color The colour.
     * @return The top of the line after the last one.
     */
    int drawWrapped(CommandBuffer frame, int x, int top, int width, int color)
    {
        style.tint(color);
        int y = top;
        line.setLength(0);
        int start = 0;
        while (start < text.length())
        {
            int end = text.indexOf(" ", start);
            if (end < 0)
            {
                end = text.length();
            }
            final int before = line.length();
            if (before > 0)
            {
                line.append(' ');
            }
            line.append(text, start, end);
            if (before > 0 && font.getWidth(line, 1) > width)
            {
                line.setLength(before);
                font.draw(frame, line, x, y, style);
                y += font.getLineHeight();
                line.setLength(0);
                line.append(text, start, end);
            }
            start = end + 1;
        }
        // CharSequence.isEmpty needs the API 35 of Android, which the minimum 26 has not
        final int rest = line.length();
        if (rest > 0)
        {
            font.draw(frame, line, x, y, style);
            y += font.getLineHeight();
        }
        return y;
    }
}
