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
package com.b3dgs.lionheart.actor.launcher;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 32: a shot of the kettle, thrown upwards, falling until the ground or a wall (docs/reference/specs/
 * objects-swamp-tower.md, "Type 32: kettle shot"). Touching the hero does not destroy it; it cannot be hit.
 *
 * <p>
 * Parameter 1: the x speed, 16 = 1 pixel per step; 2: the upward speed, 32 = 1 pixel per step. Its speeds are
 * positive to the right and down.
 */
public final class ArcShot implements ActorBehaviour
{
    /** Factor of the x speed: 16 gives one pixel per step. */
    static final int SPEED_X_FACTOR = 4096;
    /** Factor of the upward speed: 32 gives one pixel per step. */
    static final int SPEED_Y_FACTOR = 2048;
    /** Gravity, 16.16 per step, without limit. */
    static final int GRAVITY = 8192;
    /** Column of the scan right of the position, pixels ({@code x + 4}). */
    private static final int SCAN_X = 4;
    /** Parameter of the speed x. */
    private static final int PARAM_SPEED_X = 1;
    /** Parameter of the upward speed. */
    private static final int PARAM_SPEED_Y = 2;

    /** Speed x, 16.16, positive to the right. */
    private int speedX;
    /** Speed y, 16.16, positive down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public ArcShot()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        speedX = actor.getRecord().getParam(PARAM_SPEED_X) * SPEED_X_FACTOR;
        speedY = -(actor.getRecord().getParam(PARAM_SPEED_Y) * SPEED_Y_FACTOR);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        final double baseLine = actor.getKind().getFile().baseLine();
        final double feet = transformable.getY() - baseLine;
        final boolean found = ground.find(transformable.getX() + Scale.toMeters(SCAN_X),
                                          feet + Scale.toMeters(ActorUnits.SCAN_START),
                                          ActorUnits.SCAN_CELLS);
        final int feetLine = ActorUnits.y(transformable.getY()) + (int) Math.round(Scale.toPixels(baseLine));
        final boolean landed = found && speedY >= 0 && feetLine >= ActorUnits.y(ground.getHeight());
        final int wall = speedX >= 0 ? ActorGround.WALL_RIGHT : ActorGround.WALL_LEFT;
        if (landed || (ground.getValue() & wall) != 0)
        {
            actors.explode(id);
            return;
        }
        speedY += GRAVITY;
        actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(speedY));
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 16.16, positive to the right.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16, positive down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
