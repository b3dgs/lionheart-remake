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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test the clip line of the actors drawn by {@link ActorSprites} (docs/reference/specs/objects-swamp-tower.md, "Type
 * 17: spike": drawn only above the line {@code y} of the record; "Type 24: alien with a tongue": not drawn below the
 * bottom of its area).
 */
final class ActorSpritesTest
{
    /** Height of the picture of the spike, pixels. */
    private static final int SPIKE = 32;
    /** Height of the picture of the alien with a tongue, pixels. */
    private static final int ALIEN = 61;

    /**
     * Test the spike: at its record (pos 0) nothing is shown, at the peep (pos 8) its top 8 lines, risen to its top
     * (pos 32) all its 32 lines.
     */
    @Test
    void testSpike()
    {
        final long line = 100L;
        assertEquals(0, ActorSprites.getShownRows(line, line, SPIKE), "pos 0, hidden in the ground");
        assertEquals(8, ActorSprites.getShownRows(line - 8L, line, SPIKE), "pos 8, peeping");
        assertEquals(SPIKE, ActorSprites.getShownRows(line - 32L, line, SPIKE), "pos 32, risen");
    }

    /**
     * Test the alien: hidden while its top is under the bottom of its area, out when its whole picture is above it,
     * half out on the way; never more lines than its picture.
     */
    @Test
    void testAlien()
    {
        final long bottom = 200L;
        assertEquals(0, ActorSprites.getShownRows(bottom + 7L, bottom, ALIEN), "hidden, all under the line");
        assertEquals(ALIEN, ActorSprites.getShownRows(bottom - 61L, bottom, ALIEN), "out");
        assertEquals(30, ActorSprites.getShownRows(bottom - 30L, bottom, ALIEN), "half out");
        assertEquals(ALIEN, ActorSprites.getShownRows(bottom - 100L, bottom, ALIEN), "never more than the picture");
    }
}
