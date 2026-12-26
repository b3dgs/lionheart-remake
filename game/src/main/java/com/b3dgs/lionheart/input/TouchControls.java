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
 * {@link Actions#DOWN}, {@link Actions#JUMP} and {@link Actions#ATTACK}, added to the actions of his devices with their
 * own presses and releases. Any number of fingers: each holds what is under it.
 * 
 * <p>
 * At each step, after the input state advanced and was captured in a frame: {@link #read(InputState)}, then
 * {@link #merge(ActionFrame)}; the step then runs on the frame. Nothing is allocated per step.
 * </p>
 */
public final class TouchControls
{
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
     * Get the layout.
     * 
     * @return The layout.
     */
    public TouchLayout getLayout()
    {
        return layout;
    }

    /**
     * Get the width of the frame.
     * 
     * @return The width, pixels.
     */
    public int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height, pixels.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Read the touches of this step.
     * 
     * @param state The input state of the player, advanced.
     */
    public void read(InputState state)
    {
        System.arraycopy(held, 0, previous, 0, held.length);
        Arrays.fill(held, false);
        for (int pointer = 0; pointer < InputState.POINTERS; pointer++)
        {
            if (state.isPointerInside(pointer))
            {
                touch(state.getPointerX(pointer), state.getPointerY(pointer));
            }
        }
    }

    /**
     * Hold what is under a touch.
     * 
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame.
     */
    public void touch(double x, double y)
    {
        final double padRadius = layout.pad() / 2.0;
        final double dx = x - layout.getPadX(width);
        final double dy = y - layout.getPadY(height);
        if (Math.hypot(dx, dy) <= padRadius * TouchLayout.REACH)
        {
            final double dead = padRadius * TouchLayout.DEAD_ZONE;
            held[Actions.LEFT.id()] |= dx < -dead;
            held[Actions.RIGHT.id()] |= dx > dead;
            held[Actions.UP.id()] |= dy < -dead;
            held[Actions.DOWN.id()] |= dy > dead;
            return;
        }
        final double reach = layout.button() / 2.0 * TouchLayout.REACH;
        final double stroke = Math.hypot(x - layout.getStrokeX(width), y - layout.getStrokeY(height));
        final double jump = Math.hypot(x - layout.getJumpX(width), y - layout.getJumpY(height));
        if (stroke <= reach && stroke <= jump)
        {
            held[Actions.ATTACK.id()] = true;
        }
        else if (jump <= reach)
        {
            held[Actions.JUMP.id()] = true;
        }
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
