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
package com.b3dgs.lionheart.stage;

import java.util.Arrays;
import java.util.function.IntPredicate;

/**
 * Who reached a place that several heroes must all reach: an exit of the stage or the point of its boss
 * (docs/remake/coop.md, "Arrivals"). It remembers the last place reached by each player, so nobody has to stay there; a
 * hero who dies loses it. The players awaited are those who play or come back. A player alone awaits nobody.
 */
public final class Arrivals
{
    /** No place, or nobody. */
    public static final int NONE = -1;
    /** The point of the boss; the exits are the numbers from 0. */
    public static final int BOSS = 1 << 16;

    /** The last place reached by each player. */
    private final int[] places;
    /** The player each player awaits, as the host of a network game tells, {@code null} for a play of this machine. */
    private int[] told;
    /** Tells if a player is awaited. */
    private IntPredicate awaited = player -> true;

    /**
     * Create the arrivals, without any.
     * 
     * @param players The count of players.
     */
    private Arrivals(int players)
    {
        super();

        places = new int[players];
        clear();
    }

    /**
     * Create the arrivals, without any.
     * 
     * @param players The count of players.
     * @return The arrivals.
     */
    public static Arrivals create(int players)
    {
        return new Arrivals(players);
    }

    /**
     * Set who is awaited: everyone until then.
     * 
     * @param test Tells if a player plays or comes back.
     */
    public void setAwaited(IntPredicate test)
    {
        awaited = test;
    }

    /**
     * Forget every place: a new stage, or the boss started.
     */
    public void clear()
    {
        Arrays.fill(places, NONE);
    }

    /**
     * Keep the place a hero reached, instead of the one before.
     * 
     * @param player The index of his player.
     * @param place The place: an exit or {@link #BOSS}.
     */
    public void reach(int player, int place)
    {
        places[player] = place;
    }

    /**
     * Forget the place of a hero who dies.
     * 
     * @param player The index of his player.
     */
    public void forget(int player)
    {
        places[player] = NONE;
    }

    /**
     * Get the place a player reached.
     * 
     * @param player The index of the player.
     * @return The place, {@link #NONE} for none.
     */
    public int getPlace(int player)
    {
        return places[player];
    }

    /**
     * Get the place that every player awaited reached.
     * 
     * @return The place, {@link #NONE} while one is missing or went to another one, or when nobody is awaited.
     */
    public int getReached()
    {
        int reached = NONE;
        for (int player = 0; player < places.length; player++)
        {
            if (awaited.test(player))
            {
                if (places[player] == NONE || reached != NONE && reached != places[player])
                {
                    return NONE;
                }
                reached = places[player];
            }
        }
        return reached;
    }

    /**
     * Get the player that another one, ready at a place, waits for.
     * 
     * @param player The index of the player who waits.
     * @return The index of the first one awaited at this place, {@link #NONE} if this player is not ready or if
     *         everybody is there.
     */
    public int getMissing(int player)
    {
        if (told != null)
        {
            return told[player];
        }
        int missing = NONE;
        for (int other = places.length - 1; other >= 0 && places[player] != NONE; other--)
        {
            if (awaited.test(other) && places[other] != places[player])
            {
                missing = other;
            }
        }
        return missing;
    }

    /**
     * Show who waits for whom in the play of the host of a network game, on the machine of the guest.
     * 
     * @param player The index of the player who waits.
     * @param missing The player he waits for, {@link #NONE} for nobody.
     */
    public void show(int player, int missing)
    {
        if (told == null)
        {
            told = new int[places.length];
            Arrays.fill(told, NONE);
        }
        told[player] = missing;
    }
}
