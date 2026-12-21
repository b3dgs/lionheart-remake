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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.platform.PointerCapture;
import com.b3dgs.lionengine.platform.PresentationGeometry;

/**
 * Test the mouse held in the window while the hero flies by the mouse in the cheat mode (owner, 2026-12-21): asked on
 * a change only, the motions before a hold dropped, the motions in pixels of the frame.
 */
final class PlayPointerTest
{
    /** Precision of a motion, pixels. */
    private static final double PRECISION = 1.0E-9;

    /**
     * A capture that records its requests and gives the motions set.
     */
    private static final class Capture implements PointerCapture
    {
        /** The pointer is held. */
        private boolean captured;
        /** Number of requests. */
        private int requests;
        /** Horizontal motion to take, pixels of the device. */
        private double motionX;
        /** Vertical motion to take, pixels of the device. */
        private double motionY;

        /**
         * Create the capture.
         */
        Capture()
        {
            super();
        }

        /**
         * Move the mouse.
         * 
         * @param x The horizontal motion, pixels of the device.
         * @param y The vertical motion, pixels of the device.
         */
        void move(double x, double y)
        {
            motionX += x;
            motionY += y;
        }

        @Override
        public void setCaptured(boolean held)
        {
            captured = held;
            requests++;
        }

        @Override
        public boolean isCaptured()
        {
            return captured;
        }

        @Override
        public double takeMotionX()
        {
            final double taken = motionX;
            motionX = 0.0;
            return taken;
        }

        @Override
        public double takeMotionY()
        {
            final double taken = motionY;
            motionY = 0.0;
            return taken;
        }
    }

    /**
     * Test the hold, the release and the motions scaled to the frame.
     */
    @Test
    void testHold()
    {
        final Capture capture = new Capture();
        final PlayPointer pointer = new PlayPointer(capture, () -> new PresentationGeometry(0, 0, 960, 720, 3.0, 3.0));
        capture.move(30.0, 30.0);
        pointer.hold(true);
        assertTrue(pointer.isHeld());
        pointer.hold(true);
        assertEquals(1, capture.requests, "asked on a change only");
        assertEquals(0.0, pointer.takeX(), PRECISION, "the motions before the hold dropped");
        assertEquals(0.0, pointer.takeY(), PRECISION);
        capture.move(6.0, -9.0);
        assertEquals(2.0, pointer.takeX(), PRECISION);
        assertEquals(-3.0, pointer.takeY(), PRECISION);
        pointer.hold(false);
        assertFalse(pointer.isHeld());
        assertEquals(2, capture.requests);
    }
}
