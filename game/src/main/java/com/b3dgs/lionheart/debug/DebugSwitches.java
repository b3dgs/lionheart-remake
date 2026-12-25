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

import java.util.EnumSet;
import java.util.Set;

import com.b3dgs.lionengine.input.InputState;

/**
 * The families of the debug view shown, each switched by its action ({@link DebugFamily#getAction()}).
 */
public final class DebugSwitches
{
    /** The families shown. */
    private final Set<DebugFamily> shown = EnumSet.noneOf(DebugFamily.class);

    /**
     * Create the switches, with the families shown at the start.
     */
    public DebugSwitches()
    {
        super();

        for (final DebugFamily family : DebugFamily.values())
        {
            if (family.isShownAtStart())
            {
                shown.add(family);
            }
        }
    }

    /**
     * Switch the families whose action was pressed in the last step of the input: call it once by step.
     * 
     * @param input The input, advanced by the scene.
     */
    public void step(InputState input)
    {
        for (final DebugFamily family : DebugFamily.values())
        {
            if (input.wasPressed(family.getAction()))
            {
                toggle(family);
            }
        }
    }

    /**
     * Show a family, or hide it.
     * 
     * @param family The family.
     */
    public void toggle(DebugFamily family)
    {
        if (!shown.remove(family))
        {
            shown.add(family);
        }
    }

    /**
     * Tell if a family is shown.
     * 
     * @param family The family.
     * @return {@code true} if shown.
     */
    public boolean isShown(DebugFamily family)
    {
        return shown.contains(family);
    }
}
