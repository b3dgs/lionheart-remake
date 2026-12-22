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
package com.b3dgs.lionheart.convert.theme;

import com.b3dgs.lionheart.convert.level.Stage;

/**
 * The colour register of the hit flash of a stage as the member {@code flash} of its theme
 * ({@code docs/reference/specs/objects.md}, "Colour of the hit flash"), from the number of planes of its world.
 */
final class Flash
{
    /** Register of the worlds of 3 planes: 1, 4 and 5. */
    private static final int THREE_PLANES = 1;
    /** Register of the worlds of 4 planes: 3, 6, 7 and 8. */
    private static final int FOUR_PLANES = 2;
    /** Register of the world of 6 planes: 2. */
    private static final int SIX_PLANES = 17;
    /** Register of each world, from world 1. */
    private static final int[] REGISTERS =
    {
        THREE_PLANES,
        SIX_PLANES,
        FOUR_PLANES,
        THREE_PLANES,
        THREE_PLANES,
        FOUR_PLANES,
        FOUR_PLANES,
        FOUR_PLANES
    };

    /**
     * Get the register of a stage.
     * 
     * @param stage The stage.
     * @return The colour register of the flash.
     */
    static int register(Stage stage)
    {
        return REGISTERS[stage.world() - 1];
    }

    /**
     * Private constructor.
     */
    private Flash()
    {
        throw new UnsupportedOperationException();
    }
}
