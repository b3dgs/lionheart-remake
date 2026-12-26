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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link MenuInput}: the actions of the game, never the raw keys, give the presses, the repeat of a held
 * direction, the confirmation, the click and the code to bind.
 */
final class MenuInputTest
{
    /** The state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The input under test. */
    private final MenuInput input = new MenuInput();

    /**
     * Run a step of the state and read it.
     */
    private void step()
    {
        state.advance();
        input.read(state);
    }

    /**
     * Test a press: one step, then nothing while it is held, then the repeat after 20 steps and every 7.
     */
    @Test
    void testPressAndRepeat()
    {
        step();
        assertFalse(input.isRight());

        state.press(Key.RIGHT);
        step();
        assertTrue(input.isRight());
        assertTrue(input.isRightRepeated());
        assertTrue(input.isHeld());
        int repeats = 0;
        for (int i = 1; i < MenuInput.REPEAT_DELAY + 2 * MenuInput.REPEAT_INTERVAL; i++)
        {
            step();
            assertFalse(input.isRight());
            if (input.isRightRepeated())
            {
                repeats++;
                assertEquals(0, (i + 1 - MenuInput.REPEAT_DELAY) % MenuInput.REPEAT_INTERVAL, "step " + i);
            }
        }
        assertEquals(3, repeats);

        state.release(Key.RIGHT);
        step();
        assertFalse(input.isHeld());
        assertFalse(input.isRightRepeated());
    }

    /**
     * Test the directions and the confirmation: jump, attack and pause confirm, escape is back.
     */
    @Test
    void testActions()
    {
        state.press(Key.UP);
        state.press(Key.SPACE);
        step();
        assertTrue(input.isUp());
        assertTrue(input.isConfirm());
        assertFalse(input.isDown());
        assertFalse(input.isBack());
        state.release(Key.UP);
        state.release(Key.SPACE);
        step();

        state.press(Key.ESCAPE);
        step();
        assertTrue(input.isBack());
        assertFalse(input.isConfirm());
    }

    /**
     * Test the code of the button pressed: a key can be bound, a button of the pointer cannot.
     */
    @Test
    void testCode()
    {
        state.press(Key.Q);
        step();
        assertEquals(Key.Q, input.getCode());
        assertTrue(input.isBindable());
        state.release(Key.Q);
        step();
        assertEquals(MenuInput.NO_CODE, input.getCode());
        assertFalse(input.isBindable());

        state.setPointer(0, 12.0, 34.0, true);
        state.press(PointerButton.LEFT);
        step();
        assertTrue(input.isClicked());
        assertEquals(12.0, input.getPointerX(), 0.0);
        assertEquals(34.0, input.getPointerY(), 0.0);
        assertFalse(input.isBindable());
    }

    /**
     * Test a button given to an action while it is held, as in the panel of the keys: it does not act before its next
     * press.
     */
    @Test
    void testRebound()
    {
        step();
        for (final Action action : new Action[]
        {
            Actions.JUMP, Actions.BACK, Actions.DOWN
        })
        {
            state.press(GamepadButton.Y);
            step();
            assertEquals(GamepadButton.Y, input.getCode());
            state.setBindings(LauncherKeys.bind(state.getBindings(), action, GamepadButton.Y));
            for (int i = 0; i < 3; i++)
            {
                step();
                assertFalse(input.isConfirm() || input.isBack() || input.isDown(), action.name());
            }
            state.release(GamepadButton.Y);
            step();
            state.press(GamepadButton.Y);
            step();
            assertTrue(input.isConfirm() || input.isBack() || input.isDown(), action.name());
            state.release(GamepadButton.Y);
            step();
        }
    }

    /**
     * Test the buttons of a gamepad: a button and a trigger can be bound; the left stick moves the cursor and cannot.
     */
    @Test
    void testGamepad()
    {
        state.press(GamepadButton.Y);
        step();
        assertEquals(GamepadButton.Y, input.getCode());
        assertTrue(input.isBindable());
        state.release(GamepadButton.Y);
        state.setAxis(GamepadAxis.RIGHT_TRIGGER, 1.0);
        step();
        assertEquals(GamepadAxis.RIGHT_TRIGGER, input.getCode());
        assertTrue(input.isBindable());
        step();
        assertEquals(MenuInput.NO_CODE, input.getCode(), "held");

        state.setAxis(GamepadAxis.LEFT_Y, 1.0);
        step();
        assertTrue(input.isDown());
        assertFalse(input.isUp());
        assertFalse(input.isBindable());
        state.setAxis(GamepadAxis.LEFT_Y, -1.0);
        step();
        assertTrue(input.isUp());
        assertFalse(input.isDown());
    }

    /**
     * Test a tap shorter than a step: the finger touched and left the screen before the step is read, so the pointer is
     * out of the frame at the place it touched, and the tap is a click all the same.
     */
    @Test
    void testShortTap()
    {
        state.setPointer(0, 12.0, 34.0, true);
        state.press(PointerButton.LEFT);
        state.release(PointerButton.LEFT);
        state.setPointer(0, 12.0, 34.0, false);
        step();

        assertTrue(input.isClicked());
        assertFalse(input.isPointerInside());
        assertEquals(12.0, input.getPointerX(), 0.0);
        assertEquals(34.0, input.getPointerY(), 0.0);

        step();
        assertFalse(input.isClicked());
    }

    /**
     * Test the input set by hand, as the tests of the pages do.
     */
    @Test
    void testBuilders()
    {
        input.press(true, false, false, true).repeat(false, true).act(true, true).click(1.0, 2.0).code(Key.A);

        assertTrue(input.isLeft());
        assertTrue(input.isDown());
        assertTrue(input.isRightRepeated());
        assertTrue(input.isLeftRepeated());
        assertTrue(input.isConfirm());
        assertTrue(input.isBack());
        assertTrue(input.isClicked());
        assertTrue(input.isPointerInside());
        assertEquals(Key.A, input.getCode());
        input.clear();
        assertFalse(input.isLeft());
        assertFalse(input.isClicked());
        assertFalse(input.isPointerInside());
        input.hold(Actions.UP, 3);
        assertTrue(input.isHeld());
    }
}
