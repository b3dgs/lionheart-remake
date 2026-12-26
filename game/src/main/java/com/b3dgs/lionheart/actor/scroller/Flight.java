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

import java.util.List;
import java.util.stream.Stream;

import com.b3dgs.lionheart.actor.Actors;

/**
 * The flight of world 6: the facts of each rider ({@link FlightRider}), by player, and the screen they fly in. One per
 * play.
 */
public final class Flight
{
    /** Fire balls in turn. */
    public static final int FIRE_BALLS = 3;

    /** The facts of each rider, by index of the player. */
    private final List<FlightRider> riders;
    /** Top of the screen ({@code screenY}) of the first player whose hero is there, m, y upwards. */
    private double screenTop;

    /**
     * Get the flight of a play.
     * 
     * @param actors The actors of the play.
     * @return The flight, one per play.
     */
    public static Flight get(Actors actors)
    {
        return actors.getShared(Flight.class, () -> new Flight(actors.getSimulation().getPlayerCount()));
    }

    /**
     * Create the flight.
     * 
     * @param players The count of players.
     */
    private Flight(int players)
    {
        super();

        riders = Stream.generate(FlightRider::new).limit(players).toList();
    }

    /**
     * Get the facts of a rider.
     * 
     * @param player The index of the player.
     * @return His facts.
     */
    public FlightRider getRider(int player)
    {
        return riders.get(player);
    }

    /**
     * Set the top of the screen ({@code screenY}) of the first player whose hero is there, after the cameras moved.
     * 
     * @param screenTop The top, m, y upwards.
     */
    public void setScreenTop(double screenTop)
    {
        this.screenTop = screenTop;
    }

    /**
     * Get the top of the screen ({@code screenY}).
     * 
     * @return The top, m, y upwards.
     */
    public double getScreenTop()
    {
        return screenTop;
    }
}
