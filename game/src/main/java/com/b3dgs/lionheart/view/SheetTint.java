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

import java.util.HashSet;
import java.util.Set;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionheart.theme.ThemeTint;

/**
 * The tint of the actors ({@link com.b3dgs.lionheart.theme.ThemeGroups#enemies()}) on a picture baked in its colours:
 * the pixels that take no colour of the lines, those of a boss or of no register.
 */
public final class SheetTint
{
    /**
     * Get the mapping of the colours of a sheet, then of a tint.
     * 
     * @param sheet The sheet.
     * @param mapping The mapping of its colours.
     * @param tint The tint.
     * @return The mapping, {@code mapping} itself without tint.
     */
    public static ColorMapping compose(SpriteSheet sheet, ColorMapping mapping, ThemeTint tint)
    {
        if (tint.isNone())
        {
            return mapping;
        }
        final Set<Integer> known = new HashSet<>();
        ColorMapping tinted = ColorMapping.NONE;
        for (final int argb : sheet.getImage().copyToBuffer().copyPixels())
        {
            if (argb >>> StagePicture.ALPHA != 0 && known.add(Integer.valueOf(argb)))
            {
                final int shown = mapping.apply(argb);
                tinted = tinted.with(argb, shown & ~StagePicture.RGB | tint.apply(shown & StagePicture.RGB));
            }
        }
        return tinted;
    }

    /**
     * Give a tint to the pixels of a picture that no line palette colours: those of the slot 0.
     * 
     * @param pixels The pixels, ARGB, changed.
     * @param slots The slot of each pixel, {@code null} when none has a palette.
     * @param tint The tint.
     */
    static void apply(int[] pixels, byte[] slots, ThemeTint tint)
    {
        for (int i = 0; i < pixels.length && !tint.isNone(); i++)
        {
            if (pixels[i] >>> StagePicture.ALPHA != 0 && (slots == null || slots[i] == 0))
            {
                pixels[i] = pixels[i] & ~StagePicture.RGB | tint.apply(pixels[i] & StagePicture.RGB);
            }
        }
    }

    /**
     * No instance.
     */
    private SheetTint()
    {
        throw new UnsupportedOperationException();
    }
}
