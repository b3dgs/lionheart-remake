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
package com.b3dgs.lionheart.actor.flyer;

import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * The line of a flyer between its start and its target (docs/reference/specs/objects-swamp-tower.md, "Type 23:
 * straight flyer", initialisation and point 3): the stored speeds towards the target, and the turn once a goal is
 * passed. Whole pixels, x to the right, y downwards from the bottom of the level.
 */
final class Line
{
    /** Shift of the speed ({@code << 8}). */
    private static final int SPEED_SHIFT = 8;
    /** Factor of the speed parameter: 16 is 1 pixel per step. */
    private static final int SPEED_FACTOR = 16;

    /** Stored speed x, 16.16, positive to the left. */
    private int speedX;
    /** Stored speed y, 16.16, positive upwards. */
    private int speedY;
    /** Start x, pixels. */
    private int startX;
    /** Start y, pixels, downwards. */
    private int startY;
    /** Target x, pixels. */
    private int targetX;
    /** Target y, pixels, downwards. */
    private int targetY;
    /** {@code true} while the goal is the target, {@code false} on the way back. */
    private boolean toTarget = true;

    /**
     * Get the whole part of the square root ({@code root}, objects-swamp-tower.md, "Root and sine").
     * 
     * @param value The value, 0 or more.
     * @return The root.
     */
    static int root(long value)
    {
        long root = (long) Math.sqrt((double) value);
        while (root * root > value)
        {
            root--;
        }
        while ((root + 1) * (root + 1) <= value)
        {
            root++;
        }
        return (int) root;
    }

    /**
     * Get a stored speed towards a target: {@code -(((d * speed * 16) / n) << 8)}, the division towards 0.
     * 
     * @param distance The distance on the axis, pixels.
     * @param speed The speed parameter, 16 for 1 pixel per step.
     * @param length The length of the line, pixels, 1 or more.
     * @return The stored speed, 16.16.
     */
    static int getSpeed(int distance, int speed, int length)
    {
        return -(distance * speed * SPEED_FACTOR / length << SPEED_SHIFT);
    }

    /**
     * Create the line.
     */
    Line()
    {
        super();
    }

    /**
     * Start the line from the place of the record of a flyer to its target: parameters 1 and 2 in tiles, 3 the
     * speed. A target on the start gives a length of 1.
     * 
     * @param actors The actors of the play.
     * @param placed The record.
     */
    void start(Actors actors, Placed placed)
    {
        final double height = LevelHeight.get(actors).getHeight(actors.getSimulation());
        startX = ActorUnits.x(placed.getX());
        startY = ActorUnits.y(placed.getTop());
        targetX = placed.getParam(1) * Scale.TILE_PIXELS;
        targetY = ActorUnits.y(height - placed.getParam(2) * Scale.TILE_METERS);
        final int dx = targetX - startX;
        final int dy = targetY - startY;
        final int length = Math.max(1, root((long) dx * dx + (long) dy * dy));
        final int speed = placed.getParam(3);
        speedX = getSpeed(dx, speed, length);
        speedY = getSpeed(dy, speed, length);
        toTarget = true;
    }

    /**
     * Turn once a goal is passed on one of the axes: the speeds negated, the other end as goal (point 3).
     * 
     * @param x The position x, whole pixels.
     * @param y The position y, whole pixels, downwards.
     * @return {@code true} if it turned.
     */
    boolean turn(int x, int y)
    {
        final int goalX = toTarget ? targetX : startX;
        final int goalY = toTarget ? targetY : startY;
        final boolean passedX = speedX < 0 ? x > goalX : x < goalX;
        final boolean passedY = speedY < 0 ? y > goalY : y < goalY;
        if (passedX || passedY)
        {
            speedX = -speedX;
            speedY = -speedY;
            toTarget = !toTarget;
            return true;
        }
        return false;
    }

    /**
     * Get the stored speed x.
     * 
     * @return The speed, 16.16, positive to the left.
     */
    int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the stored speed y.
     * 
     * @return The speed, 16.16, positive upwards.
     */
    int getSpeedY()
    {
        return speedY;
    }

}
