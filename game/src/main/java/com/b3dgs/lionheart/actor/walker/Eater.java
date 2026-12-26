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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Meals;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Event;

/**
 * Type 8: a plant that eats the hero who stands on it (docs/reference/specs/objects-common.md, "Type 8: Mampfer"). It
 * can only be walked on: the touch from the side is harmless and the sword does nothing. Now and then it snaps.
 * 
 * <p>
 * A hero eaten is posted ({@code Events.eaten}) and known to the play through {@link Meals}: the
 * hero counts the steps he is swallowed and dies at the end (hero-fight.md), the view draws him behind the
 * foreground; the stage releases him at a restart ({@link Meals#release(int)}).
 */
public final class Eater implements ActorBehaviour
{
    /** Effect of a bite, asked for even when not visible. */
    public static final int SOUND_BITE = 13;
    /** Shortest delay between two snaps, steps (random 0 to 255, + 50). */
    public static final int DELAY_MIN = 50;
    /** Number of delays drawn. */
    public static final int DELAY_RANGE = 256;

    /** Steps before the next snap. */
    private int delay;
    /** Player eaten by this plant, {@link Event#NONE} for none. */
    private int eating = Event.NONE;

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
        final Meals meals = Meals.get(actors);
        final int player = findMeal(actors, meals, actor);
        if (player != Event.NONE)
        {
            ActorUnits.soundOfHero(actors, player, id, SOUND_BITE);
            actors.getSimulation().getEvents().eaten(player, id);
            meals.setPlant(player, id);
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
     * Find a hero to eat.
     * 
     * @param actors The actors of the play.
     * @param meals The heroes eaten.
     * @param actor Its trait.
     * @return The first player whose hero stands on it and is not eaten yet, {@link Event#NONE} for none.
     */
    private static int findMeal(Actors actors, Meals meals, Actor actor)
    {
        int found = Event.NONE;
        for (int player = actors.getSimulation().getPlayerCount() - 1; player >= 0; player--)
        {
            if (actor.getContacts().isStoodOnBy(player) && meals.getPlant(player) == Meals.NO_PLANT)
            {
                found = player;
            }
        }
        return found;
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
        return eating != Event.NONE && meals.getPlant(eating) != Meals.NO_PLANT;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PLATFORM;
    }
}
