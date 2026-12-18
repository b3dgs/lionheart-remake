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
package com.b3dgs.lionheart.actor;

import java.util.Arrays;

import com.b3dgs.lionheart.core.Scale;

/**
 * A placed record of a stage, an entry of {@code placement.json} ({@link PlacementFile}): where an actor is created,
 * the area that decides its creation, its attached record, its initial delay, its flags and its parameters
 * (docs/reference/specs/objects.md, "Record").
 * 
 * <p>
 * Units: the area in meters from the bottom left of the level, y upwards, its bottom left corner and its size; the
 * object starts at the top left corner of the area, the {@code x}, {@code y} of the record of the original. The delay
 * in seconds. The flags and the parameters as written by the original.
 */
public final class Placed
{
    /** Flag: not created again from the level, set by a creation from the level, ignored in the file. */
    public static final int ALREADY_INITIALIZED = 1 << 15;
    /** Flag: removed later, from the small window of removal. Wins over {@link #LARGE_WINDOW}. */
    public static final int SMALL_WINDOW = 1 << 14;
    /** Flag: removed much later, from the large window of removal. */
    public static final int LARGE_WINDOW = 1 << 13;
    /** Flag: drawn as a full rectangle, without its mask. */
    public static final int BLOCKED = 1 << 12;
    /** Flag: wants to be drawn among the objects in front. */
    public static final int FORE_ENEMY = 1 << 11;
    /** Flag: never created from the level, only by a generator. */
    public static final int GENERATED_ONLY = 1 << 10;
    /** Flag: its last animation has begun. */
    public static final int DEAD = 1 << 9;
    /** Flag: when it is removed for its distance it does not come back. */
    public static final int INIT_ONLY_ONCE = 1 << 8;
    /** Number of a record that is none. */
    public static final int NO_RECORD = 0;
    /** Type of a place without an object. */
    public static final int NO_TYPE = -1;

    /** The number of the record in its file, from 1, {@link #NO_RECORD} for a record made by the code. */
    private final int record;
    /** The index of the object in the set of the stage, negative for a place without an object. */
    private final int enemy;
    /** The type: the column {@code tactic} of {@code original/enemies.tsv}, {@link #NO_TYPE} for none. */
    private final int type;
    /** Left of the area, meters. */
    private final double x;
    /** Bottom of the area, meters, y upwards. */
    private final double y;
    /** Width of the area, meters. */
    private final double width;
    /** Height of the area, meters. */
    private final double height;
    /** The number of the record attached to this one, {@link #NO_RECORD} for none. */
    private final int attached;
    /** The initial delay, steps. */
    private final int delay;
    /** The flags. */
    private final int flags;
    /** The parameters. */
    private final int[] params;

    /**
     * Create a record.
     * 
     * @param record The number of the record in its file, from 1, {@link #NO_RECORD} for a record made by the code.
     * @param enemy The index of the object in the set of the stage, negative for a place without an object.
     * @param type The type, {@link #NO_TYPE} for none.
     * @param x The left of the area, meters.
     * @param y The bottom of the area, meters, y upwards.
     * @param width The width of the area, meters.
     * @param height The height of the area, meters.
     * @param attached The number of the record attached to this one, {@link #NO_RECORD} for none.
     * @param delay The initial delay, steps, 0 or more.
     * @param flags The flags.
     * @param params The parameters, copied.
     */
    public Placed(int record,
                  int enemy,
                  int type,
                  double x,
                  double y,
                  double width,
                  double height,
                  int attached,
                  int delay,
                  int flags,
                  int[] params)
    {
        super();

        this.record = record;
        this.enemy = enemy;
        this.type = type;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.attached = attached;
        this.delay = delay;
        this.flags = flags;
        this.params = params.clone();
    }

    /**
     * Create a record made by the code at a place, without area, flag or parameter: the record of an explosion or of
     * a part created by an object.
     * 
     * @param type The type.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param params The parameters.
     * @return The record.
     */
    public static Placed at(int type, double x, double top, int... params)
    {
        return new Placed(NO_RECORD, NO_TYPE, type, x, top, 0.0, 0.0, NO_RECORD, 0, 0, params);
    }

    /**
     * Get the number of the record in its file.
     * 
     * @return The number, from 1, {@link #NO_RECORD} for a record made by the code.
     */
    public int getRecord()
    {
        return record;
    }

    /**
     * Get the index of the object in the set of the stage.
     * 
     * @return The index, negative for a place without an object.
     */
    public int getEnemy()
    {
        return enemy;
    }

    /**
     * Get the type.
     * 
     * @return The type, {@link #NO_TYPE} for a place without an object.
     */
    public int getType()
    {
        return type;
    }

    /**
     * Get the left of the area: the x where the object starts.
     * 
     * @return The left, meters.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the bottom of the area.
     * 
     * @return The bottom, meters, y upwards.
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get the top of the area: the y where the object starts.
     * 
     * @return The top, meters, y upwards.
     */
    public double getTop()
    {
        return y + height;
    }

    /**
     * Get the width of the area.
     * 
     * @return The width, meters.
     */
    public double getWidth()
    {
        return width;
    }

    /**
     * Get the height of the area.
     * 
     * @return The height, meters.
     */
    public double getHeight()
    {
        return height;
    }

    /**
     * Get the number of the record attached to this one.
     * 
     * @return The number, {@link #NO_RECORD} for none.
     */
    public int getAttached()
    {
        return attached;
    }

    /**
     * Get the initial delay.
     * 
     * @return The delay, steps.
     */
    public int getDelay()
    {
        return delay;
    }

    /**
     * Get the flags.
     * 
     * @return The flags, bits 0 to 7 own to the type.
     */
    public int getFlags()
    {
        return flags;
    }

    /**
     * Tell if a flag is set.
     * 
     * @param flag The flag, a bit.
     * @return {@code true} if it is set.
     */
    public boolean hasFlag(int flag)
    {
        return (flags & flag) != 0;
    }

    /**
     * Get the number of parameters.
     * 
     * @return The number.
     */
    public int getParamCount()
    {
        return params.length;
    }

    /**
     * Get a parameter, counted from 1 as in the specs.
     * 
     * @param number The number of the parameter, from 1.
     * @return The value, 0 when the record has fewer parameters.
     */
    public int getParam(int number)
    {
        if (number >= 1 && number <= params.length)
        {
            return params[number - 1];
        }
        return 0;
    }

    /**
     * Tell if the record has an object.
     * 
     * @return {@code true} if it has a type.
     */
    public boolean hasObject()
    {
        return type != NO_TYPE && enemy >= 0;
    }

    @Override
    public String toString()
    {
        return "record " + record
               + " type "
               + type
               + " at "
               + Scale.toPixels(x)
               + ","
               + Scale.toPixels(getTop())
               + " params "
               + Arrays.toString(params);
    }
}
