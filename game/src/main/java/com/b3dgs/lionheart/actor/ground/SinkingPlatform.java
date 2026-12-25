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
package com.b3dgs.lionheart.actor.ground;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 22: a platform floating on the water that sinks while the hero stands on it (docs/reference/specs/
 * objects-swamp-tower.md, "Type 22: floating platform"). It goes down 1 pixel every 2 steps with the hero, without
 * limit (requirement B14, kept), and comes back 1 pixel per step without him.
 * 
 * <p>
 * It sits on the line of the water ({@link WaterLine}), its top at the line plus its base line, then lowered by
 * the offset of its picture (objects.md, "GetOffset": 8 pixels in world 3, none in world 1) and by the sinking.
 * Parameters are not used.
 */
public final class SinkingPlatform implements ActorBehaviour
{
    /** Sinking added per step with the hero. */
    public static final int SINK = 3;
    /** Sinking removed per step. */
    public static final int RISE = 2;

    /** Sinking, half pixels. */
    private int sunk;

    /**
     * Create the behaviour.
     */
    public SinkingPlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        sunk = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (actor.getContacts().isStoodOn())
        {
            sunk += SINK;
        }
        sunk = Math.max(0, sunk - RISE);
        final double line = WaterLine.get(actors).getLine();
        if (!Double.isNaN(line))
        {
            final Transformable transformable = actors.getTransformable(id);
            final int target = ActorUnits.y(line + actor.getKind().getFile().baseLine());
            actor.setMotion(0.0, -Scale.toMeters(target - (double) ActorUnits.y(transformable.getY())));
        }
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() - Scale.toMeters(sunk >> 1));
    }

    /**
     * Get the sinking.
     * 
     * @return The sinking, half pixels.
     */
    public int getSink()
    {
        return sunk;
    }
}
