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

import com.b3dgs.lionengine.graphics.Argb;

/**
 * The tint of a group of a theme: every colour of the group goes to one colour by a part of the way, as the tint of a
 * group of a theme of the engine ({@code ColorTransform.withMask}).
 * 
 * <pre>
 * {"color": "138", "amount": 0.4}
 * </pre>
 * 
 * @param color The colour, {@code 0xRRGGBB}.
 * @param amount The part of the way, from 0, the colours kept, to 1, one plain colour.
 * @param depth The bits per component of the colours given, {@value ThemeColor#AMIGA_DEPTH} or
 *            {@value ThemeColor#FULL_DEPTH} ({@link ThemeFile#colorDepth()}).
 */
public record ThemeTint(int color, double amount, int depth)
{
    /** No tint: the colours are kept. */
    public static final ThemeTint NONE = new ThemeTint(0, 0.0, ThemeColor.FULL_DEPTH);

    /**
     * Tell if the tint keeps every colour.
     * 
     * @return {@code true} if it changes nothing.
     */
    public boolean isNone()
    {
        return amount <= 0.0;
    }

    /**
     * Give the tint to a colour.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The colour tinted, in the depth of the theme; the colour itself without tint.
     */
    public int apply(int rgb)
    {
        return isNone() ? rgb : ThemeColor.round(Argb.mix(rgb, color, amount), depth);
    }

    /**
     * Give the tint to colours.
     * 
     * @param colors The colours, {@code 0xRRGGBB}, changed.
     * @param from The first one changed.
     * @param to The one after the last changed.
     */
    public void apply(int[] colors, int from, int to)
    {
        if (!isNone())
        {
            for (int i = from; i < to; i++)
            {
                colors[i] = apply(colors[i]);
            }
        }
    }
}
