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
package com.b3dgs.lionheart.actor.eruption;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 57: a fire ball of the arc (docs/reference/specs/objects-swamp-tower.md, "Type 57: fire ball of the arc"). It
 * hurts and cannot be hit; it falls, disappears on the ground without an explosion unless the bit 0 of its record lets
 * it through, and dissolves after its life.
 *
 * <p>
 * Parameter 5: the x speed, 16 = 1 pixel per step, positive to the right; 6: the upward speed, 16 = 1 pixel per step;
 * 7: the steps before it dissolves, 0 or less never. Its speeds are positive to the right and down.
 */
public final class ArcBall implements ActorBehaviour
{
    /** Factor of the speeds: 16 gives one pixel per step. */
    static final int SPEED_FACTOR = 4096;
    /** Gravity, 16.16 per step. */
    static final int GRAVITY = 16_384;
    /** Highest speed downwards, 16.16 (10 pixels per step). */
    static final int FALL_LIMIT = 655_360;
    /** Column of the scan right of the position, pixels ({@code x + 8}). */
    private static final int SCAN_X = 8;
    /** Bit of the record: through the ground. */
    private static final int BIT_THROUGH = 1;
    /** Parameter of the speed x. */
    private static final int PARAM_SPEED_X = 5;
    /** Parameter of the upward speed. */
    private static final int PARAM_SPEED_Y = 6;
    /** Parameter of the life. */
    private static final int PARAM_LIFE = 7;

    /** Speed x, 16.16, positive to the right. */
    private int speedX;
    /** Speed y, 16.16, positive down. */
    private int speedY;
    /** Steps before it dissolves, negative for never. */
    private int life;
    /** {@code true} once it dissolves. */
    private boolean dissolving;

    /**
     * Create the behaviour.
     */
    public ArcBall()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        final Placed placed = actor.getRecord();
        speedX = placed.getParam(PARAM_SPEED_X) * SPEED_FACTOR;
        speedY = -placed.getParam(PARAM_SPEED_Y) * SPEED_FACTOR;
        life = placed.getParam(PARAM_LIFE);
        dissolving = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final int code = actor.getAnimation().advance();
        if (dissolving && code == ActorAnimation.END)
        {
            actors.erase(id);
        }
        else
        {
            live(actor);
            if ((actor.getRecord().getFlags() & BIT_THROUGH) == 0 && speedY >= 0 && isOnGround(actors, id, actor))
            {
                actors.erase(id);
            }
            else
            {
                speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
                actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(speedY));
            }
        }
    }

    /**
     * Count the life: at its end it dissolves (point 2); a life of 0 never ends.
     *
     * @param actor Its trait.
     */
    private void live(Actor actor)
    {
        if (life >= 0)
        {
            life--;
            if (life == 0)
            {
                dissolving = true;
                actor.getAnimation().start(Chunks.MOVE, 1);
            }
        }
    }

    /**
     * Tell if its feet reach the ground found over 2 cells under {@code y + b - 16}.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} on the ground.
     */
    private static boolean isOnGround(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        final double baseLine = actor.getKind().getFile().baseLine();
        final double feet = transformable.getY() - baseLine;
        final boolean found = ground.find(transformable.getX() + Scale.toMeters(SCAN_X),
                                          feet + Scale.toMeters(ActorUnits.SCAN_START),
                                          ActorUnits.SCAN_CELLS);
        final int feetLine = ActorUnits.y(transformable.getY()) + (int) Math.round(Scale.toPixels(baseLine));
        return found && feetLine >= ActorUnits.y(ground.getHeight());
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

    /**
     * Tell if it dissolves.
     *
     * @return {@code true} once its life is over.
     */
    public boolean isDissolving()
    {
        return dissolving;
    }
}
