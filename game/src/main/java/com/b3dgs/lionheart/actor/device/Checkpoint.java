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
package com.b3dgs.lionheart.actor.device;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Type 12: a revive point, acting once when a hero touches it (docs/reference/specs/objects-common.md, "Type 12:
 * revive point"). Its picture is fully transparent.
 * 
 * <p>
 * Reached when a hero touched it in the last step, or, with the value {@code "column": true} of its type file (stage
 * 6_1), when the position of a hero is at or right of its own, at any height. Then, by its parameter 1: a checkpoint
 * ({@link Actors#reach(Placed)}, the farthest counts, requirement P3) for 0 and above, 5555 and 7777; the other values
 * (water, exits, secret stage) are rules of the stage, which reads the points reached
 * ({@link #getReached(Actors)}). It is then removed. The condition of the page of the screen is not kept: it acts in
 * the first step of the contact.
 */
public final class Checkpoint implements ActorBehaviour
{
    /** Name of the value that reaches it by the column of a hero, at any height. */
    public static final String VALUE_COLUMN = "column";
    /** Parameter of the start of the stage, also a checkpoint. */
    public static final int START = 9999;
    /** Parameter of the start of a boss fight in place, in the map of its stage, also a checkpoint. */
    public static final int IN_PLACE = 5555;
    /** Parameter of the start of a boss part, also a checkpoint. */
    public static final int BOSS = 7777;

    /**
     * Get the points reached in the play, in the order they were reached, for the rules of the stage.
     * 
     * @param actors The actors of the play.
     * @return The records reached, unmodifiable.
     */
    public static List<Placed> getReached(Actors actors)
    {
        return Collections.unmodifiableList(actors.getShared(Reached.class, Reached::new).records);
    }

    /**
     * Tell if a parameter makes a checkpoint.
     * 
     * @param parameter The parameter 1 of the record.
     * @return {@code true} for 0 and above (the start, 5555 and 7777 included).
     */
    public static boolean isCheckpoint(int parameter)
    {
        return parameter >= 0;
    }

    /**
     * Create the behaviour.
     */
    public Checkpoint()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (isReached(actors, id, actor))
        {
            final Placed placed = actor.getRecord();
            if (isCheckpoint(placed.getParam(1)))
            {
                actors.reach(placed);
            }
            actors.getShared(Reached.class, Reached::new).records.add(placed);
            actors.erase(id);
        }
    }

    /**
     * Tell if a hero reached it.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if reached.
     */
    private static boolean isReached(Actors actors, long id, Actor actor)
    {
        if (!actor.getKind().getBoolean(VALUE_COLUMN, false))
        {
            return actor.getContacts().isTouched();
        }
        final Simulation simulation = actors.getSimulation();
        final HeroLook look = HeroSight.get(actors).getLook();
        final double x = actors.getTransformable(id).getX();
        boolean reached = false;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            reached |= hero != World.NO_OBJECT
                       && simulation.getWorld().isAlive(hero)
                       && look.isReaching(hero)
                       && simulation.getTransformables().get(hero).getX() >= x;
        }
        return reached;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }

    /**
     * The points reached in a play.
     */
    private static final class Reached
    {
        /** The records reached, in order. */
        private final List<Placed> records = new ArrayList<>();

        /**
         * Create the list.
         */
        Reached()
        {
            super();
        }
    }
}
