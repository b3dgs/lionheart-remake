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
package com.b3dgs.lionheart.view.ambience;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * Things that drift in the {@link Air} at a depth, around the view: one that leaves the box of the largest view and its
 * border of {@value #BORDER} pixels comes back by the other side, elsewhere on it, so none appears nor disappears in
 * the view, wherever the camera goes. Their number does not change.
 */
abstract class DriftField
{
    /** Border around the largest view, pixels. */
    static final int BORDER = 32;

    /** The part of the way of the camera that the depth follows, 1 with the level. */
    private final double depth;
    /** The width of the box, pixels. */
    private final double width;
    /** The height of the box, pixels. */
    private final double height;
    /** The source of the places. */
    private final RandomSource random;
    /** The columns in the air. */
    private final double[] x;
    /** The lines in the air, y downwards. */
    private final double[] y;
    /** The columns in the air at the start of the step. */
    private final double[] previousX;
    /** The lines in the air at the start of the step. */
    private final double[] previousY;
    /** {@code true} once the things are around the view. */
    private boolean filled;

    /**
     * Create the things, none before the first step.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The things by square meter.
     * @param depth The part of the way of the camera that the depth follows, 1 with the level.
     * @param random The source of the places.
     */
    DriftField(AmbienceSetup setup, double density, double depth, RandomSource random)
    {
        super();

        this.depth = depth;
        this.random = random;
        width = setup.width() + 2.0 * BORDER;
        height = setup.height() + 2.0 * BORDER;
        final int count = (int) Math.ceil(density * Scale.toMeters(width) * Scale.toMeters(height));
        x = new double[count];
        y = new double[count];
        previousX = new double[count];
        previousY = new double[count];
    }

    /**
     * Move a thing by one step, with {@link #move(int, double, double)}.
     * 
     * @param air The air.
     * @param index The index of the thing.
     */
    protected abstract void move(Air air, int index);

    /**
     * Choose a thing that comes in the box, out of the view but at the first step.
     * 
     * @param air The air.
     * @param index The index of the thing, already placed.
     */
    protected abstract void enter(Air air, int index);

    /**
     * Move every thing by one step.
     * 
     * @param air The air.
     */
    final void step(Air air)
    {
        final double left = air.getX() * depth - width / 2.0;
        final double top = air.getY() * depth - height / 2.0;
        for (int i = 0; i < x.length; i++)
        {
            if (filled)
            {
                previousX[i] = x[i];
                previousY[i] = y[i];
                move(air, i);
                keepAround(air, i, left, top);
            }
            else
            {
                place(air, i, left + random.nextDouble(0.0, width), top + random.nextDouble(0.0, height));
            }
        }
        filled = true;
    }

    /**
     * Bring a thing that left the box back by the other side.
     * 
     * @param air The air.
     * @param index The index of the thing.
     * @param left The left of the box.
     * @param top The top of the box.
     */
    private void keepAround(Air air, int index, double left, double top)
    {
        final double column = x[index] - left;
        final double line = y[index] - top;
        if (column < 0.0 || column >= width)
        {
            place(air, index, left + floorMod(column, width), top + random.nextDouble(0.0, height));
        }
        else if (line < 0.0 || line >= height)
        {
            place(air, index, left + random.nextDouble(0.0, width), top + floorMod(line, height));
        }
    }

    /**
     * Place a thing that comes in the box.
     * 
     * @param air The air.
     * @param index The index of the thing.
     * @param column Its column in the air.
     * @param line Its line in the air.
     */
    private void place(Air air, int index, double column, double line)
    {
        x[index] = column;
        y[index] = line;
        previousX[index] = column;
        previousY[index] = line;
        enter(air, index);
    }

    /**
     * Get the rest of a division, never negative.
     * 
     * @param value The value.
     * @param size The divisor, positive.
     * @return The rest, from 0 to {@code size}.
     */
    private static double floorMod(double value, double size)
    {
        return value - Math.floor(value / size) * size;
    }

    /**
     * Move a thing.
     * 
     * @param index The index of the thing.
     * @param columns The pixels to the right.
     * @param lines The pixels downwards.
     */
    protected final void move(int index, double columns, double lines)
    {
        x[index] += columns;
        y[index] += lines;
    }

    /**
     * Get the number of things.
     * 
     * @return The number, in the view and around it.
     */
    protected final int getCount()
    {
        return x.length;
    }

    /**
     * Get the column of a thing in the air at the end of the step.
     * 
     * @param index The index of the thing.
     * @return The column.
     */
    protected final double getX(int index)
    {
        return x[index];
    }

    /**
     * Get the line of a thing in the air at the end of the step.
     * 
     * @param index The index of the thing.
     * @return The line, y downwards.
     */
    protected final double getY(int index)
    {
        return y[index];
    }

    /**
     * Get the column where a thing is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The column, pixels from the left of the drawing.
     */
    protected final double getDrawnX(Air air, int index)
    {
        return air.getDrawnX(Scale.interpolate(previousX[index], x[index], air.getAlpha()), depth);
    }

    /**
     * Get the line where a thing is drawn.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the thing.
     * @return The line, pixels from the top of the view.
     */
    protected final double getDrawnY(Air air, int index)
    {
        return air.getDrawnY(Scale.interpolate(previousY[index], y[index], air.getAlpha()), depth);
    }
}
