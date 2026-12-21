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
package com.b3dgs.lionheart.cinematic;

/**
 * What a scene of a cinematic does at each step: it advances to a frame of the recording, then draws.
 */
public interface Script
{
    /**
     * Advance to a frame. The frames follow each other, from the first of the scene.
     * 
     * @param frame The frame, in the recording of the original.
     */
    void step(int frame);

    /**
     * Draw the picture of the last frame.
     * 
     * @param shot The shot to add to.
     */
    void draw(Shot shot);

    /**
     * Run a step of the fade to black of a skip on the colours the script holds itself, as the copper list of the
     * scroll, faded with the screen (specs/cinematics.md 4.8: 48 colours in the scroll, with the copper list). None by
     * default.
     */
    default void fadeOut()
    {
        // The colours of the screen alone
    }
}
