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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionheart.sound.Track;

/**
 * The end of the boss part: the amulet, the pose of the victory and the jingle.
 */
final class BossVictory
{
    /** {@code true} once the amulet is picked up, until the rules take it. */
    boolean amulet;
    /** Length of the pose of the end asked for ({@code happyRequest}), -1 before. */
    int request = -1;
    /** Steps of the pose of the end left, -1 before it starts. */
    int happy = -1;
    /** The stage ended by the victory. */
    boolean ended;
    /** The jingle asked for and not yet played, {@code null} for none. */
    Track song;

    /**
     * Create the state of the start.
     */
    BossVictory()
    {
        super();
    }
}
