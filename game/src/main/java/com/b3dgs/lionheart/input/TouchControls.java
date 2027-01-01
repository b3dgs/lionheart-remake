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

import java.util.Arrays;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;

/**
 * The touch controls of a player (requirement G6): the touches of his input state held on the pad and the buttons of a
 * {@link TouchLayout} become the actions {@link Actions#LEFT}, {@link Actions#RIGHT}, {@link Actions#UP},
 * {@link Actions#DOWN}, {@link Actions#JUMP}, {@link Actions#ATTACK} and {@link Actions#PAUSE}, added to the actions
 * of his devices with their own presses and releases. Any number of fingers, in the borders beside the frame too.
 * 
 * <p>
 * No finger has to look for a control. The side of the pad is the pad: a thumb that lands beside its circle brings it
 * under itself, and the circle follows a thumb that goes past its edge, until the thumb is lifted. The other side is
 * the buttons: a finger holds the nearer of the jump and the stroke. What a finger plays is told by where it landed.
 * </p>
 * 
 * <p>
 * At each step, after the input state advanced and was captured in a frame: {@link #read(InputState)}, then
 * {@link #merge(ActionFrame)}; the step then runs on the frame. Nothing is allocated per step.
 * </p>
 */
public final class TouchControls
{
    /** What a finger plays: nothing yet. */
    private static final int NONE = 0;
    /** What a finger plays: the pad. */
    private static final int PAD = 1;
    /** What a finger plays: the jump and the stroke. */
    private static final int BUTTONS = 2;
    /** What a finger plays: the pause. */
    private static final int PAUSE = 3;
    /** What a finger plays: nothing until it is lifted. */
    private static final int AWAY = 4;

    /** What each finger plays. */
    private final int[] roles = new int[InputState.POINTERS];
    /** The actions held by touch, by id. */
    private final boolean[] held = new boolean[Actions.LIST.size()];
    /** The actions held by touch at the previous step, by id. */
    private final boolean[] previous = new boolean[Actions.LIST.size()];
    /** The layout. */
    private final TouchLayout layout;
    /** Width of the frame. */
    private int width;
    /** Height of the frame. */
    private int height;
    /** Pixels on the left of the frame that the system keeps for its gestures. */
    private int clearLeft;
    /** Pixels on the right of the frame that the system keeps for its gestures. */
    private int clearRight;
    /** Pixels at the bottom of the frame that the system keeps for its gestures. */
    private int clearBottom;
    /** The finger on the pad, {@code -1} for none. */
    private int padFinger = -1;
    /** The horizontal centre of the pad under its finger. */
    private double heldX;
    /** The vertical centre of the pad under its finger. */
    private double heldY;

    /**
     * Create the controls.
     * 
     * @param layout The layout.
     * @param width The width of the logical frame.
     * @param height The height of the logical frame.
     */
    public TouchControls(TouchLayout layout, int width, int height)
    {
        super();

        this.layout = layout;
        this.width = width;
        this.height = height;
    }

    /**
     * Follow the size of the frame, changed by the zoom of the picture: the controls keep to its edges.
     * 
     * @param frameWidth The width of the logical frame.
     * @param frameHeight The height of the logical frame.
     */
    public void resize(int frameWidth, int frameHeight)
    {
        width = frameWidth;
        height = frameHeight;
    }

    /**
     * Keep the controls clear of what the system takes for its gestures: they are placed in the frame less these
     * parts, as in a smaller one. Nothing by default.
     * 
     * @param left The pixels of the frame taken on the left.
     * @param right The pixels of the frame taken on the right.
     * @param bottom The pixels of the frame taken at the bottom.
     */
    public void keepClear(int left, int right, int bottom)
    {
        clearLeft = left;
        clearRight = right;
        clearBottom = bottom;
    }

    /**
     * Get the layout.
     * 
     * @return The layout.
     */
    public TouchLayout getLayout()
    {
        return layout;
    }

    /**
     * Get the horizontal centre of the pad, under the thumb that holds it.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getPadX()
    {
        return padFinger >= 0 ? heldX : clearLeft + layout.getPadX(width - clearLeft - clearRight);
    }

    /**
     * Get the vertical centre of the pad, under the thumb that holds it.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getPadY()
    {
        return padFinger >= 0 ? heldY : layout.getPadY(height - clearBottom);
    }

    /**
     * Get the horizontal centre of the stroke.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getStrokeX()
    {
        return clearLeft + layout.getStrokeX(width - clearLeft - clearRight);
    }

    /**
     * Get the vertical centre of the stroke.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getStrokeY()
    {
        return layout.getStrokeY(height - clearBottom);
    }

    /**
     * Get the horizontal centre of the jump.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getJumpX()
    {
        return clearLeft + layout.getJumpX(width - clearLeft - clearRight);
    }

    /**
     * Get the vertical centre of the jump.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getJumpY()
    {
        return layout.getJumpY(height - clearBottom);
    }

    /**
     * Get the horizontal centre of the pause.
     * 
     * @return The centre, pixels of the frame.
     */
    public double getPauseX()
    {
        return clearLeft + layout.getPauseX(width - clearLeft - clearRight);
    }

