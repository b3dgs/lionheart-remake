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
package com.b3dgs.lionheart.scene;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.Arrivals;

/**
 * The wait for every hero at the point of a boss (docs/remake/coop.md, "Bosses"): a hero is there at the point or
 * farther, at its height or lower, on the ground when the boss part has a stage of its own. The boss starts once they
 * all have been there, as soon as one of them is. The boss of a stage that switches in place stays out of it until
 * then.
 */
final class BossWait
{
    /** Distance before the point where a hero is at it, by player, meters: they restart there side by side. */
    private static final double SIDE = PlayTeam.BESIDE;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** Who reached the point. */
    private final Arrivals arrivals;
    /** {@code true} if the stage switches in place. */
    private final boolean inPlace;
    /** Left of the first point, meters. */
    private double left = Double.POSITIVE_INFINITY;
    /** Bottom of the lowest point, meters. */
    private double line = Double.POSITIVE_INFINITY;
    /** Top of the highest point, meters. */
    private double top = Double.NEGATIVE_INFINITY;

    /**
     * Create the wait of a stage.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param arrivals Who reached the point.
     * @param stage The stage.
     * @param value The parameter 1 of its points: {@link Checkpoint#BOSS} or {@link Checkpoint#IN_PLACE}.
     */
    BossWait(Simulation simulation, Heroes heroes, Actors actors, Arrivals arrivals, StageLevel stage, int value)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.actors = actors;
        this.arrivals = arrivals;
        inPlace = value == Checkpoint.IN_PLACE;
        for (final Placed placed : stage.getObjects().records())
        {
            if (BossPoints.isPoint(placed, value))
            {
                final ActorKind kind = actors.getSet().getEnemy(placed.getEnemy());
                final boolean column = kind != null && kind.getBoolean(Checkpoint.VALUE_COLUMN, false);
                left = Math.min(left, placed.getX() - SIDE * simulation.getPlayerCount());
                line = Math.min(line, placed.getY());
                top = column ? Double.POSITIVE_INFINITY : Math.max(top, placed.getTop());
            }
        }
        if (inPlace)
        {
            actors.getSpawn().hold(BossPoints::isInPlaceBoss);
        }
    }

    /**
     * Get the height of the point.
     * 
     * @return The bottom of the lowest one, meters, y upwards.
     */
    double getLine()
    {
        return line;
    }

    /**
     * Keep the heroes who are at the point.
     * 
     * @return {@code true} once the boss starts: every player awaited reached the point, and one of them is at it.
     */
    boolean step()
    {
        boolean there = false;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            if (isThere(simulation.getHero(player)))
            {
                arrivals.reach(player, Arrivals.BOSS);
                there = true;
            }
        }
        return there && arrivals.getReached() == Arrivals.BOSS;
    }

    /**
     * Tell if a hero is at the point.
     * 
     * @param id The object of the hero, none while he is not in the play.
     * @return {@code true} if he is, alive.
     */
    private boolean isThere(long id)
    {
        if (id == World.NO_OBJECT || !simulation.getWorld().isAlive(id))
        {
            return false;
        }
        final Hero hero = heroes.get(id);
        final Transformable place = simulation.getTransformables().get(id);
        final boolean free = hero.isLiving() && !hero.getSteed().isCheatFlight();
        final boolean reached = place.getX() >= left && place.getY() - place.getHeight() / 2.0 <= top;
        return free && reached && (inPlace || !hero.isInAir());
    }

    /**
     * End the wait: the boss started.
     */
    void end()
    {
        arrivals.clear();
        actors.getSpawn().free();
    }
}
