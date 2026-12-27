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
package com.b3dgs.lionheart.editor.theme;

import java.util.Map;
import java.util.Set;

import com.b3dgs.lionengine.Values;

/**
 * The colours a theme takes from its choices: each colour of the base between its value in the light and its value in
 * the shade, the sky between its top and its horizon, then every one moved to the cold or to the warm colour. Inside
 * the limits of the Amiga, each colour given has 4 bits per component.
 * 
 * @param stops The two generated colours of each source, in the light and in the shade.
 * @param skyTop The top of the sky, {@code 0xRRGGBB}.
 * @param skyHorizon The horizon of the sky, {@code 0xRRGGBB}.
 * @param choices The choices.
 */
record ThemeTones(Map<Integer, int[]> stops, int skyTop, int skyHorizon, ThemeChoices choices)
{
    /** The warm colour. */
    static final int WARM = 0xFF8833;
    /** The cold colour. */
    static final int COLD = 0x99BBDD;
    /** Share of the warm or of the cold colour at the end of the scale of the warmth. */
    static final double MOST_TINT = 0.5;

    /** Steps of 8 bits in a half step of 4 bits. */
    private static final double HALF_NIBBLE = ThemeColors.NIBBLE / 2.0;

    /**
     * Get the generated colour of a source at a share of the list.
     * 
     * @param source The source, {@code 0xRRGGBB}.
     * @param weight The share, 0 in the light, 1 in the shade.
     * @return The colour, {@code 0xRRGGBB}.
     */
    int color(int source, double weight)
    {
        final int[] two = stops.get(Integer.valueOf(source));
        final int step = choices.limits() ? ThemeColors.NIBBLE : 1;
        int rgb = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            rgb = rgb << ThemeColors.BYTE | (int) Math.round(component(two[0], two[1], weight, i) / step) * step;
        }
        return rgb;
    }

    /**
     * Get the nearest colour that is not taken, its blue changed.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @param taken The colours taken.
     * @return The colour, or the one nearby.
     */
    int free(int rgb, Set<Integer> taken)
    {
        final int step = choices.limits() ? ThemeColors.NIBBLE : 1;
        final int blue = rgb & ThemeColors.COMPONENT;
        int free = rgb;
        for (int change = step; taken.contains(Integer.valueOf(free)); change += step)
        {
            free = blue >= change ? rgb - change : rgb - blue + change;
        }
        return free;
    }

    /**
     * Get the two colours of the sky shown in turn: inside the limits of the Amiga, the two nearest ones, whose mean
     * gives the half steps, as the original does; else twice the same.
     * 
     * @param weight The share of the way to the horizon.
     * @return The two colours, {@code 0xRRGGBB}.
     */
    int[] sky(double weight)
    {
        int first = 0;
        int second = 0;
        for (int i = 0; i < ThemeColors.COMPONENTS; i++)
        {
            final double value = component(skyTop, skyHorizon, weight, i);
            int low = (int) Math.round(value);
            int high = low;
            if (choices.limits())
            {
                final int half = (int) Math.round(value / HALF_NIBBLE);
                low = half / 2 * ThemeColors.NIBBLE;
                high = (half + 1) / 2 * ThemeColors.NIBBLE;
            }
            first = first << ThemeColors.BYTE | low;
            second = second << ThemeColors.BYTE | high;
        }
        return new int[]
        {
            first, second
        };
    }

    /**
     * Mix a component of two colours, then move it to the cold or to the warm colour.
     * 
     * @param first The first colour, {@code 0xRRGGBB}.
     * @param second The second colour, {@code 0xRRGGBB}.
     * @param weight The weight of the second, from 0 to 1.
     * @param index The component.
     * @return The component, from 0 to 255.
     */
    private double component(int first, int second, double weight, int index)
    {
        final double mixed = Values.lerp(ThemeColors.getComponent(first, index),
                                         ThemeColors.getComponent(second, index),
                                         weight);
        final int tint = choices.warmth() < 0.0 ? COLD : WARM;
        return Values.lerp(mixed, ThemeColors.getComponent(tint, index), Math.abs(choices.warmth()) * MOST_TINT);
    }
}
