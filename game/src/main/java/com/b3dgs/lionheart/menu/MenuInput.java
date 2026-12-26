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

import java.util.Arrays;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.GamepadAxis;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionheart.input.Actions;

/**
 * What the player did in a step of a menu, from the actions of the game ({@link Actions}, never a raw key): the
 * presses of the four directions (menu.md, "Input": one item per press), their repeat while held (used by the values
 * that change by steps), the confirmation (the fire of the original), the back action, a click or a touch of the
 * pointer, and the code of the button pressed, for a page that waits for a key to bind.
 * 
 * <p>
 * A menu runs at {@link com.b3dgs.lionheart.core.Scale#RATE} steps per second, the 50 fields of the original. A held
 * direction repeats after {@value #REPEAT_DELAY} steps, then every {@value #REPEAT_INTERVAL} steps, the 7 fields
 * (5 + 2) at which a held stick repeats in the sound test.
 * </p>
 */
public final class MenuInput
{
    /** Steps before a held direction repeats. */
    public static final int REPEAT_DELAY = 20;
    /** Steps between two repeats of a held direction. */
    public static final int REPEAT_INTERVAL = 7;
    /** Value of {@link #getCode()} when no button was pressed. */
    public static final int NO_CODE = InputState.NO_CODE;
    /** Value of {@link #getDigit()} when no digit was typed. */
    public static final int NO_DIGIT = -1;
    /** Value of {@link #getDigit()} when the last digit is erased. */
    public static final int ERASE = -2;
    /** Number of digits. */
    private static final int DIGITS = 10;
    /** Number of directions. */
    private static final int DIRECTIONS = 4;
    /** Index of the pointer of the mouse and of the first finger. */
    private static final int POINTER = 0;

    /** Steps each direction is held, in the order left, right, up, down. */
    private final int[] held = new int[DIRECTIONS];
    /** Press of each direction in this step, in the order left, right, up, down. */
    private final boolean[] pressed = new boolean[DIRECTIONS];
    /** Press or repeat of each direction in this step. */
    private final boolean[] repeated = new boolean[DIRECTIONS];
    /** {@code true} if the confirmation was pressed. */
    private boolean confirm;
    /** {@code true} if the back action was pressed. */
    private boolean back;
    /** {@code true} if the pointer was pressed, on the frame or not any more (a tap shorter than a step). */
    private boolean clicked;
    /** {@code true} if the pointer is on the frame. */
    private boolean pointerInside;
    /** The horizontal place of the pointer, pixels of the frame. */
    private double pointerX;
    /** The vertical place of the pointer, pixels of the frame. */
    private double pointerY;
    /** The bindings of the step before, {@code null} before the first one. */
    private Bindings bindings;
    /** The code of the button pressed. */
    private int code = NO_CODE;

    /**
     * Create an input with nothing pressed.
     */
    public MenuInput()
    {
        super();
    }

    /**
     * Read a step of a player. Call {@link InputState#advance()} first. In the first step of new bindings an action is
     * not pressed by a button that was already held: the one just given to it would act at once.
     * 
     * @param state The state of the player, advanced.
     */
    public void read(InputState state)
    {
        final boolean rebound = bindings != null && !bindings.equals(state.getBindings());
        bindings = state.getBindings();
        step(Actions.LEFT, state, rebound);
        step(Actions.RIGHT, state, rebound);
        step(Actions.UP, state, rebound);
        step(Actions.DOWN, state, rebound);
        confirm = !rebound && isConfirmed(state);
        back = !rebound && state.wasPressed(Actions.BACK);
        code = readCode(state);
        pointerInside = state.isPointerInside(POINTER);
        pointerX = state.getPointerX(POINTER);
        pointerY = state.getPointerY(POINTER);
        clicked = code == PointerButton.LEFT;
    }

