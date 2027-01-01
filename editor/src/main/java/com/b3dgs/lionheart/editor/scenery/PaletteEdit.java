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
package com.b3dgs.lionheart.editor.scenery;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The change of a colour of the palette. The shifts of a theme name the colours they replace: a shift of a colour that
 * leaves the palette is removed with it, since the game refuses a shift of a colour it does not have, and the colour
 * chosen is then the one shown.
 */
final class PaletteEdit
{
    /** Path of the part of the theme changed. */
    static final String TINTS = "tints";
    /** Name of the palette. */
    private static final String PALETTE = "palette";
    /** The members that name colours of the palette. */
    private static final List<String> SHIFTS = List.of("shift", "objects");

    /**
     * Private constructor.
     */
    private PaletteEdit()
    {
        super();
    }

    /**
     * Get the tints of a theme with another colour in the palette.
     * 
     * @param draft The theme.
     * @param register The register of the colour.
     * @param color The name of the new colour.
     * @return The tints.
     */
    static Map<String, Object> set(ThemeDraft draft, int register, String color)
    {
        final Map<String, Object> tints = draft.getObject(TINTS);
        final List<Object> palette = draft.getList(ThemePage.PALETTE);
        while (palette.size() <= register)
        {
            palette.add(ThemeColor.name(0));
        }
        palette.set(register, color);
        tints.put(PALETTE, palette);
        final Set<String> known = getNames(palette);
        for (final String name : SHIFTS)
        {
            final Map<String, Object> shift = draft.getObject(TINTS + '/' + name);
            if (shift.keySet().retainAll(known))
            {
                replace(tints, name, shift);
            }
        }
        return tints;
    }

    /**
     * Get the colours a shift can replace: those of the palette and the same at half brightness.
     * 
     * @param palette The names of the colours of the palette.
     * @return The names of the colours.
     */
    private static Set<String> getNames(List<Object> palette)
    {
        final int[] colors = palette.stream().mapToInt(one -> ThemeColor.parse(String.valueOf(one))).toArray();
        return Arrays.stream(ThemeColor.registers(colors)).mapToObj(ThemeColor::name).collect(Collectors.toSet());
    }

    /**
     * Replace a member, removed once empty.
     * 
     * @param tints The tints, changed.
     * @param name The name of the member.
     * @param shift The colours it still replaces.
     */
    private static void replace(Map<String, Object> tints, String name, Map<String, Object> shift)
    {
        if (shift.isEmpty())
        {
            tints.remove(name);
        }
        else
        {
            tints.put(name, shift);
        }
    }
}
