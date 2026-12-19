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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.duel.HeroLook;

/**
 * The state of the last fight shared by the boss and its objects (docs/reference/specs/bosses.md, "Shared":
 * {@code boss7_state}; "Boss 7: before the demon"): the state of the boss, the lava counter, the flyer and the statue
 * alive, the hits the statue takes from its own shots, the platforms that explode when the state is not the one of the
 * platforms, and the look of the heroes (their stroke, read by the demon). It starts again with the fight at each start
 * of the stage and after each death ({@link PhasedBoss#setUp(Actors)}).
 */
public final class PhasedFight
{
    /** No state: the boss is not created ({@code boss7_state} = -1 is its first state, {@link PhasedBoss#SLEEP}). */
    public static final int NONE = Integer.MIN_VALUE;

    /**
     * Get the fight of a play.
     *
     * @param actors The actors of the play.
     * @return The fight, created at the first call.
     */
    public static PhasedFight get(Actors actors)
    {
        return actors.getShared(PhasedFight.class, PhasedFight::new);
    }

    /** The state of the boss ({@code boss7_state}), {@link #NONE} before it is created. */
    private int state = NONE;
    /** The lava counter: how far the lava rose, 0 to 116. */
    private int lava;
    /** The flyer, {@link World#NO_OBJECT} for none. */
    private long flyer = World.NO_OBJECT;
    /** The statue, {@link World#NO_OBJECT} for none. */
    private long statue = World.NO_OBJECT;
    /** {@code true} once the statue is dead. */
    private boolean statueDead;
    /** The hits the statue takes in its next routine, from its shots sent back. */
    private int statueHits;
    /** The line of the ground of the statue and of its shots, pixels from the top of the map, NaN for none. */
    private double floor = Double.NaN;
    /** The look of the heroes. */
    private HeroLook look = HeroLook.NONE;

    /**
     * Create the state, no fight.
     */
    private PhasedFight()
    {
        super();
    }

    /**
     * Start the fight again: no state, no lava, no flyer, no statue. The look is kept.
     */
    public void reset()
    {
        state = NONE;
        lava = 0;
        flyer = World.NO_OBJECT;
        statue = World.NO_OBJECT;
        statueDead = false;
        statueHits = 0;
        floor = Double.NaN;
    }

    /**
     * Get the line of the ground of the statue: its shots explode there.
     *
     * @return The line, pixels from the top of the map, {@link Double#NaN} before the statue.
     */
    public double getFloor()
    {
        return floor;
    }

    /**
     * Set the line of the ground of the statue.
     *
     * @param floor The line, pixels from the top of the map.
     */
    void setFloor(double floor)
    {
        this.floor = floor;
    }

    /**
     * Get the state of the boss.
     *
     * @return The state ({@code boss7_state}), {@link #NONE} before the boss.
     */
    public int getState()
    {
        return state;
    }

    /**
     * Set the state of the boss.
     *
     * @param state The state.
     */
    void setState(int state)
    {
        this.state = state;
    }

    /**
     * Get the lava counter.
     *
     * @return How far the lava rose, pixels, 0 to 116.
     */
    public int getLava()
    {
        return lava;
    }

    /**
     * Set the lava counter.
     *
     * @param lava How far the lava rose, pixels.
     */
    void setLava(int lava)
    {
        this.lava = lava;
    }

    /**
     * Get the flyer.
     *
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getFlyer()
    {
        return flyer;
    }

    /**
     * Set the flyer.
     *
     * @param flyer The object.
     */
    void setFlyer(long flyer)
    {
        this.flyer = flyer;
    }

    /**
     * Get the statue.
     *
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getStatue()
    {
        return statue;
    }

    /**
     * Set the statue.
     *
     * @param statue The object.
     */
    void setStatue(long statue)
    {
        this.statue = statue;
    }

    /**
     * Tell if the statue is dead.
     *
     * @return {@code true} once its last point is taken.
     */
    public boolean isStatueDead()
    {
        return statueDead;
    }

    /**
     * Tell that the statue is dead.
     */
    void killStatue()
    {
        statueDead = true;
    }

    /**
     * Give the statue a hit of a shot sent back, taken in its next routine.
     */
    public void hitStatue()
    {
        statueHits++;
    }

    /**
     * Take the hits of the statue.
     *
     * @return The hits given since the last call.
     */
    int takeStatueHits()
    {
        final int taken = statueHits;
        statueHits = 0;
        return taken;
    }

    /**
     * Get the look of the heroes.
     *
     * @return The look, {@link HeroLook#NONE} if the play gives none.
     */
    public HeroLook getLook()
    {
        return look;
    }

    /**
     * Set the look of the heroes: the play gives the stroke of each hero.
     *
     * @param look The look.
     */
    public void setLook(HeroLook look)
    {
        this.look = look;
    }
}