    /**
     * Read the button pressed. A trigger of a gamepad is one, pushed half way; a stick is none: it moves, and the
     * player who waits to bind a button may touch it.
     * 
     * @param state The state of the player.
     * @return The code of the button, {@link #NO_CODE} for none.
     */
    private static int readCode(InputState state)
    {
        final int pushed = state.getPushedAxis();
        if (state.getPressedCode() == NO_CODE
            && (pushed == GamepadAxis.LEFT_TRIGGER || pushed == GamepadAxis.RIGHT_TRIGGER))
        {
            return pushed;
        }
        return state.getPressedCode();
    }

    /**
     * Tell if a player confirms.
     * 
     * @param state The state of the player.
     * @return {@code true} if the jump, the stroke or the pause was pressed.
     */
    private static boolean isConfirmed(InputState state)
    {
        return state.wasPressed(Actions.JUMP) || state.wasPressed(Actions.ATTACK) || state.wasPressed(Actions.PAUSE);
    }

    /**
     * Read one direction.
     * 
     * @param action The action of the direction.
     * @param state The state of the player.
     * @param rebound {@code true} in the first step of new bindings, which presses nothing.
     */
    private void step(Action action, InputState state, boolean rebound)
    {
        final int index = action.id();
        pressed[index] = !rebound && state.wasPressed(action);
        if (state.isDown(action))
        {
            held[index]++;
        }
        else
        {
            held[index] = 0;
        }
        repeated[index] = pressed[index] || held[index] >= REPEAT_DELAY
                                            && (held[index] - REPEAT_DELAY) % REPEAT_INTERVAL == 0;
    }

    /**
     * Press nothing: the next step starts clean. A test or a scene that sets the values by hand calls it first.
     * 
     * @return This input.
     */
    MenuInput clear()
    {
        Arrays.fill(pressed, false);
        Arrays.fill(repeated, false);
        Arrays.fill(held, 0);
        confirm = false;
        back = false;
        clicked = false;
        pointerInside = false;
        code = NO_CODE;
        return this;
    }

    /**
     * Set the directions pressed in this step, as a device would (a press is also the first repeat).
     * 
     * @param left {@code true} if left was pressed.
     * @param right {@code true} if right was pressed.
     * @param up {@code true} if up was pressed.
     * @param down {@code true} if down was pressed.
     * @return This input.
     */
    MenuInput press(boolean left, boolean right, boolean up, boolean down)
    {
        pressed[Actions.LEFT.id()] = left;
        pressed[Actions.RIGHT.id()] = right;
        pressed[Actions.UP.id()] = up;
        pressed[Actions.DOWN.id()] = down;
        System.arraycopy(pressed, 0, repeated, 0, pressed.length);
        return this;
    }

    /**
     * Set the repeat of a held direction in this step.
     * 
     * @param left {@code true} if left repeated.
     * @param right {@code true} if right repeated.
     * @return This input.
     */
    MenuInput repeat(boolean left, boolean right)
    {
        repeated[Actions.LEFT.id()] = left || pressed[Actions.LEFT.id()];
        repeated[Actions.RIGHT.id()] = right || pressed[Actions.RIGHT.id()];
        return this;
    }

    /**
     * Set the confirmation and the back action of this step.
     * 
     * @param confirm {@code true} if the confirmation was pressed.
     * @param back {@code true} if the back action was pressed.
     * @return This input.
     */
    MenuInput act(boolean confirm, boolean back)
    {
        this.confirm = confirm;
        this.back = back;
        return this;
    }

    /**
     * Set a press of the pointer in this step.
     * 
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     * @return This input.
     */
    MenuInput click(double x, double y)
    {
        pointerInside = true;
        pointerX = x;
        pointerY = y;
        clicked = true;
        return this;
    }

    /**
     * Set the code of the button pressed in this step.
     * 
     * @param code The code, {@link #NO_CODE} for none.
     * @return This input.
     */
    MenuInput code(int code)
    {
        this.code = code;
        return this;
    }

    /**
     * Tell if left was pressed.
     * 
     * @return {@code true} if left was pressed in this step.
     */
    public boolean isLeft()
    {
        return pressed[Actions.LEFT.id()];
    }

