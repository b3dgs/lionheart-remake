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
package com.b3dgs.lionheart.actor.chain;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Types 35 and 37: a link of a turning chain, a fire ball (35) or a link and the end piece of a swinging chain (37)
 * (docs/reference/specs/objects-swamp-tower.md, "Types 35 and 37: links of a turning chain"). Its owner gives it a
 * target at each step; it moves there at once, the whole part of its position on the target, and this move carries
 * the hero who stands on an end piece.
 *
 * <p>
 * The place of its creation is its centre and its first target. A fire ball hurts and its animation advances; a link
 * of type 37 has no bit of its own and its animation does not advance: its owner gives the end piece its bits.
 */
public final class ChainLink implements ActorBehaviour
{
    /** Centre x, pixels. */
    private int centreX;
    /** Centre y, pixels, y downwards. */
    private int centreY;
    /** Radius, pixels. */
    private int radius;
    /** Target x, pixels. */
    private int targetX;
    /** Target y, pixels, y downwards. */
    private int targetY;
    /** {@code true} if its animation advances: a fire ball. */
    private boolean animated;

    /**
     * Create the behaviour.
     */
    public ChainLink()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        animated = actor.getType() == ChainRegistry.CHAIN_BALL;
        actor.setBits(animated ? Actor.CHECKING | Actor.DAMAGING : 0);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        final Transformable transformable = actors.getTransformable(id);
        centreX = ActorUnits.x(transformable.getX());
        centreY = ActorUnits.y(transformable.getY());
        targetX = centreX;
        targetY = centreY;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (animated)
        {
            actor.getAnimation().advance();
        }
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        actor.setMotion(Scale.toMeters(targetX - (double) x), -Scale.toMeters(targetY - (double) y));
    }

    /**
     * Give the target of the step.
     *
     * @param x The target x, pixels.
     * @param y The target y, pixels, y downwards.
     */
    void setTarget(int x, int y)
    {
        targetX = x;
        targetY = y;
    }

    /**
     * Give the radius, at the creation.
     *
     * @param radius The radius, pixels.
     */
    void setRadius(int radius)
    {
        this.radius = radius;
    }

    /**
     * Get the centre x.
     *
     * @return The centre, pixels.
     */
    public int getCentreX()
    {
        return centreX;
    }

    /**
     * Get the centre y.
     *
     * @return The centre, pixels, y downwards.
     */
    public int getCentreY()
    {
        return centreY;
    }

    /**
     * Get the radius.
     *
     * @return The radius, pixels.
     */
    public int getRadius()
    {
        return radius;
    }

    /**
     * Get the target x.
     *
     * @return The target, pixels.
     */
    public int getTargetX()
    {
        return targetX;
    }

    /**
     * Get the target y.
     *
     * @return The target, pixels, y downwards.
     */
    public int getTargetY()
    {
        return targetY;
    }
}
