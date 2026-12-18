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
package com.b3dgs.lionheart.actor.shooter;

import java.util.IdentityHashMap;
import java.util.Map;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 20: a wasp nest, releasing homing wasps (docs/reference/specs/objects-swamp-tower.md, "Type 20: wasp nest"). A
 * killed nest falls, then explodes on the ground.
 * 
 * <p>
 * Parameter 1: the steps between two wasps; 2: the most wasps at the same time; 3: the homing strength of a wasp; 4:
 * its highest speed, in hundredths. A wasp is a {@link Shot} of the object of the set named by the value
 * {@code waspEnemy} of the type file, its effect the value {@code waspSound}. Each nest counts its own wasps
 * (requirement B15): the original counts all of them for the last nest that made one.
 */
public final class Nest implements ActorBehaviour
{
    /** Place of a wasp right of the nest, pixels. */
    public static final int WASP_X = 8;
    /** Place of a wasp under the nest, pixels. */
    public static final int WASP_Y = 30;
    /** Name of the value of the type file: the object of the set of a wasp. */
    public static final String WASP_ENEMY = "waspEnemy";
    /** Name of the value of the type file: the effect of a wasp. */
    public static final String WASP_SOUND = "waspSound";
    /** Flags of the record of a wasp: small window, destructible, through walls, counted. */
    private static final int WASP_FLAGS = Placed.SMALL_WINDOW | Shot.DESTRUCTIBLE | Shot.THROUGH_WALLS | Shot.COUNTED;
    /** Parameter of the homing strength. */
    private static final int PARAM_STRENGTH = 3;
    /** Parameter of the highest speed. */
    private static final int PARAM_LIMIT = 4;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next wasp. */
    private int counter;
    /** Wasps living. */
    private int living;

    /**
     * Get the nest that is creating a wasp: the wasp knows it in its initialisation, by its record.
     * 
     * @param actors The actors of the play.
     * @param placed The record of the wasp.
     * @return The nest, {@code null} for none.
     */
    static Nest getOwner(Actors actors, Placed placed)
    {
        return getOwners(actors).get(placed);
    }

    /**
     * Get the nests creating wasps in a play, by record of the wasp.
     * 
     * @param actors The actors of the play.
     * @return The nests.
     */
    private static Map<Placed, Nest> getOwners(Actors actors)
    {
        return actors.getShared(Owners.class, Owners::new).nests;
    }

    /**
     * Create the behaviour.
     */
    public Nest()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        counter = 1;
        living = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.FALLS))
        {
            return;
        }
        counter--;
        if (counter == 0)
        {
            final Placed placed = actor.getRecord();
            counter = placed.getParam(1);
            if (living != placed.getParam(2))
            {
                createWasp(actors, id, actor, placed);
            }
        }
    }

    /**
     * Release a wasp.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void createWasp(Actors actors, long id, Actor actor, Placed placed)
    {
        final ActorKind kind = Units.getKind(actors, actor, WASP_ENEMY);
        if (kind == null)
        {
            return;
        }
        living++;
        final Transformable transformable = actors.getTransformable(id);
        final double x = transformable.getX() + Scale.toMeters(WASP_X);
        final double top = transformable.getY() - Scale.toMeters(WASP_Y);
        final int[] params = Shot.params(0, 0, placed.getParam(PARAM_STRENGTH), placed.getParam(PARAM_LIMIT));
        final Placed record = Units.getShotRecord(kind, x, top, WASP_FLAGS, params);
        final Map<Placed, Nest> owners = getOwners(actors);
        owners.put(record, this);
        Units.createShot(actors, kind, record);
        owners.remove(record);
        final int sound = actor.getKind().getInt(WASP_SOUND, -1);
        if (sound >= 0)
        {
            actors.sound(id, sound);
        }
    }

    /**
     * Lower the count of the wasps living: a wasp of this nest ended.
     */
    void release()
    {
        living--;
    }

    /**
     * Get the number of wasps living.
     * 
     * @return The number.
     */
    public int getLiving()
    {
        return living;
    }

    /**
     * The nests creating a wasp, by record of the wasp.
     */
    private static final class Owners
    {
        /** The nests, by identity of the record. */
        private final Map<Placed, Nest> nests = new IdentityHashMap<>();

        /**
         * Create the map.
         */
        Owners()
        {
            super();
        }
    }
}
