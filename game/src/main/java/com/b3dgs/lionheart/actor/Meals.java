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

/**
 * The plants eating the heroes of a play, by player (docs/reference/specs/objects-common.md, "Type 8: Mampfer"): set
 * by the plant that eats, read by the fight and released by it at a restart.
 */
public final class Meals
{
    /** No plant. */
    public static final long NO_PLANT = 0L;
    /** Players ready at the start (a size of the remake). */
    private static final int PLAYERS = 4;

    /** The plant eating each player. */
    private long[] plants = new long[PLAYERS];

    /**
     * Get the meals of a play.
     * 
     * @param actors The actors of the play.
     * @return The meals, created at the first call.
     */
    public static Meals get(Actors actors)
    {
        return actors.getShared(Meals.class, Meals::new);
    }

    /**
     * Create the meals: nobody eaten.
     */
    private Meals()
    {
        super();
    }

    /**
     * Get the plant eating the hero of a player.
     * 
     * @param player The index of the player.
     * @return The plant, {@link #NO_PLANT} for none.
     */
    public long getPlant(int player)
    {
        return player < plants.length ? plants[player] : NO_PLANT;
    }

    /**
     * Set the plant eating the hero of a player.
     * 
     * @param player The index of the player.
     * @param plant The plant, {@link #NO_PLANT} for none.
     */
    public void setPlant(int player, long plant)
    {
        if (player >= plants.length)
        {
            plants = Arrays.copyOf(plants, player + 1);
        }
        plants[player] = plant;
    }

    /**
     * Release the hero of a player: at a restart of the stage.
     * 
     * @param player The index of the player.
     */
    public void release(int player)
    {
        setPlant(player, NO_PLANT);
    }
}
