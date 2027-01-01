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
package com.b3dgs.lionheart.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PointerButton;

/**
 * Test {@link TouchControls} and {@link TouchLayout}: the touches held on the pad and the buttons become actions with
 * their own presses and releases, added to those of the devices.
 */
final class TouchControlsTest
{
    /** Width of the frame. */
    private static final int WIDTH = 320;
    /** Height of the frame. */
    private static final int HEIGHT = 240;

    /** The layout. */
    private final TouchLayout layout = TouchLayout.DEFAULT;
    /** The controls. */
    private final TouchControls controls = new TouchControls(layout, WIDTH, HEIGHT);
    /** The input state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The actions of a step. */
    private final ActionFrame frame = new ActionFrame(Actions.LIST);

    /**
     * Run a step: the touches given, nothing held by the devices.
     * 
     * @param x The places of the touches, horizontal.
     * @param y The places of the touches, vertical.
     */
    private void step(double[] x, double[] y)
    {
        state.getTouchAreas().setBorders(true);
        for (int finger = 0; finger < InputState.POINTERS - 1; finger++)
        {
            // The first pointer is the mouse too, which touches with its button
            final boolean touch = finger < x.length;
            final double placeX = touch ? x[finger] : state.getPointerX(finger + 1);
            final double placeY = touch ? y[finger] : state.getPointerY(finger + 1);
            state.setPointer(finger + 1, placeX, placeY, touch && placeX >= 0.0 && placeX < WIDTH, touch);
        }
        state.advance();
        frame.clear();
        state.capture(frame);
        controls.read(state);
        controls.merge(frame);
    }