    /**
     * Read the touches of this step, a tap that ended before it included.
     * 
     * @param state The input state of the player, advanced.
     */
    public void read(InputState state)
    {
        System.arraycopy(held, 0, previous, 0, held.length);
        Arrays.fill(held, false);
        state.getTouchAreas().setBorders(true);
        for (int pointer = 0; pointer < InputState.POINTERS; pointer++)
        {
            final boolean landed = state.wasPointerLanded(pointer);
            final boolean touching = state.isPointerTouching(pointer);
            if (landed || !touching)
            {
                leave(pointer);
            }
            if (landed)
            {
                land(pointer, state.getLandingX(pointer), state.getLandingY(pointer));
            }
            else if (touching && roles[pointer] == NONE)
            {
                land(pointer, state.getPointerX(pointer), state.getPointerY(pointer));
            }
            hold(roles[pointer], state.getPointerX(pointer), state.getPointerY(pointer));
            if (!touching)
            {
                leave(pointer);
            }
        }
    }

    /**
     * Forget a finger.
     * 
     * @param pointer The finger.
     */
    private void leave(int pointer)
    {
        roles[pointer] = NONE;
        if (padFinger == pointer)
        {
            padFinger = -1;
        }
    }

    /**
     * Give a finger what it plays until it is lifted, by where it landed.
     * 
     * @param pointer The finger.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     */
    private void land(int pointer, double x, double y)
    {
        if (x >= getPauseX() - TouchLayout.PAUSE && Math.abs(y - TouchLayout.PAUSE_Y) <= TouchLayout.PAUSE)
        {
            roles[pointer] = PAUSE;
        }
        else if (y < TouchLayout.PAUSE_Y)
        {
            roles[pointer] = AWAY;
        }
        else if (x < width / 2.0 == layout.leftHanded())
        {
            roles[pointer] = BUTTONS;
        }
        else
        {
            roles[pointer] = PAD;
            landPad(pointer, x, y);
        }
    }

    /**
     * Put a finger on the pad, in the place of the one that holds it: in the circle drawn it plays at once, beside it
     * the circle comes under it.
     * 
     * @param pointer The finger.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     */
    private void landPad(int pointer, double x, double y)
    {
        if (padFinger >= 0)
        {
            roles[padFinger] = AWAY;
            padFinger = -1;
        }
        final double padX = getPadX();
        final double padY = getPadY();
        final boolean on = Math.hypot(x - padX, y - padY) <= layout.pad() / 2.0 * TouchLayout.REACH;
        heldX = on ? padX : x;
        heldY = on ? padY : y;
        padFinger = pointer;
    }

    /**
     * Hold the actions of what a finger plays.
     * 
     * @param role What it plays.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     */
    private void hold(int role, double x, double y)
    {
        if (role == PAD)
        {
            holdPad(x, y);
        }
        else if (role == BUTTONS)
        {
            final double stroke = Math.hypot(x - getStrokeX(), y - getStrokeY());
            final double jump = Math.hypot(x - getJumpX(), y - getJumpY());
            held[stroke <= jump ? Actions.ATTACK.id() : Actions.JUMP.id()] = true;
        }
        else if (role == PAUSE)
        {
            held[Actions.PAUSE.id()] = true;
        }
    }

    /**
     * Hold the directions of the pad, which follows a finger past its edge: the way back stays as short. A diagonal
     * takes a clear slant, so that a thumb that runs does not crouch.
     * 
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     */
    private void holdPad(double x, double y)
    {
        final double radius = layout.pad() / 2.0;
        final double dx = x - heldX;
        final double dy = y - heldY;
        final double way = Math.hypot(dx, dy);
        if (way > radius)
        {
            heldX = x - dx / way * radius;
            heldY = y - dy / way * radius;
        }
        final double across = Math.max(radius * TouchLayout.DEAD_ZONE, Math.abs(dy) * TouchLayout.SLANT);
        final double along = Math.max(radius * TouchLayout.DEAD_ZONE, Math.abs(dx) * TouchLayout.SLANT);
        held[Actions.LEFT.id()] = dx < -across;
        held[Actions.RIGHT.id()] = dx > across;
        held[Actions.UP.id()] = dy < -along;
        held[Actions.DOWN.id()] = dy > along;
    }

    /**
     * Tell whether an action is held by touch in this step.
     * 
     * @param action The action.
     * @return {@code true} if held.
     */
    public boolean isHeld(Action action)
    {
        return held[action.id()];
    }

    /**
     * Add the actions held by touch to those of the devices.
     * 
     * @param frame The actions of the devices in this step, changed.
     */
    public void merge(ActionFrame frame)
    {
        for (int i = 0; i < Actions.LIST.size(); i++)
        {
            if (held[i] || previous[i])
            {
                merge(frame, Actions.LIST.get(i), held[i], previous[i]);
            }
        }
    }

    /**
     * Add an action held by touch, now or at the previous step, to the one of the devices.
     * 
     * @param frame The actions of the devices.
     * @param action The action.
     * @param touched {@code true} if held by touch now.
     * @param was {@code true} if held by touch at the previous step.
     */
    private static void merge(ActionFrame frame, Action action, boolean touched, boolean was)
    {
        final boolean down = frame.isDown(action);
        final boolean pressed = frame.wasPressed(action) || isEdge(touched, was, down);
        final boolean released = frame.wasReleased(action) && !touched || isEdge(was, touched, down);
        frame.setDigital(action, down || touched, pressed, released);
    }

    /**
     * Tell whether the touch makes an edge that the devices do not hide.
     * 
     * @param now The touch now, held for a press, released for a release.
     * @param before The touch at the previous step.
     * @param device {@code true} if a device holds the action.
     * @return {@code true} for an edge.
     */
    private static boolean isEdge(boolean now, boolean before, boolean device)
    {
        return now && !before && !device;
    }
}