    /**
     * Tell if right was pressed.
     * 
     * @return {@code true} if right was pressed in this step.
     */
    public boolean isRight()
    {
        return pressed[Actions.RIGHT.id()];
    }

    /**
     * Tell if up was pressed.
     * 
     * @return {@code true} if up was pressed in this step.
     */
    public boolean isUp()
    {
        return pressed[Actions.UP.id()];
    }

    /**
     * Tell if down was pressed.
     * 
     * @return {@code true} if down was pressed in this step.
     */
    public boolean isDown()
    {
        return pressed[Actions.DOWN.id()];
    }

    /**
     * Tell if left was pressed or repeated.
     * 
     * @return {@code true} if left acts in this step.
     */
    public boolean isLeftRepeated()
    {
        return repeated[Actions.LEFT.id()];
    }

    /**
     * Tell if right was pressed or repeated.
     * 
     * @return {@code true} if right acts in this step.
     */
    public boolean isRightRepeated()
    {
        return repeated[Actions.RIGHT.id()];
    }

    /**
     * Tell if a direction is held.
     * 
     * @return {@code true} while any of the four directions is down.
     */
    public boolean isHeld()
    {
        for (final int steps : held)
        {
            if (steps > 0)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Hold a direction, as a device would, for the steps of a test.
     * 
     * @param action The action of the direction.
     * @param steps The steps it has been held.
     * @return This input.
     */
    MenuInput hold(Action action, int steps)
    {
        held[action.id()] = steps;
        return this;
    }

    /**
     * Tell if the confirmation was pressed.
     * 
     * @return {@code true} for the fire of the original: jump, attack or pause.
     */
    public boolean isConfirm()
    {
        return confirm;
    }

    /**
     * Tell if the back action was pressed.
     * 
     * @return {@code true} if back was pressed in this step.
     */
    public boolean isBack()
    {
        return back;
    }

    /**
     * Tell if the pointer was pressed. A finger that touched and left the screen inside one step is a press too: the
     * pointer is then {@link #isPointerInside() out of the frame} already, at the place it touched, which says what was
     * pressed.
     * 
     * @return {@code true} for a click of the mouse or the first touch of a finger.
     */
    public boolean isClicked()
    {
        return clicked;
    }

    /**
     * Tell if the pointer is on the frame.
     * 
     * @return {@code true} if the mouse is over the frame or a finger touches it.
     */
    public boolean isPointerInside()
    {
        return pointerInside;
    }

    /**
     * Get the horizontal place of the pointer.
     * 
     * @return The place, pixels of the frame.
     */
    public double getPointerX()
    {
        return pointerX;
    }

    /**
     * Get the vertical place of the pointer.
     * 
     * @return The place, pixels of the frame.
     */
    public double getPointerY()
    {
        return pointerY;
    }

    /**
     * Get the digit typed on the keyboard in this step.
     * 
     * @return The digit, {@link #ERASE} for the key that erases, {@link #NO_DIGIT} for none.
     */
    public int getDigit()
    {
        final int digit;
        if (code >= Key.DIGIT_0 && code < Key.DIGIT_0 + DIGITS)
        {
            digit = code - Key.DIGIT_0;
        }
        else if (code >= Key.NUMPAD_0 && code < Key.NUMPAD_0 + DIGITS)
        {
            digit = code - Key.NUMPAD_0;
        }
        else
        {
            digit = code == Key.BACKSPACE ? ERASE : NO_DIGIT;
        }
        return digit;
    }

    /**
     * Get the code of the button pressed.
     * 
     * @return The code, {@link #NO_CODE} for none.
     */
    public int getCode()
    {
        return code;
    }

    /**
     * Tell if the button pressed can be bound: a key, a button or a trigger of a gamepad, not a button of the pointer.
     * 
     * @return {@code true} if a key, a button or a trigger of a gamepad was pressed.
     */
    public boolean isBindable()
    {
        return InputCodes.isKey(code) || InputCodes.isGamepad(code);
    }
}
