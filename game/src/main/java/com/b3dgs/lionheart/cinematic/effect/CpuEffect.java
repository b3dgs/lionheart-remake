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
package com.b3dgs.lionheart.cinematic.effect;

import java.util.List;

import com.b3dgs.lionengine.render.CpuFilter;
import com.b3dgs.lionengine.render.FilterParameter;

/**
 * The CPU version of an effect: it keeps the values of its parameters, copies the frame, then changes the pixels its
 * effect reaches, with the arithmetic of its fragment shader. Nothing is allocated once created.
 * 
 * <p>
 * An effect runs after a layer, on the frame at its logical size. Given another size for the result (an effect put in
 * the output chain), the frame is only copied to it, each pixel from the nearest one.
 * </p>
 */
abstract class CpuEffect implements CpuFilter
{
    /** The parameters of the effect, after those of every effect. */
    private final List<FilterParameter> extras;
    /** The values of the parameters of the effect. */
    private final double[] values;
    /** The horizontal place of the effect, pixels of the frame. */
    private double originX;
    /** The vertical place of the effect, pixels of the frame from its top. */
    private double originY;
    /** The time, seconds. */
    private double clock;
    /** The strength, from 0 to 1. */
    private double strength;
    /** The frame before the effect, during {@link #apply}. */
    private int[] source;
    /** The frame after the effect, during {@link #apply}. */
    private int[] target;
    /** The width of the frame. */
    private int width;
    /** The height of the frame. */
    private int height;
    /** A number per pixel of the frame, 0 between two frames, {@code null} before it is needed. */
    private double[] sums;

    /**
     * Create the effect, each parameter at its default value.
     * 
     * @param extras The parameters of the effect, after those of every effect.
     */
    CpuEffect(List<FilterParameter> extras)
    {
        super();

        this.extras = extras;
        values = new double[extras.size()];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = extras.get(i).defaultValue();
        }
    }

    /**
     * Change the pixels the effect reaches: read them in {@link #getSource()}, write them in {@link #getTarget()},
     * which holds a copy of the frame.
     */
    abstract void shade();

    /**
     * Get the value of a parameter of the effect.
     * 
     * @param index The index in the parameters of the effect.
     * @return The value.
     */
    final double value(int index)
    {
        return values[index];
    }

    /**
     * Get the horizontal place of the effect.
     * 
     * @return The place, pixels of the frame.
     */
    final double getOriginX()
    {
        return originX;
    }

    /**
     * Get the vertical place of the effect.
     * 
     * @return The place, pixels of the frame from its top.
     */
    final double getOriginY()
    {
        return originY;
    }

    /**
     * Get the time.
     * 
     * @return The time, seconds.
     */
    final double getClock()
    {
        return clock;
    }

    /**
     * Get the strength.
     * 
     * @return The strength, from 0 to 1.
     */
    final double getStrength()
    {
        return strength;
    }

    /**
     * Get the frame before the effect.
     * 
     * @return The pixels, 0xAARRGGBB, row by row from the top.
     */
    final int[] getSource()
    {
        return source;
    }

    /**
     * Get the frame after the effect.
     * 
     * @return The pixels, 0xAARRGGBB, row by row from the top.
     */
    final int[] getTarget()
    {
        return target;
    }

    /**
     * Get the width of the frame.
     * 
     * @return The width, pixels.
     */
    final int getWidth()
    {
        return width;
    }

    /**
     * Get the height of the frame.
     * 
     * @return The height, pixels.
     */
    final int getHeight()
    {
        return height;
    }

    /**
     * Get a number per pixel of the frame, to add up what several shapes give a pixel before it is shaded: all 0, and
     * to leave so.
     * 
     * @return The numbers, row by row from the top, made once for a size of frame.
     */
    final double[] getSums()
    {
        if (sums == null || sums.length != width * height)
        {
            sums = new double[width * height];
        }
        return sums;
    }

    /**
     * Get the first column of the frame that a reach around the place of the effect holds.
     * 
     * @param reach The reach, pixels.
     * @return The column, in the frame.
     */
    final int getLeft(double reach)
    {
        return Math.clamp((long) Math.floor(originX - reach), 0, width);
    }

    /**
     * Get the column after the last of the frame that a reach around the place of the effect holds.
     * 
     * @param reach The reach, pixels.
     * @return The column, in the frame or just after it.
     */
    final int getRight(double reach)
    {
        return Math.clamp((long) Math.ceil(originX + reach), 0, width);
    }

    /**
     * Get the first row of the frame that a reach around the place of the effect holds.
     * 
     * @param reach The reach, pixels.
     * @return The row, in the frame.
     */
    final int getTop(double reach)
    {
        return Math.clamp((long) Math.floor(originY - reach), 0, height);
    }

    /**
     * Get the row after the last of the frame that a reach around the place of the effect holds.
     * 
     * @param reach The reach, pixels.
     * @return The row, in the frame or just after it.
     */
    final int getBottom(double reach)
    {
        return Math.clamp((long) Math.ceil(originY + reach), 0, height);
    }

    @Override
    public final void apply(int[] from, int sourceWidth, int sourceHeight, int[] to, int targetWidth, int targetHeight)
    {
        if (sourceWidth == targetWidth && sourceHeight == targetHeight)
        {
            System.arraycopy(from, 0, to, 0, sourceWidth * sourceHeight);
            if (strength > 0.0)
            {
                source = from;
                target = to;
                width = sourceWidth;
                height = sourceHeight;
                shade();
                source = null;
                target = null;
            }
        }
        else
        {
            for (int y = 0; y < targetHeight; y++)
            {
                final int row = y * sourceHeight / targetHeight * sourceWidth;
                for (int x = 0; x < targetWidth; x++)
                {
                    to[y * targetWidth + x] = from[row + x * sourceWidth / targetWidth];
                }
            }
        }
    }

    @Override
    public final void setParameter(String name, float value)
    {
        if (EffectFilter.ORIGIN_X.name().equals(name))
        {
            originX = value;
        }
        else if (EffectFilter.ORIGIN_Y.name().equals(name))
        {
            originY = value;
        }
        else if (EffectFilter.CLOCK.name().equals(name))
        {
            clock = value;
        }
        else if (EffectFilter.STRENGTH.name().equals(name))
        {
            strength = value;
        }
        else
        {
            for (int i = 0; i < values.length; i++)
            {
                if (extras.get(i).name().equals(name))
                {
                    values[i] = value;
                }
            }
        }
    }
}
