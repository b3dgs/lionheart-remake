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
package com.b3dgs.lionheart.actor;

/**
 * The names of the animations of the original used by the actors (docs/reference/specs/objects.md, "Animation"), in
 * lower case as in the sheets.
 */
public final class Chunks
{
    /** Animation 1: still, or the stars of a pickup. */
    public static final String STAR = "star";
    /** Animation 2: moves. */
    public static final String MOVE = "move";
    /** Animation 3: jumps or falls. */
    public static final String JUMP = "jump";
    /** Animation 6: attacks. */
    public static final String ATCK = "atck";
    /** Animation 9: turns. */
    public static final String TURN = "turn";
    /** Animation 12: warns before a change. */
    public static final String WARN = "warn";
    /** Animation 13: slides. */
    public static final String SLID = "slid";

    /**
     * Private constructor.
     */
    private Chunks()
    {
        throw new UnsupportedOperationException();
    }
}
