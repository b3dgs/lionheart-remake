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
package com.b3dgs.lionheart.cinematic;

/**
 * A picture that moves by its speed and slows down past a line, in sixteenths of a pixel: the hero seen from the
 * back enters the first part of the intro (specs/cinematics.md 4.5). Pass p is shown at the first frame of the scene
 * + p - 1; the last one is held.
 * 
 * <p>
 * Pictures: the one that moves. Tables: {@code walk} (x, y, speed x, speed y, line below which it slows down, line
 * where it stops; each speed subtracted, each loses an eighth of itself past the line).
 * </p>
 */
final class WalkScript implements Script
{
    /** Shift from sixteenths to pixels. */
    private static final int SIXTEENTHS = 4;
    /** Shift of the slowing: an eighth. */
    private static final int EIGHTH = 3;
    /** Index of the speed y in the walk. */
    private static final int SPEED_Y = 3;
    /** Index of the line of the slowing in the walk. */
    private static final int SLOW = 4;
    /** Index of the line of the end in the walk. */
    private static final int END = 5;
    /** Table of the walk. */
    private static final String WALK = "walk";

    /** The scene. */
    private final ScriptContext context;
    /** Horizontal position, sixteenths. */
    private int x;
    /** Vertical position, sixteenths. */
    private int y;
    /** Horizontal speed, sixteenths per pass. */
    private int vx;
    /** Vertical speed, sixteenths per pass. */
    private int vy;
    /** The pass shown, from 1. */
    private int pass = 1;
    /** {@code true} when the last pass is shown. */
    private boolean ended;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    WalkScript(ScriptContext context)
    {
        super();

        this.context = context;
        x = context.scene().value(WALK, 0);
        y = context.scene().value(WALK, 1);
        vx = context.scene().value(WALK, 2);
        vy = context.scene().value(WALK, SPEED_Y);
    }

    @Override
    public void step(int frame)
    {
        final int shown = frame - context.scene().first() + 1;
        while (!ended && pass < shown)
        {
            final int nx = x - vx;
            final int ny = y - vy;
            if (ny <= context.scene().value(WALK, SLOW))
            {
                vx -= vx >> EIGHTH;
                vy -= vy >> EIGHTH;
            }
            if (ny < context.scene().value(WALK, END))
            {
                ended = true;
            }
            else
            {
                x = nx;
                y = ny;
                pass++;
            }
        }
    }

    /**
     * Get the pass shown.
     * 
     * @return The pass, from 1.
     */
    int getPass()
    {
        return pass;
    }

    /**
     * Get the horizontal position shown.
     * 
     * @return The left, pixels.
     */
    int getX()
    {
        return x >> SIXTEENTHS;
    }

    /**
     * Get the vertical position shown.
     * 
     * @return The top, pixels.
     */
    int getY()
    {
        return y >> SIXTEENTHS;
    }

    @Override
    public void draw(Shot shot)
    {
        shot.add(Draw.of(context.picture(0), 0, getX(), getY()));
    }
}
