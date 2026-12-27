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
package com.b3dgs.lionheart.actor.boss.deep;

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * What a boss of a pit makes (docs/remake/underworld.md, "Bubbles", "Turtles of the boss", "Hit points and death"):
 * its bubbles, the swimmers it lets fall, never more than a number alive, and the bridge over its pit once it is
 * beaten. The objects, their places in pixels from the bottom left corner of the map and their times in steps since
 * the start of the phase are values of the type file of the boss.
 */
final class PitMaker
{
    /** Name of the value of the enemy of the bubbles. */
    static final String BUBBLE = "bubbleEnemy";
    /** Name of the value of the times of the bubbles of the first attack, then of one attack out of two. */
    static final String BUBBLES = "bubbles";
    /** Name of the value of the times of the bubbles of the other attacks. */
    static final String NEXT_BUBBLES = "nextBubbles";
    /** Name of the value of the height of the feet of a new bubble over the feet of the boss, pixels. */
    static final String BUBBLE_HEIGHT = "bubbleHeight";
    /** Name of the value of the effect of a new bubble. */
    static final String BUBBLE_SOUND = "bubbleSound";
    /** Name of the value of the enemy of the swimmers. */
    static final String SWIMMER = "swimmerEnemy";
    /** Name of the value of the times of the swimmers. */
    static final String SWIMMERS = "swimmers";
    /** Name of the value of the middle of each swimmer, in the order of the times. */
    static final String SWIMMER_PLACES = "swimmerPlaces";
    /** Name of the value of the height of the feet of a new swimmer. */
    static final String SWIMMER_HEIGHT = "swimmerHeight";
    /** Name of the value of the parameters of a swimmer. */
    static final String SWIMMER_PARAMS = "swimmerParams";
    /** Name of the value of the most swimmers alive at once. */
    static final String SWIMMERS_ALIVE = "swimmersAlive";
    /** Name of the value of the effect of a new swimmer. */
    static final String SWIMMER_SOUND = "swimmerSound";
    /** Name of the value of the enemy of the platforms of the bridge. */
    static final String BRIDGE = "bridgeEnemy";
    /** Name of the value of the middle of each platform of the bridge. */
    static final String BRIDGE_PLACES = "bridgePlaces";
    /** Name of the value of the height of the bottom of the platforms. */
    static final String BRIDGE_HEIGHT = "bridgeHeight";

    /** The swimmers made, {@link World#NO_OBJECT} for none. */
    private final long[] made;
    /** The step of each swimmer. */
    private final int[] times;
    /** The middle of each swimmer, in the order of the times. */
    private final int[] places;
    /** The parameters of a swimmer, copied by its record. */
    private final int[] params;

    /**
     * Create the maker, nothing made.
     * 
     * @param boss The kind of the boss.
     */
    PitMaker(ActorKind boss)
    {
        super();

        times = boss.getInts(SWIMMERS);
        places = boss.getInts(SWIMMER_PLACES);
        params = boss.getInts(SWIMMER_PARAMS);
        made = new long[boss.getInt(SWIMMERS_ALIVE, 0)];
        Arrays.fill(made, World.NO_OBJECT);
    }

    /**
     * Create an object by its middle and its feet.
     * 
     * @param actors The actors of the play.
     * @param kind Its kind.
     * @param middle Its middle, meters.
     * @param feet Its feet, meters: its base line.
     * @param params The parameters of its record.
     * @return The object.
     */
    private static long create(Actors actors, ActorKind kind, double middle, double feet, int... params)
    {
        return ActorUnits.create(actors,
                                 kind,
                                 middle - kind.getSheet().cellWidth() / 2.0,
                                 feet + kind.getFile().baseLine(),
                                 Placed.LARGE_WINDOW,
                                 params);
    }

    /**
     * Make the bubble of a step of an attack, if it has one.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param elapsed The steps since the start of the attack.
     * @param next {@code true} for the attacks of {@value #NEXT_BUBBLES}.
     */
    static void shoot(Actors actors, long id, Actor actor, int elapsed, boolean next)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BUBBLE);
        for (final int time : actor.getKind().getInts(next ? NEXT_BUBBLES : BUBBLES))
        {
            if (time == elapsed && kind != null)
            {
                final double feet = actors.getTransformable(id).getY() - actor.getKind().getFile().baseLine();
                create(actors,
                       kind,
                       actors.getCenterX(id),
                       feet + Scale.toMeters(actor.getKind().getInt(BUBBLE_HEIGHT, 0)));
                ActorUnits.sound(actors, id, actor, BUBBLE_SOUND);
            }
        }
    }

    /**
     * Let the swimmer of a step fall, if it has one and a place is free among those alive.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param elapsed The steps since the boss is hidden.
     */
    void drop(Actors actors, long id, Actor actor, int elapsed)
    {
        final ActorKind boss = actor.getKind();
        final ActorKind kind = ActorUnits.getKind(actors, actor, SWIMMER);
        for (int i = 0; i < Math.min(times.length, places.length); i++)
        {
            final int free = times[i] == elapsed && kind != null ? findFree(actors) : -1;
            if (free >= 0)
            {
                made[free] = create(actors,
                                        kind,
                                        Scale.toMeters(places[i]),
                                        Scale.toMeters(boss.getInt(SWIMMER_HEIGHT, 0)),
                                        params);
                ActorUnits.sound(actors, id, actor, SWIMMER_SOUND, false);
            }
        }
    }

    /**
     * Find a place free among the swimmers.
     * 
     * @param actors The actors of the play.
     * @return The index of the place, -1 when they are all alive.
     */
    private int findFree(Actors actors)
    {
        int found = -1;
        for (int i = 0; i < made.length; i++)
        {
            if (found < 0 && !actors.exists(made[i]))
            {
                found = i;
            }
        }
        return found;
    }

    /**
     * Close the pit by its bridge.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     */
    static void close(Actors actors, Actor actor)
    {
        final ActorKind boss = actor.getKind();
        final ActorKind kind = ActorUnits.getKind(actors, actor, BRIDGE);
        if (kind != null)
        {
            final double bottom = Scale.toMeters(boss.getInt(BRIDGE_HEIGHT, 0));
            for (final int middle : boss.getInts(BRIDGE_PLACES))
            {
                final double x = Scale.toMeters(middle) - kind.getSheet().cellWidth() / 2.0;
                ActorUnits.create(actors, kind, x, bottom + kind.getSheet().cellHeight(), Placed.LARGE_WINDOW);
            }
        }
    }
}
