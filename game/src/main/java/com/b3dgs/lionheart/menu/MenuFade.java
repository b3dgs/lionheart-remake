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

/**
 * The fade of a screen of the menu (menu.md, "Display and palettes"): once per field every component of every colour,
 * of 4 bits, moves by 1 toward its target, so a fade lasts {@value #STEPS} fields since white is in every palette.
 * Step k of a fade up shows min(target, k) in each component, step k of a fade down shows max(0, target - k). The
 * first picture is step 1, one field after the start; the last is the target itself, or black.
 */
public final class MenuFade
{
    /** Number of steps of a fade. */
    public static final int STEPS = 15;
    /** Bits of a component of the colours of the frame. */
    private static final int BYTE = 8;
    /** Mask of a component of the colours of the frame. */
    private static final int BYTE_MASK = 0xFF;
    /** Factor from 4 to 8 bits. */
    private static final int EXPAND = 17;

    /** The state. */
    private State state = State.BLACK;
    /** The step reached in {@link State#UP} and {@link State#DOWN}. */
    private int step;

    /**
     * Create a fade, black.
     */
    public MenuFade()
    {
        super();
    }

    /**
     * Start the fade up from black.
     */
    public void fadeUp()
    {
        state = State.UP;
        step = 0;
    }

    /**
     * Start the fade down from the colours. A black screen stays black (a fade down of black is a field, nothing).
     */
    public void fadeDown()
    {
        if (state == State.BLACK)
        {
            return;
        }
        state = State.DOWN;
        step = 0;
    }

    /**
     * Show the colours at once.
     */
    public void show()
    {
        state = State.SHOWN;
        step = 0;
    }

    /**
     * Go to the next field: the fade of the state moves by one step, and ends after {@value #STEPS}.
     */
    public void step()
    {
        if (state == State.UP)
        {
            step++;
            if (step >= STEPS)
            {
                state = State.SHOWN;
            }
        }
        else if (state == State.DOWN)
        {
            step++;
            if (step >= STEPS)
            {
                state = State.BLACK;
            }
        }
    }

    /**
     * Get the state.
     * 
     * @return The state.
     */
    public State getState()
    {
        return state;
    }

    /**
     * Tell if a fade is running.
     * 
     * @return {@code true} while the colours go up or down.
     */
    public boolean isRunning()
    {
        return state == State.UP || state == State.DOWN;
    }

    /**
     * Get a colour as shown at this moment of the fade.
     * 
     * @param rgb The colour at its value, {@code 0xRRGGBB}, each component a multiple of 17 as the Amiga gives them.
     * @return The colour shown, {@code 0xRRGGBB}.
     */
    public int getColor(int rgb)
    {
        return switch (state)
        {
            case BLACK -> 0;
            case SHOWN -> rgb;
            case UP -> mix(rgb, step, true);
            case DOWN -> mix(rgb, step, false);
        };
    }

    /**
     * Move each component of a colour.
     * 
     * @param rgb The colour at its value.
     * @param step The step of the fade, from 0 to {@value #STEPS}.
     * @param up {@code true} for a fade up, {@code false} for a fade down.
     * @return The colour shown.
     */
    private static int mix(int rgb, int step, boolean up)
    {
        int color = 0;
        for (int shift = BYTE * 2; shift >= 0; shift -= BYTE)
        {
            final int target = (rgb >> shift & BYTE_MASK) / EXPAND;
            color |= component(target, step, up) * EXPAND << shift;
        }
        return color;
    }

    /**
     * Move a component.
     * 
     * @param target The component at its value, from 0 to 15.
     * @param step The step of the fade.
     * @param up {@code true} for a fade up.
     * @return The component shown.
     */
    static int component(int target, int step, boolean up)
    {
        return up ? Math.min(target, step) : Math.max(0, target - step);
    }

    /** The state of the fade. */
    public enum State
    {
        /** Black: nothing is shown. */
        BLACK,
        /** The colours go up to their value. */
        UP,
        /** The colours are at their value. */
        SHOWN,
        /** The colours go down to black. */
        DOWN
    }
}
