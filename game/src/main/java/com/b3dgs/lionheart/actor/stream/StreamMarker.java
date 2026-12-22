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
package com.b3dgs.lionheart.actor.stream;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.WaterLine;

/**
 * Type 62: a marker without picture nor contact that changes the stream (docs/reference/specs/objects-castle-flight.md,
 * "62 WaterSpeed"). What it does is told by its type file (rule 2 of docs/game.md: no world in the code):
 * <ul>
 * <li>with the value {@value #FORCE}: the forced scrolling ({@code forceX}) becomes p x that value / 65536 pixel per
 * step, then it is passive: 656 in world 5 (none placed), 0 in world 6 (one in 6_e, where the scrolling stops);</li>
 * <li>without it, the water ({@link WaterLine}), at each step: p &lt; 0, once {@code heroY} is at or above its y, the
 * rest line jumps up to y - p if it is under, then it is removed; p &gt;= 0, while y - 10 &lt;= rest line &lt;= y, the
 * speed of the rise becomes p, then it is removed; once the water has passed it by more than 10 pixels it does
 * nothing any more.</li>
 * </ul>
 * The unit of p is {@value WaterLine#CLIMB_BY_SPEED} / 65536 pixel per step. The rise is used where the water of the
 * theme rises (7_1 only): elsewhere the water does not move and the marker changes nothing.
 *
 * <p>
 * Parameter 1: p.
 */
public final class StreamMarker implements ActorBehaviour
{
    /** Name of the value of the type file: the factor of p to {@code forceX}, in 1/65536 pixel per step. */
    public static final String FORCE = "force";
    /** Lines above the marker where the rest line changes the speed (objects-castle-flight.md, "62 WaterSpeed"). */
    static final int REACH = 10;
    /** Parameter of the effect. */
    private static final int PARAM_EFFECT = 1;

    /** {@code true} once its effect is done or out of reach: nothing more. */
    private boolean passive;
    /** Effects done. */
    private int effects;

    /**
     * Create the behaviour.
     */
    public StreamMarker()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        passive = false;
        effects = 0;
        final int force = actor.getKind().getInt(FORCE, -1);
        if (force >= 0)
        {
            ShotField.get(actors).setForceX(actor.getRecord().getParam(PARAM_EFFECT) * force);
            effects++;
            passive = true;
        }
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final WaterLine water = WaterLine.get(actors);
        if (passive || !water.isMoving())
        {
            return;
        }
        final int p = actor.getRecord().getParam(PARAM_EFFECT);
        final int y = water.getMapHeight() + ActorUnits.y(actors.getTransformable(id).getY());
        final int rest = water.getRest();
        if (p < 0)
        {
            jump(actors, id, water, y - p);
        }
        else if (rest >= y - REACH && rest <= y)
        {
            water.setClimb(p);
            remove(actors, id);
        }
        else if (rest < y - REACH)
        {
            passive = true;
        }
    }

    /**
     * Raise the water up to a target once the hero is at or above the marker, then remove the marker.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param water The water.
     * @param target The target of the rest line, pixels from the top of the map: y - p.
     */
    private void jump(Actors actors, long id, WaterLine water, int target)
    {
        final int heroY = ActorUnits.lookY(actors, id);
        final int y = water.getMapHeight() + ActorUnits.y(actors.getTransformable(id).getY());
        if (heroY != ActorUnits.NO_HERO && water.getMapHeight() + heroY <= y)
        {
            if (water.getRest() > target)
            {
                water.setRest(target);
            }
            remove(actors, id);
        }
    }

    /**
     * Remove the marker once its effect is done.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void remove(Actors actors, long id)
    {
        effects++;
        passive = true;
        actors.erase(id);
    }

    /**
     * Get the effects done: 1 once it changed the scrolling, the line or the speed of the water.
     *
     * @return The count.
     */
    public int getEffects()
    {
        return effects;
    }

    /**
     * Tell if the marker does nothing any more.
     *
     * @return {@code true} once its effect is done or the water passed it.
     */
    public boolean isPassive()
    {
        return passive;
    }
}
