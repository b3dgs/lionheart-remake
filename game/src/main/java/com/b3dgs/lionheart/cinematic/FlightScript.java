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
 * The dragon takes off from the castle (specs/cinematics.md 5, {@code flightLoop 0046C-0051E}): one pass per frame,
 * pass p shown at the frame of pass 0 + p from pass 6, the passes before it the same still picture.
 * 
 * <p>
 * Pictures: the castle, the ride. Tables: {@code flight} (frame of pass 0, x and y of the ride in sixteenths of a
 * pixel of the castle, passes between two rows, left of the view), {@code rows} (picture, change of the speed x, of
 * the speed y, by three; a negative picture ends the flight).
 * </p>
 * 
 * <p>
 * Effects of the remake: {@code wind} and its {@code gusts}, over the castle and behind the ride
 * ({@link SceneEffects}).
 * </p>
 */
final class FlightScript implements Script
{
    /** Shift from sixteenths to pixels. */
    private static final int SIXTEENTHS = 4;
    /** Numbers of a row. */
    private static final int ROW = 3;
    /** Index of the left of the view in the flight. */
    private static final int VIEW = 4;
    /** Table of the flight. */
    private static final String FLIGHT = "flight";

    /** The scene. */
    private final ScriptContext context;
    /** The rows. */
    private final int[] rows;
    /** The x of the ride, sixteenths. */
    private int x;
    /** The y of the ride, sixteenths. */
    private int y;
    /** The speed x, sixteenths per pass. */
    private int speedX;
    /** The speed y, sixteenths per pass. */
    private int speedY;
    /** The picture of the ride. */
    private int picture;
    /** The passes run. */
    private int run;
    /** {@code true} once the end of the rows is read. */
    private boolean ended;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    FlightScript(ScriptContext context)
    {
        super();

        this.context = context;
        rows = context.scene().table("rows");
        x = context.scene().value(FLIGHT, 1);
        y = context.scene().value(FLIGHT, 2);
    }

    /**
     * Run a pass after its drawing: move, then read a row at each period.
     * 
     * @param p The pass, from 1.
     */
    private void run(int p)
    {
        x += speedX;
        y += speedY;
        final int period = context.scene().value(FLIGHT, 3);
        if (p % period == 0)
        {
            final int row = (p / period - 1) * ROW;
            if (row >= rows.length || rows[row] < 0)
            {
                ended = true;
            }
            else
            {
                picture = rows[row];
                speedX += rows[row + 1];
                speedY += rows[row + 2];
            }
        }
    }

    @Override
    public void step(int frame)
    {
        final int shown = Math.max(1, frame - context.scene().value(FLIGHT, 0));
        while (!ended && run < shown - 1)
        {
            run++;
            run(run);
        }
    }

    /**
     * Get the picture of the ride.
     * 
     * @return The picture, -1 once the flight ended.
     */
    int getPicture()
    {
        return ended ? -1 : picture;
    }

    /**
     * Get the x of the ride.
     * 
     * @return The left, pixels of the castle.
     */
    int getX()
    {
        return x >> SIXTEENTHS;
    }

    /**
     * Get the y of the ride.
     * 
     * @return The top, pixels of the castle.
     */
    int getY()
    {
        return y >> SIXTEENTHS;
    }

    @Override
    public void draw(Shot shot)
    {
        final int view = context.scene().value(FLIGHT, VIEW);
        final Picture castle = context.picture(0);
        shot.add(Draw.of(castle, 0, 0, 0).source(view, 0, castle.width() - view, castle.height()));
        if (!ended)
        {
            SceneEffects.addWind(shot, context, getX() - view, getY(), run);
            shot.add(Draw.of(context.picture(1), picture, getX() - view, getY()));
        }
    }
}
