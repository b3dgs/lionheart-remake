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
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;

/**
 * Type 88: a ball of the demon (docs/reference/specs/bosses.md, "Boss 7: the demon", "Ball"; "Horizontal speeds of the
 * 17 balls of boss 7"): its x speed is its parameter 1, 1/256 pixel per step, right positive; its y speed starts at 0
 * and gains 5/64 pixel downwards at each step. At the line {@value #BOUNCE_LINE}, once, its y speed becomes minus its
 * half, effect 2; then it falls through the ground and is erased out of the map. It hurts. Hit by the sword while it
 * falls: effect 7, its y speed reversed, its x speed 3 pixels the way of the stroke; hit while it rises, nothing. Sent
 * back, it does no harm to the demon.
 */
public final class ScatterBall implements ActorBehaviour
{
    /** Line of the bounce, pixels from the top of the map. */
    static final int BOUNCE_LINE = 432;
    /** Gravity, 1/256 pixel per step per step: 5/64 pixel. */
    static final int GRAVITY = 20;
    /** Speed x of a ball sent back, 1/256 pixel per step: 3 pixels. */
    static final int SENT_BACK = 768;
    /** Effect of the bounce. */
    static final int SOUND_BOUNCE = 2;
    /** Units of a pixel. */
    private static final double UNIT = 256.0;
    /** Index of the parameter of the speed x. */
    private static final int PARAM_X = 1;

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** Speed x, 1/256 pixel per step, right positive. */
    private int speedX;
    /** Speed y, 1/256 pixel per step, down positive. */
    private int speedY;
    /** {@code true} once bounced. */
    private boolean bounced;

    /**
     * Create the behaviour.
     */
    public ScatterBall()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE);
        speedX = actor.getRecord().getParam(PARAM_X);
        speedY = 0;
        bounced = false;
        x = MapUnits.x(actors, id);
        y = MapUnits.y(actors, id);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (actor.getContacts().isGotHit() && speedY > 0)
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            speedY = -speedY;
            speedX = SENT_BACK * actor.getContacts().getWay();
        }
        speedY += GRAVITY;
        x += speedX / UNIT;
        y += speedY / UNIT;
        if (!bounced && y >= BOUNCE_LINE)
        {
            bounced = true;
            speedY = -(speedY / 2);
            actors.sound(id, SOUND_BOUNCE);
        }
        if (y > MapUnits.mapHeight(actors))
        {
            actors.erase(id);
            return;
        }
        MapUnits.moveTo(actors, id, actor, x, y);
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 1/256 pixel per step, right positive.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 1/256 pixel per step, down positive.
     */
    public int getSpeedY()
    {
        return speedY;
    }

    /**
     * Tell if it bounced.
     *
     * @return {@code true} once bounced.
     */
    public boolean isBounced()
    {
        return bounced;
    }
}