    /**
     * Test that the controls stay in the frame, inside its margin, the pad and the buttons on their sides.
     */
    @Test
    void testLayout()
    {
        final double padRadius = layout.pad() / 2.0;
        assertEquals(layout.margin() + padRadius, layout.getPadX(WIDTH));
        assertEquals(HEIGHT - layout.margin() - padRadius, layout.getPadY(HEIGHT));
        assertEquals(WIDTH - layout.margin() - layout.button() / 2.0, layout.getStrokeX(WIDTH));
        assertTrue(layout.getJumpX(WIDTH) < layout.getStrokeX(WIDTH));
        assertTrue(layout.getJumpY(HEIGHT) < layout.getStrokeY(HEIGHT));

        final TouchLayout left = new TouchLayout(layout.pad(), layout.button(), layout.margin(), true);
        assertEquals(WIDTH - layout.getPadX(WIDTH), left.getPadX(WIDTH));
        assertEquals(WIDTH - layout.getStrokeX(WIDTH), left.getStrokeX(WIDTH));
        assertTrue(left.getJumpX(WIDTH) > left.getStrokeX(WIDTH));

        assertThrows(IllegalArgumentException.class, () -> new TouchLayout(TouchLayout.MIN_SIZE - 1, 32, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new TouchLayout(64, 32, -1, false));
    }

    /**
     * Test the directions of the pad, its dead zone and the diagonals.
     */
    @Test
    void testPad()
    {
        final double x = layout.getPadX(WIDTH);
        final double y = layout.getPadY(HEIGHT);
        final double far = layout.pad() / 2.0 * 0.8;

        step(new double[] {x - far}, new double[] {y});
        assertTrue(controls.isHeld(Actions.LEFT));
        assertFalse(controls.isHeld(Actions.RIGHT));
        assertTrue(frame.isDown(Actions.LEFT));
        assertTrue(frame.wasPressed(Actions.LEFT));

        step(new double[] {x + far}, new double[] {y - far});
        assertTrue(frame.isDown(Actions.RIGHT));
        assertTrue(frame.isDown(Actions.UP));
        assertFalse(frame.isDown(Actions.LEFT));
        assertTrue(frame.wasReleased(Actions.LEFT));

        step(new double[0], new double[0]);
        step(new double[] {x + 1.0}, new double[] {y + 1.0});
        assertFalse(frame.isDown(Actions.RIGHT));
        assertFalse(frame.isDown(Actions.DOWN));

        step(new double[] {x}, new double[] {y + far});
        assertTrue(frame.isDown(Actions.DOWN));
    }

    /**
     * Test the pad that comes under a thumb landed beside the frame, follows it past its edge and goes back to its
     * place, and a thumb that runs a little down without a crouch.
     */
    @Test
    void testFloatingPad()
    {
        final double radius = layout.pad() / 2.0;
        final double restX = controls.getPadX();
        step(new double[] {-30.0}, new double[] {100.0});
        assertEquals(-30.0, controls.getPadX());
        assertEquals(100.0, controls.getPadY());
        assertFalse(controls.isHeld(Actions.LEFT));
        assertFalse(controls.isHeld(Actions.RIGHT));

        step(new double[] {-30.0 + 2.0 * radius}, new double[] {100.0});
        assertTrue(controls.isHeld(Actions.RIGHT));
        assertEquals(-30.0 + radius, controls.getPadX(), 1.0E-9);

        step(new double[] {-30.0 + radius * 0.5}, new double[] {100.0});
        assertTrue(controls.isHeld(Actions.LEFT), "The way back");

        step(new double[] {-30.0 + radius * 1.9}, new double[] {100.0 + radius * 0.35});
        assertTrue(controls.isHeld(Actions.RIGHT));
        assertFalse(controls.isHeld(Actions.DOWN));

        step(new double[0], new double[0]);
        assertEquals(restX, controls.getPadX());
        assertFalse(controls.isHeld(Actions.RIGHT));
    }

    /**
     * Test a second thumb that lands on the side of the pad: it takes it, the first one plays nothing any more.
     */
    @Test
    void testSecondThumb()
    {
        step(new double[] {100.0}, new double[] {100.0});
        step(new double[] {100.0, 40.0}, new double[] {100.0, 90.0});
        assertEquals(40.0, controls.getPadX());
        step(new double[] {130.0, 40.0}, new double[] {100.0, 90.0});
        assertFalse(controls.isHeld(Actions.RIGHT));
        step(new double[] {130.0, 10.0}, new double[] {100.0, 90.0});
        assertTrue(controls.isHeld(Actions.LEFT));
    }

    /**
     * Test the side of the buttons: the nearer one is held from anywhere, the border beside the frame included, and a
     * finger that slides goes from one to the other.
     */
    @Test
    void testNearerButton()
    {
        step(new double[] {WIDTH + 30.0}, new double[] {150.0});
        assertTrue(controls.isHeld(Actions.ATTACK));
        assertFalse(controls.isHeld(Actions.JUMP));
        step(new double[] {WIDTH / 2.0 + 20.0}, new double[] {150.0});
        assertTrue(controls.isHeld(Actions.JUMP));
        assertFalse(controls.isHeld(Actions.ATTACK));
    }

    /**
     * Test the pause: at the right for both hands, pressed once by a finger, apart from the other controls.
     */
    @Test
    void testPause()
    {
        assertEquals(WIDTH - layout.margin() - TouchLayout.PAUSE / 2.0, layout.getPauseX(WIDTH));
        step(new double[] {controls.getPauseX()}, new double[] {TouchLayout.PAUSE_Y});
        assertTrue(frame.wasPressed(Actions.PAUSE));
        assertFalse(frame.isDown(Actions.JUMP));
        assertFalse(frame.isDown(Actions.ATTACK));
        step(new double[] {controls.getPauseX()}, new double[] {TouchLayout.PAUSE_Y});
        assertFalse(frame.wasPressed(Actions.PAUSE));
        step(new double[0], new double[0]);
        assertTrue(frame.wasReleased(Actions.PAUSE));
    }

    /**
     * Test a tap shorter than a step: pressed in one step, released in the next one.
     */
    @Test
    void testShortTap()
    {
        state.setPointer(0, controls.getPauseX(), TouchLayout.PAUSE_Y, true);
        state.press(PointerButton.LEFT);
        state.release(PointerButton.LEFT);
        state.setPointer(0, controls.getPauseX(), TouchLayout.PAUSE_Y, false);
        state.advance();
        frame.clear();
        state.capture(frame);
        controls.read(state);
        controls.merge(frame);
        assertTrue(frame.wasPressed(Actions.PAUSE));
        step(new double[0], new double[0]);
        assertTrue(frame.wasReleased(Actions.PAUSE));
        assertFalse(frame.isDown(Actions.PAUSE));
    }

    /**
     * Test the buttons: several fingers, each holds what is under it; a press is seen once.
     */
    @Test
    void testButtons()
    {
        final double[] x =
        {
            layout.getStrokeX(WIDTH), layout.getJumpX(WIDTH), layout.getPadX(WIDTH) + layout.pad() / 2.5
        };
        final double[] y =
        {
            layout.getStrokeY(HEIGHT), layout.getJumpY(HEIGHT), layout.getPadY(HEIGHT)
        };

        step(x, y);
        assertTrue(frame.wasPressed(Actions.ATTACK));
        assertTrue(frame.wasPressed(Actions.JUMP));
        assertTrue(frame.isDown(Actions.RIGHT));

        step(x, y);
        assertTrue(frame.isDown(Actions.ATTACK));
        assertFalse(frame.wasPressed(Actions.ATTACK));

        step(new double[0], new double[0]);
        assertFalse(frame.isDown(Actions.ATTACK));
        assertTrue(frame.wasReleased(Actions.ATTACK));
        assertTrue(frame.wasReleased(Actions.JUMP));

        step(new double[] {WIDTH / 2.0}, new double[] {TouchLayout.PAUSE_Y - 1.0});
        for (final Action action : Actions.LIST)
        {
            assertFalse(frame.isDown(action), action.toString());
        }
    }

    /**
     * Test that the touch and a device holding the same action make one press and one release.
     */
    @Test
    void testWithDevice()
    {
        final double[] x =
        {
            layout.getStrokeX(WIDTH)
        };
        final double[] y =
        {
            layout.getStrokeY(HEIGHT)
        };
        step(x, y);

        frame.clear();
        frame.setDigital(Actions.ATTACK, true, true, false);
        controls.read(state);
        controls.merge(frame);
        assertTrue(frame.isDown(Actions.ATTACK));

        frame.clear();
        frame.setDigital(Actions.ATTACK, true, false, false);
        state.setPointer(1, 0.0, 0.0, false);
        state.advance();
        controls.read(state);
        controls.merge(frame);
        assertTrue(frame.isDown(Actions.ATTACK));
        assertFalse(frame.wasReleased(Actions.ATTACK));
    }
}
