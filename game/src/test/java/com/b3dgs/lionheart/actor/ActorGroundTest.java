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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Scale;

/**
 * Test the search of the ground of the actors ({@code EnemyGroundCheck}, docs/reference/specs/objects.md): the first
 * cell is the row {@code y >> 4} of the original, so the cell under a start on a cell boundary, and a ground at the
 * bottom of the last cell is not found.
 */
final class ActorGroundTest
{
    /** Precision of a line, meters. */
    private static final double EPSILON = 1.0E-9;
    /** A pixel, meters. */
    private static final double PIXEL = Scale.toMeters(1.0);
    /** The column of the searches, meters. */
    private static final double X = 5.5;

    /**
     * Make a play with the ground of a box from 0 up to a line and a shelf in the cell from 4 to 5 meters.
     * 
     * @param ground The top of the ground, meters.
     * @return The play.
     */
    private static ActorFixture play(double ground)
    {
        final ActorFixture play = new ActorFixture();
        play.solid(0.0, 0.0, 20.0, ground);
        play.solid(0.0, 4.0, 20.0, 0.5);
        return play;
    }

    /**
     * Test the top of the first cell: a line on a cell boundary is in the cell under it, a line a pixel over it in the
     * cell over it, and an error of the sums of the positions does not change the cell.
     */
    @Test
    void testTop()
    {
        assertEquals(4.0, ActorGround.getTop(4.0), EPSILON, "row y >> 4 of the original");
        assertEquals(4.0, ActorGround.getTop(4.0 - PIXEL), EPSILON);
        assertEquals(5.0, ActorGround.getTop(4.0 + PIXEL), EPSILON);
        assertEquals(4.0, ActorGround.getTop(4.0 + 1.0E-9), EPSILON);
        assertEquals(4.0, ActorGround.getTop(4.0 - 1.0E-9), EPSILON);
        assertEquals(-2.0, ActorGround.getTop(-2.0), EPSILON);
    }

    /**
     * Test a search from a cell boundary, as from the feet plus 16 pixels of an actor standing on a cell boundary
     * ({@code GegnerHitCheck} B.3, the walkers, the dropping climber): the shelf in the cell over the start is not seen,
     * the ground under it is; from a pixel higher the shelf is found.
     */
    @Test
    void testStartOnBoundary()
    {
        final ActorGround ground = play(2.0).getActors().getGround();
        assertTrue(ground.find(X, 4.0, 3));
        assertEquals(2.0, ground.getHeight(), EPSILON, "the shelf over the start is not searched");
        assertTrue(ground.find(X, 4.0 + PIXEL, 3));
        assertEquals(4.5, ground.getHeight(), EPSILON, "a pixel higher, its cell is searched");
        assertTrue(ground.find(X, 5.0, 1));
        assertEquals(4.5, ground.getHeight(), EPSILON);
    }

    /**
     * Test that a ground at the bottom of the last cell is the top of the next cell: not found ({@code Shot}, a search
     * of one cell, needs it for its walls); one cell more finds it.
     */
    @Test
    void testBottomOfLastCell()
    {
        final ActorGround ground = play(2.0).getActors().getGround();
        assertFalse(ground.find(X, 3.0, 1));
        assertFalse(ground.isFound());
        assertEquals(Double.NEGATIVE_INFINITY, ground.getHeight());
        assertFalse(ground.find(X, 3.0 - PIXEL, 1), "the same cell");
        assertTrue(ground.find(X, 3.0, 2));
        assertEquals(2.0, ground.getHeight(), EPSILON);
        assertTrue(ground.find(X, 2.0, 1), "the top of the first cell is found");
        assertEquals(2.0, ground.getHeight(), EPSILON);
    }

    /**
     * Test the ground of the ride ({@code realFakeGround}, objects.md, "EnemyGroundCheck", point 4): nothing found, the
     * line is given once the bottom of the last cell searched is under it, not at it.
     */
    @Test
    void testRide()
    {
        final ActorGround ground = new ActorFixture().getActors().getGround();
        ground.setRide(2.0);
        assertTrue(Double.isNaN(ground.findLine(X, 4.0, 2)), "the search ends on the line");
        assertTrue(Double.isNaN(ground.findLine(X, 3.0 + PIXEL, 2)));
        assertEquals(2.0, ground.findLine(X, 3.0, 2), EPSILON, "the search ends under the line");
        ground.setRide(Double.NaN);
        assertTrue(Double.isNaN(ground.findLine(X, 3.0, 2)));
    }

    /**
     * Test the line of the water the objects read: none by default, then the one of the scene at each read.
     */
    @Test
    void testWater()
    {
        final ActorGround ground = new ActorFixture().getActors().getGround();
        assertTrue(Double.isNaN(ground.getWater()));
        final double[] line =
        {
            3.0
        };
        ground.setWater(() -> line[0]);
        assertEquals(3.0, ground.getWater(), EPSILON);
        line[0] = 2.5;
        assertEquals(2.5, ground.getWater(), EPSILON, "read at each step");
    }
}
