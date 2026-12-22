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
package com.b3dgs.lionheart.actor.boss;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;

/**
 * The boss part of a play, shared by its boss, the objects of the boss and the scene (docs/reference/specs/bosses.md,
 * "Shared"): the set of the boss part ({@code monster}, the set {@code <world>_e}), the height of the map in which the
 * specs count, the hit points kept from one try to the next ({@code enemyHitPoints}), the earthquakes asked for, the
 * boss itself and the end of the fight ({@code happyRequest}, the jingle of the defeat). The scene starts it at the
 * switch to the boss part, then reads what the boss asks for each step. It lives as long as the actors of the play: a
 * restart after a death keeps it.
 */
public final class BossPart
{
    /** The hit points kept when none are ({@code enemyHitPoints} = -1, "Shared"). */
    public static final int NONE = -1;

    /**
     * Get the boss part of a play.
     * 
     * @param actors The actors of the play.
     * @return The boss part, not started until the switch.
     */
    public static BossPart get(Actors actors)
    {
        return actors.getShared(BossPart.class, BossPart::new);
    }

    /** The kinds of the boss part, {@code null} until the switch. */
    private ActorSet set;
    /** Height of the map, pixels. */
    private int mapHeight;
    /** Hit points kept from the last try ({@code enemyHitPoints}), {@link #NONE} for none. */
    private int kept = NONE;
    /** Earthquakes asked for since the scene took them. */
    private int earthquakes;
    /** The boss, {@link World#NO_OBJECT} for none. */
    private long boss = World.NO_OBJECT;
    /** The boss is beaten ({@code happyRequest} set). */
    private boolean victory;
    /** Length of the pose of the end of the stage, steps ({@code happyRequest}). */
    private int happy;
    /** The jingle of the defeat is asked for and not yet played. */
    private boolean defeatSong;

    /**
     * Create the state, not started.
     */
    BossPart()
    {
        super();
    }

    /**
     * Start the boss part: the switch of the scene.
     * 
     * @param set The kinds of the boss part.
     * @param mapHeight The height of the map, pixels: the specs count y downwards from its top.
     */
    public void start(ActorSet set, int mapHeight)
    {
        this.set = set;
        this.mapHeight = mapHeight;
    }

    /**
     * Tell if the switch to the boss part is done ({@code monster_init}).
     * 
     * @return {@code true} once started.
     */
    public boolean isStarted()
    {
        return set != null;
    }

    /**
     * Get the kinds of the boss part.
     * 
     * @return The kinds, {@code null} until the switch.
     */
    public ActorSet getSet()
    {
        return set;
    }

    /**
     * Get the kind of an object of the set of the boss part named by a value of the type file of an actor.
     * 
     * @param actor The actor.
     * @param value The name of the value: an enemy index of the set of the boss part.
     * @return The kind, {@code null} if the value is missing, the set has none or the boss part is not started.
     */
    public ActorKind getKind(Actor actor, String value)
    {
        final int enemy = actor.getKind().getInt(value, NONE);
        return set == null || enemy < 0 ? null : set.getEnemy(enemy);
    }

    /**
     * Get the height of the map.
     * 
     * @return The height, pixels.
     */
    public int getMapHeight()
    {
        return mapHeight;
    }

    /**
     * Convert a vertical place of the specs to the engine.
     * 
     * @param y The place, pixels downwards from the top of the map.
     * @return The place, meters upwards from the bottom of the map.
     */
    public double toMetersY(double y)
    {
        return Scale.toMetersY(y, mapHeight);
    }

    /**
     * Convert a vertical place of the engine to the specs.
     * 
     * @param meters The place, meters upwards from the bottom of the map.
     * @return The place, pixels downwards from the top of the map.
     */
    public double toPixelsY(double meters)
    {
        return Scale.toPixelsY(meters, mapHeight);
    }

    /**
     * Get the hit points kept from the last try.
     * 
     * @return The hit points, negative for none: the boss takes its own.
     */
    public int getKept()
    {
        return kept;
    }

    /**
     * Keep the hit points of the boss, at each hit ({@code enemyHitPoints}, game-loop.md "Edge cases", A17).
     * 
     * @param hitPoints The hit points, 0 for a boss beaten and not dead yet, {@link #NONE} (any negative count) for
     *            none kept: a boss that outlives its last hit keeps 0, not the negative count left.
     */
    public void keep(int hitPoints)
    {
        kept = hitPoints;
    }

    /**
     * Ask for an earthquake ({@code earthquake} = 16, camera-display.md).
     */
    public void shake()
    {
        earthquakes++;
    }

    /**
     * Take the earthquakes asked for since the last call, for the cameras.
     * 
     * @return {@code true} if one was asked for.
     */
    public boolean takeEarthquake()
    {
        final boolean asked = earthquakes > 0;
        earthquakes = 0;
        return asked;
    }

    /**
     * Set the boss of the fight.
     * 
     * @param boss The object, {@link World#NO_OBJECT} for none.
     */
    public void setBoss(long boss)
    {
        this.boss = boss;
    }

    /**
     * Get the boss of the fight.
     * 
     * @return The object, {@link World#NO_OBJECT} before it is created.
     */
    public long getBoss()
    {
        return boss;
    }

    /**
     * Win the fight: the boss is beaten ({@code happyRequest}, the jingle of the defeat). From then the objects cannot
     * hurt the heroes (requirement P11).
     * 
     * @param pose The length of the pose of the end of the stage, steps.
     */
    public void win(int pose)
    {
        if (!victory)
        {
            victory = true;
            happy = pose;
            defeatSong = true;
        }
    }

    /**
     * Tell if the boss is beaten.
     * 
     * @return {@code true} from its death on.
     */
    public boolean isVictory()
    {
        return victory;
    }

    /**
     * Get the length of the pose of the end of the stage.
     * 
     * @return The steps, 0 before the victory.
     */
    public int getHappy()
    {
        return happy;
    }

    /**
     * Take the jingle of the defeat asked for by the death of the boss.
     * 
     * @return {@code true} once, after the victory.
     */
    public boolean takeDefeatSong()
    {
        final boolean asked = defeatSong;
        defeatSong = false;
        return asked;
    }
}
