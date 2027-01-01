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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * A page of the form of a theme.
 */
interface ThemePage
{
    /** Path of the palette. */
    String PALETTE = "tints/palette";
    /** Path of the bits of a component. */
    String DEPTH = "colorDepth";

    /**
     * Show the values of the theme again.
     */
    void show();

    /**
     * Get the colours of the palette of a theme, each once.
     * 
     * @param draft The theme.
     * @return The colours, {@code 0xRRGGBB}.
     */
    static List<Integer> getColors(ThemeDraft draft)
    {
        final List<Integer> colors = new ArrayList<>();
        for (final Object name : draft.getList(PALETTE))
        {
            final Integer color = Integer.valueOf(ThemeColor.parse((String) name));
            if (!colors.contains(color))
            {
                colors.add(color);
            }
        }
        return colors;
    }

    /**
     * Changes a theme.
     */
    @FunctionalInterface
    interface Change
    {
        /**
         * Change a value.
         * 
         * @param path Its path.
         * @param value The value, {@code null} to remove it.
         * @param held {@code true} while the mouse drags.
         * @return {@code true} if the theme took it.
         */
        boolean set(String path, Object value, boolean held);

        /**
         * Change a value at once.
         * 
         * @param path Its path.
         * @param value The value, {@code null} to remove it.
         */
        default void set(String path, Object value)
        {
            set(path, value, false);
        }
    }
}
