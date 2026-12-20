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

import com.b3dgs.lionheart.view.ViewSize;

/**
 * Switches the logical frame of the game between two scenes, the frame of the scenes with it: the menu asks for a
 * frame twice the one of the play when it starts and the size of the play when it ends (engine area 160, "Switch the
 * logical frame size between two scenes"). The platform may refuse a size larger than the screen: the size applied is
 * returned, and the scene draws for it.
 */
@FunctionalInterface
public interface FrameResize
{
    /**
     * Get a switch that never changes the frame: every request gets the same size, as a platform that refuses them.
     * 
     * @param size The size of the frame, kept.
     * @return The switch.
     */
    static FrameResize fixed(ViewSize size)
    {
        return wanted -> size;
    }

    /**
     * Ask for a logical frame size, between two frames.
     * 
     * @param wanted The size asked for.
     * @return The size applied, the one to draw for: the size asked for, or the current one when the platform refuses
     *         it.
     */
    ViewSize resize(ViewSize wanted);
}
