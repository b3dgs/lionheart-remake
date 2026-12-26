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
package com.b3dgs.lionheart.convert.menu;

import java.util.Map;

import com.b3dgs.lionheart.core.Rgb12;

/**
 * The gold of the frame of the menu of the original (the colours 1 to 7 of its palette, menu.md, "Display and
 * palettes"), given to the frame and to the logo of the launcher menu, which come from other pictures of the original:
 * each tone of a picture takes the tone of the gold of its rank, from the light to the dark. The other colours, the red
 * of the gems and the black, are kept.
 */
final class MenuGold
{
    /** The tones of the frame of the launcher menu, {@code 0xRGB}, with the colour of the menu palette they take. */
    private static final Map<Integer, Integer> FRAME = Map.of(Integer.valueOf(0xEEE),
                                                              Integer.valueOf(1),
                                                              Integer.valueOf(0xEC9),
                                                              Integer.valueOf(2),
                                                              Integer.valueOf(0xC96),
                                                              Integer.valueOf(3),
                                                              Integer.valueOf(0x765),
                                                              Integer.valueOf(4),
                                                              Integer.valueOf(0x555),
                                                              Integer.valueOf(6),
                                                              Integer.valueOf(0x444),
                                                              Integer.valueOf(6),
                                                              Integer.valueOf(0x322),
                                                              Integer.valueOf(7));
    /** The tones of the logo of the introduction, {@code 0xRGB}, with the colour of the menu palette they take. */
    private static final Map<Integer, Integer> LOGO = Map.of(Integer.valueOf(0xFFF),
                                                             Integer.valueOf(2),
                                                             Integer.valueOf(0xCC6),
                                                             Integer.valueOf(3),
                                                             Integer.valueOf(0x994),
                                                             Integer.valueOf(4),
                                                             Integer.valueOf(0x772),
                                                             Integer.valueOf(5),
                                                             Integer.valueOf(0x441),
                                                             Integer.valueOf(6),
                                                             Integer.valueOf(0x220),
                                                             Integer.valueOf(7));

    /**
     * Create the helper, never used.
     */
    private MenuGold()
    {
        super();
    }

    /**
     * Give the gold to the palette of the frame of the launcher menu.
     * 
     * @param palette The palette of the frame.
     * @param menu The palette of the menu.
     * @return The palette of the frame in gold.
     */
    static int[] paintFrame(int[] palette, int[] menu)
    {
        return paint(palette, menu, FRAME);
    }

    /**
     * Give the gold to the palette of the logo of the introduction.
     * 
     * @param palette The palette of the logo.
     * @param menu The palette of the menu.
     * @return The palette of the logo in gold.
     */
    static int[] paintLogo(int[] palette, int[] menu)
    {
        return paint(palette, menu, LOGO);
    }

    /**
     * Give the gold to a palette.
     * 
     * @param palette The palette of the picture.
     * @param menu The palette of the menu.
     * @param tones The tones of the picture, with the colour of the menu palette they take.
     * @return The palette of the picture in gold.
     */
    private static int[] paint(int[] palette, int[] menu, Map<Integer, Integer> tones)
    {
        final int[] painted = palette.clone();
        for (final Map.Entry<Integer, Integer> tone : tones.entrySet())
        {
            final int from = Rgb12.toRgb(tone.getKey().intValue());
            for (int i = 0; i < palette.length; i++)
            {
                if (palette[i] == from)
                {
                    painted[i] = menu[tone.getValue().intValue()];
                }
            }
        }
        return painted;
    }
}
