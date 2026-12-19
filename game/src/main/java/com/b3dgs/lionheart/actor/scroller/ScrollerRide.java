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
package com.b3dgs.lionheart.actor.scroller;

import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * The facts of the ride the actors of the package read (docs/reference/specs/objects-castle-flight.md, "State"): the
 * forced scrolling {@code forceX} their speeds are relative to, the left of the screen, and {@code realFakeGround},
 * under which there is nothing in 5_1 and 5_e. One per play, set by the scene at each step of a ride: until set, no
 * forced scrolling, the screen at 0 and no ground of the ride.
 */
public final class ScrollerRide
{
    /** Height of {@code realFakeGround} over the bottom of the map, m: {@code fakeGround} + 16, 64 pixels. */
    public static final double GROUND = Scale.toMeters(64.0);

    /** The forced scrolling, 16.16 pixels by step, to the right. */
    private int forceX;
    /** The left of the screen, m. */
    private double screenX;
    /** The line of {@code realFakeGround}, m, y upwards, {@link Double#NaN} for none. */
    private double ground = Double.NaN;

    /**
     * Get the facts of the ride of a play.
     * 
     * @param actors The actors of the play.
     * @return The facts, one per play.
     */
    public static ScrollerRide get(Actors actors)
    {
        return actors.getShared(ScrollerRide.class, ScrollerRide::new);
    }

    /**
     * Create the facts.
     */
    private ScrollerRide()
    {
        super();
    }

    /**
     * Set the forced scrolling.
     * 
     * @param forceX The speed, 16.16 pixels by step, to the right.
     */
    public void setForceX(int forceX)
    {
        this.forceX = forceX;
    }

    /**
     * Get the forced scrolling.
     * 
     * @return The speed, 16.16 pixels by step, to the right.
     */
    public int getForceX()
    {
        return forceX;
    }

    /**
     * Set the left of the screen.
     * 
     * @param screenX The left, m.
     */
    public void setScreenX(double screenX)
    {
        this.screenX = screenX;
    }

    /**
     * Get the left of the screen.
     * 
     * @return The left, m.
     */
    public double getScreenX()
    {
        return screenX;
    }

    /**
     * Set the line of {@code realFakeGround}.
     * 
     * @param ground The line, m, y upwards, {@link Double#NaN} for none.
     */
    public void setGround(double ground)
    {
        this.ground = ground;
    }

    /**
     * Get the line of {@code realFakeGround}.
     * 
     * @return The line, m, y upwards, {@link Double#NaN} for none.
     */
    public double getGround()
    {
        return ground;
    }
}
