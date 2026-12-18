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
package com.b3dgs.lionheart.core;

import com.b3dgs.lionengine.ecs.World;

/**
 * One event of a step, an entry of {@link Events} reused from one step to the next: a listener reads it during its
 * call and never keeps it. The meaning of each field depends on the {@link EventKind}; an unused field is
 * {@link #NONE} or {@link World#NO_OBJECT}.
 */
public final class Event
{
    /** Value of an unused number. */
    public static final int NONE = -1;

    /** The kind. */
    private EventKind kind = EventKind.SOUND;
    /** Index of the player concerned, {@link #NONE} if none. */
    private int player = NONE;
    /** The object at the origin, {@link World#NO_OBJECT} if none. */
    private long source = World.NO_OBJECT;
    /** The object concerned, {@link World#NO_OBJECT} if none. */
    private long target = World.NO_OBJECT;
    /** The number carried by the event. */
    private int value = NONE;
    /** Horizontal place, in meters. */
    private double x;
    /** Vertical place, in meters, y upwards. */
    private double y;

    /**
     * Create an empty entry.
     */
    Event()
    {
        super();
    }

    /**
     * Fill the entry.
     * 
     * @param kind The kind.
     * @param player The index of the player, {@link #NONE} if none.
     * @param source The object at the origin, {@link World#NO_OBJECT} if none.
     * @param target The object concerned, {@link World#NO_OBJECT} if none.
     * @param value The number carried.
     * @param x The horizontal place, in meters.
     * @param y The vertical place, in meters, y upwards.
     */
    void set(EventKind kind, int player, long source, long target, int value, double x, double y)
    {
        this.kind = kind;
        this.player = player;
        this.source = source;
        this.target = target;
        this.value = value;
        this.x = x;
        this.y = y;
    }

    /**
     * Get the kind.
     * 
     * @return The kind.
     */
    public EventKind getKind()
    {
        return kind;
    }

    /**
     * Get the index of the player concerned.
     * 
     * @return The index of the player, {@link #NONE} if none.
     */
    public int getPlayer()
    {
        return player;
    }

    /**
     * Get the object at the origin.
     * 
     * @return The object, {@link World#NO_OBJECT} if none.
     */
    public long getSource()
    {
        return source;
    }

    /**
     * Get the object concerned.
     * 
     * @return The object, {@link World#NO_OBJECT} if none.
     */
    public long getTarget()
    {
        return target;
    }

    /**
     * Get the number carried: the effect of a sound, the strength of a hit, the type of a pickup, the exit of a stage.
     * 
     * @return The number.
     */
    public int getValue()
    {
        return value;
    }

    /**
     * Get the horizontal place.
     * 
     * @return The place in meters.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the vertical place.
     * 
     * @return The place in meters, y upwards.
     */
    public double getY()
    {
        return y;
    }
}
