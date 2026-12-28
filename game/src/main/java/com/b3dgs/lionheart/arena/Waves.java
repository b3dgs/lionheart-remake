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
package com.b3dgs.lionheart.arena;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Slots;

/**
 * The waves of an arena in a play (docs/remake/battle.md, "Waves"): it counts its own steps and creates the objects of
 * each wave at its step, in the order of the file, even in sight.
 * 
 * <p>
 * An enemy waits while {@link WaveFile#most()} objects of its type are alive, and comes at the first step with a place,
 * after those of its type that wait before it: the arena never fills with one enemy, and the others still come. A
 * pickup never waits. At the step {@link WaveFile#end()} the fight is over: what still waits does not come,
 * and nothing is counted any more.
 */
public final class Waves implements GameSystem
{
    /** Slot of the waves: just after the spawn of the level. */
    public static final int SLOT = Slots.SPAWN + 100;

    /** No object. */
    private static final Integer NONE = Integer.valueOf(0);
    /** One object. */
    private static final Integer ONE = Integer.valueOf(1);

    /** The waves. */
    private final WaveFile file;
    /** The actors. */
    private final Actors actors;
    /**
     * The enemies whose step is passed, in the order they come: no ArrayDeque, its iterator goes wrong after a removal
     * in a page (TeaVM).
     */
    private final List<Placed> waiting = new ArrayList<>();
    /** The live objects of each type in this step. */
    private final Map<Integer, Integer> alive = new HashMap<>();
    /** The steps counted. */
    private int steps;
    /** The index of the next wave. */
    private int next;

    /**
     * Create the waves of a play.
     * 
     * @param file The waves.
     * @param actors The actors of the play.
     */
    public Waves(WaveFile file, Actors actors)
    {
        super();

        this.file = file;
        this.actors = actors;
    }

    @Override
    public void update(double stepSeconds)
    {
        if (isOver())
        {
            return;
        }
        steps++;
        while (next < file.waves().size() && file.waves().get(next).step() <= steps)
        {
            for (final Placed placed : file.waves().get(next).objects())
            {
                arrive(placed);
            }
            next++;
        }
        if (!waiting.isEmpty())
        {
            enter();
        }
        if (isOver())
        {
            waiting.clear();
        }
    }

    /**
     * Take an object of a wave at its step: a pickup comes at once, an enemy in its turn.
     * 
     * @param placed The object.
     */
    private void arrive(Placed placed)
    {
        if (PickupRegistry.isPickup(placed.getType()))
        {
            actors.getSpawn().generate(placed, true);
        }
        else
        {
            waiting.add(placed);
        }
    }

    /**
     * Create the enemies that wait and have a place, in their order.
     */
    private void enter()
    {
        alive.clear();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                alive.merge(Integer.valueOf(actors.get(id).getType()), ONE, Integer::sum);
            }
        }
        final Iterator<Placed> iterator = waiting.iterator();
        while (iterator.hasNext())
        {
            final Placed placed = iterator.next();
            final Integer type = Integer.valueOf(placed.getType());
            if (alive.getOrDefault(type, NONE).intValue() < file.most())
            {
                iterator.remove();
                actors.getSpawn().generate(placed, true);
                alive.merge(type, ONE, Integer::sum);
            }
        }
    }

    /**
     * Get the number of enemies that wait for a place.
     * 
     * @return The count.
     */
    public int getWaiting()
    {
        return waiting.size();
    }

    /**
     * Get the steps counted, up to the end.
     * 
     * @return The steps.
     */
    public int getSteps()
    {
        return steps;
    }

    /**
     * Tell if the fight is over.
     * 
     * @return {@code true} from the step of the end of the file.
     */
    public boolean isOver()
    {
        return steps >= file.end();
    }
}
