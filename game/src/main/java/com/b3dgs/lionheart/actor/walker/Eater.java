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
package com.b3dgs.lionheart.actor.walker;

import java.util.Arrays;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Event;

/**
 * Type 8: a plant that eats the hero who stands on it (docs/reference/specs/objects-common.md, "Type 8: Mampfer"). It
 * can only be walked on: the touch from the side is harmless and the sword does nothing. Now and then it snaps.
 * 
 * <p>
 * A hero eaten is posted ({@code Events.eaten}) and known to the play through {@link #getEaten(Actors, int)}: the
 * hero counts the steps he is swallowed and dies at the end (hero-fight.md), the view draws him behind the
 * foreground; the stage releases him at a restart ({@link #release(Actors, int)}).
 */
public final class Eater implements ActorBehaviour
{
    /** Effect of a bite, asked for even when not visible. */
    public static final int SOUND_BITE = 13;
    /** Shortest delay between two snaps, steps (random 0 to 255, + 50). */
    public static final int DELAY_MIN = 50;
    /** Number of delays drawn. */
    public static final int DELAY_RANGE = 256;

    /** No plant. */
    private static final long NO_PLANT = 0L;

    /** Steps before the next snap. */
    private int delay;
    /** Player eaten by this plant, {@link Event#NONE} for none. */
    private int eating = Event.NONE;

    /**
     * Get the plant eating the hero of a player.
     * 
     * @param actors The actors of the play.
     * @param player The index of the player.
     * @return The plant, {@code 0} for none.
     */
    public static long getEaten(Actors actors, int player)
    {
        return actors.getShared(Meals.class, Meals::new).get(player);
    }

    /**
     * Release the hero of a player: at a restart of the stage.
     * 
     * @param actors The actors of the play.
     * @param player The index of the player.
     */
    public static void release(Actors actors, int player)
    {
        actors.getShared(Meals.class, Meals::new).set(player, NO_PLANT);
    }

    /**
     * Create the behaviour.
     */
    public Eater()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.WALKABLE);
        delay = actors.getRandom().nextInt(DELAY_RANGE) + DELAY_MIN;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        final Meals meals = actors.getShared(Meals.class, Meals::new);
        final int player = actor.getContacts().getStanding();
        if (player != Event.NONE && meals.get(player) == NO_PLANT)
        {
            actors.soundAlways(id, SOUND_BITE);
            actors.getSimulation().getEvents().eaten(player, id);
            meals.set(player, id);
            eating = player;
            animation.start(Chunks.MOVE);
        }
        else if (!snap(actors, animation))
        {
            final int code = animation.advance();
            if (!isEating(meals) && code != ActorAnimation.RUNNING && !animation.is(Chunks.STAR))
            {
                animation.start(Chunks.STAR);
            }
        }
    }

    /**
     * Count the delay and snap at its end.
     * 
     * @param actors The actors of the play.
     * @param animation The animation of the plant.
     * @return {@code true} if it starts to snap in this step.
     */
    private boolean snap(Actors actors, ActorAnimation animation)
    {
        delay--;
        boolean snaps = false;
        if (delay < 0)
        {
            delay = actors.getRandom().nextInt(DELAY_RANGE) + DELAY_MIN;
            snaps = !animation.is(Chunks.MOVE);
        }
        if (snaps)
        {
            animation.start(Chunks.MOVE);
        }
        return snaps;
    }

    /**
     * Tell if it eats a hero.
     * 
     * @param meals The heroes eaten.
     * @return {@code true} while the hero it ate is not released.
     */
    private boolean isEating(Meals meals)
    {
        return eating != Event.NONE && meals.get(eating) != NO_PLANT;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PLATFORM;
    }

    /**
     * The plants eating the heroes of a play, by player.
     */
    private static final class Meals
    {
        /** Players ready at the start. */
        private static final int PLAYERS = 4;

        /** The plant eating each player. */
        private long[] plants = new long[PLAYERS];

        /**
         * Create the meals.
         */
        Meals()
        {
            super();
        }

        /**
         * Get the plant eating a player.
         * 
         * @param player The player.
         * @return The plant, 0 for none.
         */
        long get(int player)
        {
            return player < plants.length ? plants[player] : 0L;
        }

        /**
         * Set the plant eating a player.
         * 
         * @param player The player.
         * @param plant The plant, 0 for none.
         */
        void set(int player, long plant)
        {
            if (player >= plants.length)
            {
                plants = Arrays.copyOf(plants, player + 1);
            }
            plants[player] = plant;
        }
    }
}
