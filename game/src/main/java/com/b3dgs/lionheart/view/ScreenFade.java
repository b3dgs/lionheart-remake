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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * The fade of the whole frame to black and back (docs/remake/screen-fade.md): a black rectangle over the whole
 * logical frame, drawn last, whose opacity alone changes. The scene under it is drawn at its colours. A fade runs by
 * steps, one per field: it has a number of levels, and each level lasts a number of fields; the opacity at level k of
 * n is k / n of the way. A fade starts from the opacity it finds: a fade down of a black frame is nothing, a fade up of
 * a shown frame too. The first level is reached at the first {@link #step()} after the start.
 * 
 * <p>
 * The black is the one white pixel of the {@link Shapes} of the caller, tinted and stretched over the frame: one entry,
 * the same on every renderer, with no texture of the size of the frame to make again when the frame changes.
 * </p>
 */
public final class ScreenFade
{
    /** Levels of a fade of the menus: the 15 levels of a colour component of the original, one per field. */
    public static final int LEVELS = 15;
    /** Layer of the black: above every drawing of a scene, under the debug overlay. */
    public static final int LAYER = Integer.MAX_VALUE - 1;
    /** Bits of the alpha of a colour. */
    private static final int ALPHA = 24;
    /** Largest alpha. */
    private static final int OPAQUE = 0xFF;

    /** The state. */
    private State state;
    /** The opacity at the start of the running fade. */
    private double from;
    /** The levels of the running fade. */
    private int levels = 1;
    /** The fields of a level of the running fade. */
    private int fields = 1;
    /** The fields since the start of the running fade. */
    private int time;

    /**
     * Create a fade, black.
     */
    public ScreenFade()
    {
        this(State.BLACK);
    }

    /**
     * Create a fade.
     * 
     * @param state The first state, {@link State#BLACK} or {@link State#SHOWN}.
     * @throws IllegalArgumentException If the state is a running fade.
     */
    public ScreenFade(State state)
    {
        super();

        if (state == State.UP || state == State.DOWN)
        {
            throw new IllegalArgumentException("A fade starts black or shown: " + state);
        }
        this.state = state;
        from = state == State.BLACK ? 1.0 : 0.0;
    }

    /**
     * Start the fade up of the menus: {@value #LEVELS} levels of one field.
     */
    public void fadeUp()
    {
        fadeUp(LEVELS, 1);
    }

    /**
     * Start the fade down of the menus: {@value #LEVELS} levels of one field.
     */
    public void fadeDown()
    {
        fadeDown(LEVELS, 1);
    }

    /**
     * Start a fade up, from the opacity of this moment to none.
     * 
     * @param levels The levels of the fade, at least 1.
     * @param fields The fields of a level, at least 1.
     * @throws IllegalArgumentException If a count is below 1.
     */
    public void fadeUp(int levels, int fields)
    {
        start(State.UP, levels, fields);
    }

    /**
     * Start a fade down, from the opacity of this moment to black. A black frame stays black: the fade is nothing.
     * 
     * @param levels The levels of the fade, at least 1.
     * @param fields The fields of a level, at least 1.
     * @throws IllegalArgumentException If a count is below 1.
     */
    public void fadeDown(int levels, int fields)
    {
        if (state != State.BLACK)
        {
            start(State.DOWN, levels, fields);
        }
    }

    /**
     * Show the frame at once.
     */
    public void show()
    {
        state = State.SHOWN;
        from = 0.0;
    }

    /**
     * Make the frame black at once.
     */
    public void hide()
    {
        state = State.BLACK;
        from = 1.0;
    }

    /**
     * Start a fade.
     * 
     * @param direction {@link State#UP} or {@link State#DOWN}.
     * @param levels The levels of the fade, at least 1.
     * @param fields The fields of a level, at least 1.
     * @throws IllegalArgumentException If a count is below 1.
     */
    private void start(State direction, int levels, int fields)
    {
        if (levels < 1 || fields < 1)
        {
            throw new IllegalArgumentException("Levels and fields of a fade: " + levels + ", " + fields);
        }
        from = getOpacity();
        state = direction;
        this.levels = levels;
        this.fields = fields;
        time = 0;
    }

    /**
     * Go to the next field: a running fade reaches its next level at the first field of that level, and ends at its
     * last level.
     */
    public void step()
    {
        if (isRunning())
        {
            time++;
            if (getLevel() >= levels)
            {
                state = state == State.UP ? State.SHOWN : State.BLACK;
                from = state == State.BLACK ? 1.0 : 0.0;
            }
        }
    }

    /**
     * Get the level reached by the running fade.
     * 
     * @return The level, from 0 to the levels of the fade.
     */
    private int getLevel()
    {
        return Math.min(levels, (time + fields - 1) / fields);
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
     * @return {@code true} while the frame goes up or down.
     */
    public boolean isRunning()
    {
        return state == State.UP || state == State.DOWN;
    }

    /**
     * Get the opacity of the black at this moment.
     * 
     * @return The opacity, from 0 (the frame shown) to 1 (black).
     */
    public double getOpacity()
    {
        return switch (state)
        {
            case BLACK -> 1.0;
            case SHOWN -> 0.0;
            case UP -> from * (1.0 - getLevel() / (double) levels);
            case DOWN -> from + (1.0 - from) * getLevel() / levels;
        };
    }

    /**
     * Draw the black over the whole logical frame, last, at the opacity of this moment. Nothing is added when the
     * frame is shown.
     * 
     * @param commands The frame to draw in.
     * @param shapes The shapes that draw the rectangle; their style is kept.
     */
    public void render(CommandBuffer commands, Shapes shapes)
    {
        render(commands, shapes, getOpacity());
    }

    /**
     * Draw a black over the whole logical frame, last, at an opacity. Nothing is added at opacity 0.
     * 
     * @param commands The frame to draw in.
     * @param shapes The shapes that draw the rectangle; their style is kept.
     * @param opacity The opacity, from 0 to 1.
     */
    public static void render(CommandBuffer commands, Shapes shapes, double opacity)
    {
        final int alpha = (int) Math.round(Math.clamp(opacity, 0.0, 1.0) * OPAQUE);
        if (alpha > 0)
        {
            final int color = shapes.getColor();
            final int layer = shapes.getLayer();
            shapes.color(alpha << ALPHA)
                  .layer(LAYER)
                  .fillRectangle(commands, 0.0F, 0.0F, commands.getLogicalWidth(), commands.getLogicalHeight());
            shapes.color(color).layer(layer);
        }
    }

    /** The state of the fade. */
    public enum State
    {
        /** Black: nothing is seen. */
        BLACK,
        /** The black goes away. */
        UP,
        /** The frame is seen. */
        SHOWN,
        /** The black comes. */
        DOWN
    }
}
