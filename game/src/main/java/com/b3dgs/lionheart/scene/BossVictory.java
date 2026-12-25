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
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The end of the boss part: the amulet, the protection of the heroes, the pose of the victory and the jingle.
 */
final class BossVictory
{
    /** Pose of the end after the amulet, steps (objects-common.md, "Type 60: amulet", 3). */
    static final int AMULET_POSE = 350;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** {@code true} once the amulet is picked up, until the rules take it. */
    private boolean amulet;
    /** Length of the pose of the end asked for ({@code happyRequest}), -1 before. */
    int request = -1;
    /** Steps of the pose of the end left, -1 before it starts. */
    private int happy = -1;
    /** The stage ended by the victory. */
    boolean ended;
    /** The jingle asked for and not yet played, {@code null} for none. */
    Track song;

    /**
     * Create the state of the start.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     */
    BossVictory(Simulation simulation, Heroes heroes, Actors actors)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.actors = actors;
    }

    /**
     * Note the amulet picked up.
     */
    void takeAmulet()
    {
        amulet = true;
    }

    /**
     * Count the amulet, then the pose of the end once it is asked.
     * 
     * @param file The stage file whose rules hold, for the jingle of the amulet.
     */
    void step(StageFile file)
    {
        if (amulet && request < 0)
        {
            request = AMULET_POSE;
            song = file.rules().amuletMusic();
        }
        amulet = false;
        if (request >= 0)
        {
            end();
        }
    }

    /**
     * From the victory or the amulet, no object hurts the heroes, and nothing else hurts or kills them (requirement
     * P11): protected in the step the boss is beaten, before their contacts. The play of the next stage starts without
     * it.
     * 
     * @param switched {@code true} in the boss part.
     */
    void protect(boolean switched)
    {
        final boolean won = amulet || request >= 0;
        if (won || switched && BossPart.get(actors).isVictory())
        {
            final WaterLine water = WaterLine.get(actors);
            final boolean lava = water.isLava() && !Double.isNaN(water.getLine());
            heroes.protect(lava ? water.getLine() : Double.NEGATIVE_INFINITY);
            for (int i = 0; i < actors.getCount(); i++)
            {
                final long id = actors.getOrdered(i);
                if (actors.exists(id))
                {
                    actors.get(id).clear(Actor.DAMAGING);
                }
            }
        }
    }

    /**
     * Count the pose of the end once a hero stands after the victory or the amulet, or rides his dragon (requirement
     * B17: the riding hero never clears {@code landed} in the original), then end the stage (game-loop.md, "End of a
     * stage"). The pose takes the steps asked for from the next step on, as the original starts it at the beginning of
     * the step of the hero that follows his landing (hero.md, "6. Victory").
     */
    private void end()
    {
        if (happy < 0)
        {
            for (int player = 0; player < simulation.getPlayerCount() && happy < 0; player++)
            {
                final long id = simulation.getHero(player);
                final Hero hero = id == World.NO_OBJECT ? null : heroes.get(id);
                if (hero != null && isCelebrating(hero))
                {
                    happy = request;
                }
            }
        }
        else if (happy > 0)
        {
            happy--;
            ended = happy == 0;
        }
        celebrate();
    }

    /**
     * Give the pose of the victory to each hero who can take it while the pose of the end is counted: picture 108, no
     * control (hero.md, "6. Victory" and "20. End"); it stays until the count is over.
     */
    private void celebrate()
    {
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
            {
                final Hero hero = heroes.get(id);
                Heroes.setHappy(hero, happy > 0 && (Heroes.isHappy(hero) || isCelebrating(hero)));
            }
        }
    }

    /**
     * Tell if a hero can start the pose of the end: he stands, his landing over, or he rides his dragon (requirement
     * B17).
     * 
     * @param hero The hero.
     * @return {@code true} if he can.
     */
    private static boolean isCelebrating(Hero hero)
    {
        if (hero.isDying() || hero.isEaten())
        {
            return false;
        }
        return hero.isFlying() || !hero.isInAir() && hero.getLanded() == 0;
    }
}
