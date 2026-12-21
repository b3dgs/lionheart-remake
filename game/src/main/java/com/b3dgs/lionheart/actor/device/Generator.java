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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * Type 13: a generator, creating copies of its attached record (docs/reference/specs/objects-common.md, "Type 13:
 * generator"). It has no bit: nothing touches it.
 * 
 * <p>
 * Parameter 1: the number to create; parameter 2: the steps between two attempts, 0 for one attempt only. Flags of its
 * record: bit 0, removed once all are created; bit 1, creates even if the place is in a view. The first attempt is in
 * its first step; a refused attempt does not count. A generator removed for its distance starts again with its full
 * number when it comes back. One that creates even in view waits for the window of the original of a player
 * ({@link ActorSpawn#touchesWindow(Placed, double)}), not for the view, which may be wider.
 */
public final class Generator implements ActorBehaviour
{
    /** Flag of the record: removed once all are created. */
    public static final int FLAG_REMOVED = 1;
    /** Flag of the record: creates even if the place is in a view. */
    public static final int FLAG_IN_VIEW = 1 << 1;
    /** Steps before the next attempt with a parameter 2 of 0: one attempt only (65,536). */
    public static final int NEVER = 1 << 16;

    /** Objects left to create. */
    private int remaining;
    /** Steps before the next attempt. */
    private int delay;
    /** {@code true} once an attempt was made. */
    private boolean tried;

    /**
     * Create the behaviour.
     */
    public Generator()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        remaining = actor.getRecord().getParam(1);
        delay = 1;
        tried = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        delay--;
        if (delay == 0)
        {
            if (isWaiting(actors, actor.getRecord()))
            {
                delay = 1;
            }
            else
            {
                tried = true;
                attempt(actors, id, actor.getRecord());
            }
        }
    }

    /**
     * Tell if a generator that creates even in view waits for the window of the original: its area must touch the
     * inner window of a player plus {@link ActorSpawn#CREATION} for its first attempt, plus its margin of removal
     * after, as the original creates and keeps it only there whatever the width of the view.
     * 
     * @param actors The actors of the play.
     * @param placed The record of the generator.
     * @return {@code true} if it waits one more step.
     */
    private boolean isWaiting(Actors actors, Placed placed)
    {
        final double margin = tried ? ActorSpawn.getRemovalMargin(placed) : ActorSpawn.CREATION;
        return placed.hasFlag(FLAG_IN_VIEW) && !actors.getSpawn().touchesWindow(placed, margin);
    }

    /**
     * Make an attempt: the next one planned, then the object created if any is left.
     * 
     * @param actors The actors of the play.
     * @param id The generator.
     * @param placed The record of the generator.
     */
    private void attempt(Actors actors, long id, Placed placed)
    {
        final int period = placed.getParam(2);
        delay = period == 0 ? NEVER : period;
        final Placed attached = actors.getSpawn().find(placed.getAttached());
        if (remaining > 0 && attached != null && !isOnce(actors, placed, attached))
        {
            generate(actors, id, placed, attached);
        }
    }

    /**
     * Try to create the object of the attached record (points 5 and 6).
     * 
     * @param actors The actors of the play.
     * @param id The generator.
     * @param placed The record of the generator.
     * @param attached The attached record.
     */
    private void generate(Actors actors, long id, Placed placed, Placed attached)
    {
        final long created = actors.getSpawn().generate(attached, placed.hasFlag(FLAG_IN_VIEW));
        if (created != World.NO_OBJECT)
        {
            remaining--;
            if (remaining == 0 && placed.hasFlag(FLAG_REMOVED))
            {
                actors.erase(id);
            }
        }
    }

    /**
     * Tell if the only object to create is already created from the level (point 4).
     * 
     * @param actors The actors of the play.
     * @param placed The record of the generator.
     * @param attached The attached record.
     * @return {@code true} if nothing is created.
     */
    private static boolean isOnce(Actors actors, Placed placed, Placed attached)
    {
        return placed.getParam(1) == 1 && actors.getSpawn().isInitialized(attached.getRecord());
    }

    /**
     * Get the objects left to create.
     * 
     * @return The number.
     */
    public int getRemaining()
    {
        return remaining;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }
}
