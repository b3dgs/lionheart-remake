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

import com.b3dgs.lionengine.ecs.TraitType;

/**
 * The trait of an actor, an object of a stage other than the hero: its type, its hits and its state. An actor is an
 * object of the world of the {@link com.b3dgs.lionheart.core.Simulation} with this trait, its position
 * ({@link com.b3dgs.lionengine.traits.Transformable}, the center, meters, y upwards) and its box
 * ({@link com.b3dgs.lionengine.traits.Collidable}, meters, converted from the pixels of the data by
 * {@link com.b3dgs.lionheart.core.Scale}). Its behaviour is the class its type maps to in the registry of its package
 * ({@link ActorRegistry}).
 * 
 * <p>
 * Hits follow the original (docs/reference/specs/objects.md, "Hit points and hits"): a hit takes its strength from
 * the hit points, the actor dies at 0 or less. An actor with {@link #CANNOT_BE_HIT} hit points counts no hit. The
 * state is the number of the state of the behaviour, with the steps spent in it; the flash counts steps, never
 * pictures of the screen (requirement V6).
 */
public final class Actor
{
    /** The trait type, registered once in the world of the play. */
    public static final TraitType<Actor> TYPE = new Type();
    /** Type of an actor not yet set. */
    public static final int NO_TYPE = -1;
    /** Hit points of an actor that counts no hit. */
    public static final int CANNOT_BE_HIT = -1;

    /** The type: the column {@code tactic} of {@code original/enemies.tsv}. */
    private int type = NO_TYPE;
    /** Hit points left, {@link #CANNOT_BE_HIT} if it counts no hit. */
    private int hitPoints = CANNOT_BE_HIT;
    /** Number of the state of the behaviour. */
    private int state;
    /** Steps spent in the state. */
    private int stateSteps;
    /** Steps of flash left. */
    private int flashSteps;

    /**
     * Create an actor in the reset state.
     */
    Actor()
    {
        super();
    }

    /**
     * Get the type.
     * 
     * @return The type, {@link #NO_TYPE} if not set.
     */
    public int getType()
    {
        return type;
    }

    /**
     * Set the type.
     * 
     * @param type The type: the column {@code tactic} of {@code original/enemies.tsv}.
     */
    public void setType(int type)
    {
        this.type = type;
    }

    /**
     * Get the hit points left.
     * 
     * @return The hit points, {@link #CANNOT_BE_HIT} if it counts no hit.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Set the hit points.
     * 
     * @param hitPoints The hit points, {@link #CANNOT_BE_HIT} if it counts no hit.
     */
    public void setHitPoints(int hitPoints)
    {
        this.hitPoints = hitPoints;
    }

    /**
     * Tell if the actor counts hits.
     * 
     * @return {@code true} if it has hit points.
     */
    public boolean isHittable()
    {
        return hitPoints != CANNOT_BE_HIT;
    }

    /**
     * Take a hit: its strength goes from the hit points, if the actor counts hits. The hit points stop at 0.
     * 
     * @param strength The strength of the hit, positive.
     * @return {@code true} if the hit kills the actor.
     */
    public boolean hit(int strength)
    {
        if (!isHittable() || isDead())
        {
            return false;
        }
        hitPoints = Math.max(0, hitPoints - strength);
        return isDead();
    }

    /**
     * Tell if the hits killed the actor.
     * 
     * @return {@code true} if it counts hits and has no hit point left.
     */
    public boolean isDead()
    {
        return isHittable() && hitPoints <= 0;
    }

    /**
     * Get the state of the behaviour.
     * 
     * @return The number of the state.
     */
    public int getState()
    {
        return state;
    }

    /**
     * Change the state of the behaviour. A new state starts its count of steps at 0, the same state keeps it.
     * 
     * @param state The number of the state.
     */
    public void setState(int state)
    {
        if (state != this.state)
        {
            this.state = state;
            stateSteps = 0;
        }
    }

    /**
     * Count one step in the state, once per step by the system of the behaviour.
     */
    public void countStep()
    {
        stateSteps++;
    }

    /**
     * Get the steps spent in the state.
     * 
     * @return The number of steps.
     */
    public int getStateSteps()
    {
        return stateSteps;
    }

    /**
     * Get the steps of flash left.
     * 
     * @return The number of steps, 0 when it does not flash.
     */
    public int getFlashSteps()
    {
        return flashSteps;
    }

    /**
     * Set the steps of flash left.
     * 
     * @param flashSteps The number of steps, 0 to stop.
     */
    public void setFlashSteps(int flashSteps)
    {
        this.flashSteps = flashSteps;
    }

    /**
     * Put the actor back in its reset state.
     */
    void reset()
    {
        type = NO_TYPE;
        hitPoints = CANNOT_BE_HIT;
        state = 0;
        stateSteps = 0;
        flashSteps = 0;
    }

    /**
     * The trait type of the actors.
     */
    private static final class Type implements TraitType<Actor>
    {
        /**
         * Create the type.
         */
        Type()
        {
            super();
        }

        @Override
        public Actor create()
        {
            return new Actor();
        }

        @Override
        public void reset(Actor trait)
        {
            trait.reset();
        }
    }
}
