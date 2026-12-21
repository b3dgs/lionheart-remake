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

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Contacts of the heroes with the actors in a step: the first hero whose body meets an actor, and the hero standing
 * on it (docs/reference/specs/collisions.md, "Contacts with the objects").
 */
final class ActorTouches
{
    /** Distance under which a hero stands on an actor, half a pixel. */
    private static final double STANDING = Scale.toMeters(0.5);

    /** The actors. */
    private final Actors owner;
    /** The play. */
    private final Simulation simulation;
    /** The world of the play. */
    private final World world;
    /** The traits of the actors. */
    private final TraitStorage<Actor> actors;
    /** The positions. */
    private final TraitStorage<Transformable> transformables;
    /** The boxes. */
    private final TraitStorage<Collidable> collidables;
    /** The body of the heroes for the contacts. */
    private HeroBody body;

    /**
     * Create the contacts.
     * 
     * @param owner The actors.
     * @param simulation The play.
     * @param body The body of the heroes.
     */
    ActorTouches(Actors owner, Simulation simulation, HeroBody body)
    {
        super();

        this.owner = owner;
        this.simulation = simulation;
        this.body = body;
        world = simulation.getWorld();
        actors = owner.getActors();
        transformables = simulation.getTransformables();
        collidables = simulation.getCollidables();
    }

    /**
     * Give the body of the heroes.
     * 
     * @param body The body of the heroes.
     */
    void setBody(HeroBody body)
    {
        this.body = body;
    }

    /**
     * Find the contacts of the heroes with the actors in this step, seen in the next step.
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    void find(double stepSeconds)
    {
        for (int i = 0; i < owner.getCount(); i++)
        {
            final long id = owner.getOrdered(i);
            if (world.isAlive(id))
            {
                final Actor actor = actors.get(id);
                if (actor.isShown() && actor.has(Actor.CHECKING))
                {
                    touch(id, actor);
                }
                final boolean walkable = actor.isShown() && actor.has(Actor.WALKABLE);
                actor.getContacts().setStanding(walkable ? findStanding(id) : Event.NONE);
            }
        }
    }

    /**
     * Record the contact of the first hero whose body meets the box of an actor (collisions.md, "Contacts with the
     * objects", first pass): the sides count, the top and the bottom do not. His head hit it from below if his head at
     * the start of the step was not above its bottom. A hero who finds no contact ({@link HeroBody#isTouching(long)})
     * touches nothing.
     * 
     * @param id The actor.
     * @param actor Its trait.
     */
    private void touch(long id, Actor actor)
    {
        final double left = owner.getLeft(id);
        final double right = owner.getRight(id);
        final double top = owner.getTop(id);
        final double bottom = owner.getBottom(id);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (isTouching(hero) && meets(hero, left, right, bottom, top))
            {
                actor.getContacts().touch(player, body.getOldHead(hero) <= bottom);
            }
        }
    }

    /**
     * Tell whether a hero finds his contacts with the actors in this step: alive, with a box, and not flying by the
     * cheat mode ({@link HeroBody#isTouching(long)}).
     * 
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @return {@code true} if the actors can meet him.
     */
    private boolean isTouching(long hero)
    {
        return hero != World.NO_OBJECT && world.isAlive(hero) && collidables.has(hero) && body.isTouching(hero);
    }

    /**
     * Tell whether the body of a hero meets a box: the sides count, the top and the bottom do not.
     * 
     * @param hero The hero.
     * @param left The left of the box, m.
     * @param right The right of the box, m.
     * @param bottom The bottom of the box, m.
     * @param top The top of the box, m.
     * @return {@code true} if they meet.
     */
    private boolean meets(long hero, double left, double right, double bottom, double top)
    {
        final boolean x = body.getRight(hero) >= left && body.getLeft(hero) <= right;
        return x && body.getBottom(hero) < top && body.getTop(hero) > bottom;
    }

    /**
     * Find the hero standing on an actor: the bottom of his box on the top of its box, now or at the start of the step
     * (it may have sunk or moved under him), the two boxes side by side.
     * 
     * @param id The actor.
     * @return The player, {@link Event#NONE} for none.
     */
    private int findStanding(long id)
    {
        final double top = owner.getTop(id);
        final double before = actors.get(id).getContacts().getStandTop();
        final double left = owner.getLeft(id);
        final double right = owner.getRight(id);
        int found = Event.NONE;
        for (int player = simulation.getPlayerCount() - 1; player >= 0; player--)
        {
            final long hero = simulation.getHero(player);
            if (isTouching(hero))
            {
                final Collidable box = collidables.get(hero);
                final double x = transformables.get(hero).getX() + box.getOffsetX();
                final double bottom = transformables.get(hero).getY() + box.getOffsetY() - box.getHeight() / 2.0;
                final double half = box.getWidth() / 2.0;
                final double distance = Math.min(Math.abs(bottom - top), Math.abs(bottom - before));
                if (distance <= STANDING && x + half > left && x - half < right)
                {
                    found = player;
                }
            }
        }
        return found;
    }
}
