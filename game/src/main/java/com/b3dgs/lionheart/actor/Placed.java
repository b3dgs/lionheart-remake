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
    private final int number;
    /** The index of the object in the set of the stage, negative for a place without an object. */
    private final int enemy;
    /** The type: the column {@code tactic} of {@code original/enemies.tsv}, {@link #NO_TYPE} for none. */
    private final int type;
    /** The area that decides its creation. */
    private final PlacedArea area;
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
     * @param number The number of the record in its file, from 1, {@link #NO_RECORD} for a record made by the code.
     * @param enemy The index of the object in the set of the stage, negative for a place without an object.
     * @param type The type, {@link #NO_TYPE} for none.
     * @param area The area that decides its creation.
     * @param attached The number of the record attached to this one, {@link #NO_RECORD} for none.
     * @param delay The initial delay, steps, 0 or more.
     * @param flags The flags.
     * @param params The parameters, copied.
     */
    public Placed(int number,
                  int enemy,
                  int type,
                  PlacedArea area,
                  int attached,
                  int delay,
                  int flags,
                  int[] params)
    {
        super();

        this.number = number;
        this.enemy = enemy;
        this.type = type;
        this.area = area;
        this.attached = attached;
        this.delay = delay;
        this.flags = flags;
        this.params = params.clone();
    }

    /**
     * Create a record made by the code at a place, without area: the record of an explosion, of a part created by an
     * object or of what it launches.
     * 
     * @param type The type.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param flags The flags.
     * @param params The parameters.
     * @return The record.
     */
    public static Placed at(int type, double x, double top, int flags, int... params)
    {
        return new Placed(NO_RECORD, NO_TYPE, type, new PlacedArea(x, top, 0.0, 0.0), NO_RECORD, 0, flags, params);
    }

    /**
     * Get this record at another place of its line, for an object whose place is drawn.
     * 
     * @param left The left of its area, meters.
     * @return The record, the same but for the left of its area.
     */
    public Placed movedTo(double left)
    {
        return new Placed(number,
                          enemy,
                          type,
                          new PlacedArea(left, area.y(), area.width(), area.height()),
                          attached,
                          delay,
                          flags,
                          params);
    }

    /**
     * Get the number of the record in its file.
     * 
     * @return The number, from 1, {@link #NO_RECORD} for a record made by the code.
     */
    public int getRecord()
    {
        return number;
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
        return area.x();
    }

    /**
     * Get the bottom of the area.
     * 
     * @return The bottom, meters, y upwards.
     */
    public double getY()
    {
        return area.y();
    }

    /**
     * Get the top of the area: the y where the object starts.
     * 
     * @return The top, meters, y upwards.
     */
    public double getTop()
    {
        return area.top();
    }

    /**
     * Get the width of the area.
     * 
     * @return The width, meters.
     */
    public double getWidth()
    {
        return area.width();
    }

    /**
     * Get the height of the area.
     * 
     * @return The height, meters.
     */
    public double getHeight()
    {
        return area.height();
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
        return "record " + number
               + " type "
               + type
               + " at "
               + Scale.toPixels(area.x())
               + ","
               + Scale.toPixels(getTop())
               + " params "
               + Arrays.toString(params);
    }
}
