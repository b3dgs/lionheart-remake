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
package com.b3dgs.lionheart.menu;

import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Options;

/**
 * The layout of the touch controls that the player chose: the layout of the launcher in the size of the options
 * (small, medium or large) and on the side of his hand.
 * 
 * <p>
 * The factors are choices of the remake (docs/remake/launcher.md, "Constants and tables").
 * </p>
 */
public final class TouchSizes
{
    /** Factor of the size of the pad and the buttons, by size of the options. */
    private static final double[] FACTORS =
    {
        0.75, 1.0, 1.35
    };

    /**
     * Create the helper, never used.
     */
    private TouchSizes()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the layout the player chose.
     * 
     * @param options The options.
     * @param base The layout of the launcher, {@code null} for a device without touch controls.
     * @return The layout of the launcher in the size and on the side of the options, {@code null} without touch.
     */
    public static TouchLayout layout(Options options, TouchLayout base)
    {
        if (base == null)
        {
            return null;
        }
        final double factor = FACTORS[options.touchSize()];
        return new TouchLayout((int) Math.round(base.pad() * factor),
                               (int) Math.round(base.button() * factor),
                               base.margin(),
                               options.touchLeftHanded());
    }
}
