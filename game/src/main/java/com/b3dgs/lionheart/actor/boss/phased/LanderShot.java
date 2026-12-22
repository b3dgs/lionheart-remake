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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 80: the shot of the statue (docs/reference/specs/bosses.md, "Boss 7: before the demon", "Statue shot"): a
 * straight line at the speed of its parameters, 16.16 pixels per step right and down positive. It hurts. Hit by the
 * sword: effect 7, its x speed reversed, its y speed 0, it cannot be hit again and still hurts. Sent back, it explodes
 * when it touches the box of the statue reduced by 16 pixels on the left and the right and 6 above and below, and the
 * statue takes a point in its next routine. Any shot explodes on the ground of the statue, or when it touches the hero
 * as the common shot (docs/game.md, open point of G20), and is erased out of the map.
 */
public final class LanderShot implements ActorBehaviour
{
    /** Reduction of the box of the statue on the left and the right, pixels. */
    static final int SIDE_REDUCTION = 16;
    /** Reduction of the box of the statue above and below, pixels. */
    static final int HEIGHT_REDUCTION = 6;
    /** Index of the parameter of the speed x. */
    private static final int PARAM_X = 1;
    /** Index of the parameter of the speed y. */
    private static final int PARAM_Y = 2;

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** Speed x, 16.16 pixels per step, right positive. */
    private int speedX;
    /** Speed y, 16.16 pixels per step, down positive. */
    private int speedY;
    /** {@code true} once sent back by the sword. */
    private boolean sentBack;

    /**
     * Create the behaviour.
     */
    public LanderShot()
    {
        super();
    }

    /**
     * Get the parameters of a shot.
     *
     * @param speedX The speed x, 16.16 pixels per step, right positive.
     * @param speedY The speed y, 16.16 pixels per step, down positive.
     * @return The parameters.
     */
    static int[] params(int speedX, int speedY)
    {
        return new int[]
        {
            speedX, speedY
        };
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE);
        final Placed placed = actor.getRecord();
        speedX = placed.getParam(PARAM_X);
        speedY = placed.getParam(PARAM_Y);
        x = MapUnits.x(actors, id);
        y = MapUnits.y(actors, id);
        sentBack = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (actor.getContacts().isGotHit() && !sentBack)
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            speedX = -speedX;
            speedY = 0;
            sentBack = true;
            actor.clear(Actor.HITABLE);
        }
        if (actor.getContacts().isTouched() || isOnGround(actors, id) || sentBack && touchesStatue(actors, id))
        {
            actors.explode(id);
        }
        else
        {
            x += speedX / (double) ActorUnits.ONE;
            y += speedY / (double) ActorUnits.ONE;
            if (y > MapUnits.mapHeight(actors) || x < -Scale.TILE_PIXELS)
            {
                actors.erase(id);
            }
            else
            {
                MapUnits.moveTo(actors, id, actor, x, y);
            }
        }
    }

    /**
     * Tell if it reached the ground of the statue.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if its bottom is on or under the ground.
     */
    private static boolean isOnGround(Actors actors, long id)
    {
        final double floor = PhasedFight.get(actors).getFloor();
        return !Double.isNaN(floor) && actors.getBottom(id) <= MapUnits.toMetersY(actors, floor);
    }

    /**
     * Tell if it touches the box of the statue reduced by 16 pixels on the sides and 6 above and below; the statue then
     * takes a point.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if it touches it.
     */
    private static boolean touchesStatue(Actors actors, long id)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        final long statue = fight.getStatue();
        if (!actors.exists(statue) || actors.get(statue).isErased())
        {
            return false;
        }
        final double side = Scale.toMeters(SIDE_REDUCTION);
        final double height = Scale.toMeters(HEIGHT_REDUCTION);
        final boolean touches = actors.getRight(id) >= actors.getLeft(statue) + side
                                && actors.getLeft(id) <= actors.getRight(statue) - side
                                && actors.getBottom(id) < actors.getTop(statue) - height
                                && actors.getTop(id) > actors.getBottom(statue) + height;
        if (touches)
        {
            fight.hitStatue();
        }
        return touches;
    }

    /**
     * Tell if it was sent back by the sword.
     *
     * @return {@code true} once hit.
     */
    public boolean isSentBack()
    {
        return sentBack;
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 16.16 pixels per step, right positive.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16 pixels per step, down positive.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
