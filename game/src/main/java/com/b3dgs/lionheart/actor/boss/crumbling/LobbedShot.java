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
package com.b3dgs.lionheart.actor.boss.crumbling;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 109: a bone thrown by the boss of bones (docs/remake/desert.md, "Boss"), which flies as an egg of boss 1 ({@link
 * com.b3dgs.lionheart.actor.boss.brood.Egg}): it starts upwards at {@value #START_SPEED} pixel per step and gains
 * {@value #GAIN} downwards each step, forward at the speed its thrower gives ({@link #launch(double, double)}). It
 * hurts and cannot be hit. Once the middle of its picture is under the ground line its thrower gives, it explodes (the
 * effect 12 of an explosion).
 */
public final class LobbedShot implements ActorBehaviour
{
    /** Speed at the start, pixels per step, downwards. */
    public static final double START_SPEED = -1.75;
    /** Gain of speed per step, pixels, downwards. */
    public static final double GAIN = 0.25;

    /** Forward speed, pixels per step, to the right. */
    private double speedX;
    /** Vertical speed, pixels per step, downwards. */
    private double speedY = START_SPEED;
    /** Middle of its picture under the ground line, pixels, downwards; negative above it. */
    private double depth = Double.NaN;
    /** The ground line, meters, y upwards. */
    private double ground;

    /**
     * Create the behaviour.
     */
    public LobbedShot()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
    }

    /**
     * Throw it.
     *
     * @param forward The forward speed, pixels per step, to the right.
     * @param groundLine The ground line, meters, y upwards.
     */
    public void launch(double forward, double groundLine)
    {
        speedX = forward;
        ground = groundLine;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (Double.isNaN(depth))
        {
            final double middle = actors.getTransformable(id).getY() - actor.getKind().getSheet().cellHeight() / 2.0;
            depth = Scale.toPixels(ground - middle);
        }
        depth += speedY;
        actor.setMotion(Scale.toMeters(speedX), -Scale.toMeters(speedY));
        speedY += GAIN;
        if (depth > 0.0)
        {
            actors.explode(id);
        }
    }

    /**
     * Get the forward speed.
     *
     * @return The speed, pixels per step, to the right.
     */
    public double getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the place of the middle of its picture under the ground line.
     *
     * @return The depth, pixels, downwards; negative above the line, {@link Double#NaN} before its first step.
     */
    public double getDepth()
    {
        return depth;
    }
}
