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
package com.b3dgs.lionheart.actor.climber;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * The poison ball of the big spider (docs/reference/specs/objects-swamp-tower.md, "Type 28: big spider"): it flies by
 * its own speeds, bursts on a wall, the ground or too low under the spider, and a hit slows it.
 */
final class SpiderBall
{
    /** The ball under the top of the body, pixels. */
    private static final int BALL_Y = 47 - 24;
    /** Speed of the ball to the left, 16.16 pixels, 1.5. */
    private static final int BALL_SPEED_X = 98_304;
    /** Speed of the ball upwards, 16.16 pixels, 3. */
    private static final int BALL_SPEED_Y = 196_608;
    /** Gravity of the ball, 16.16 pixels. */
    private static final int BALL_GRAVITY = 4096;
    /** Slowing of the ball by a hit, 16.16 pixels. */
    private static final int BALL_SLOW = 16_384;
    /** The ball bursts when this far under the spider, pixels. */
    private static final int BALL_DEPTH = 256;
    /** The ball bursts at the left of this x, pixels. */
    private static final int BALL_LEFT = 16;
    /** Scan of the ball: right of its x, pixels. */
    private static final int BALL_SCAN_X = 8;
    /** Scan of the ball: the line under its y, pixels. */
    private static final int BALL_SCAN_Y = 13;
    /** Cells of the scan of the ball. */
    private static final int BALL_CELLS = 2;
    /** Start of the scan of the ball over its line, pixels. */
    private static final int BALL_START = 16;
    /** One pixel, 16.16. */
    private static final int PIXEL = 0x10000;
    /** Name of the animation of the burst of the ball. */
    private static final String DIE_CHUNK = "die";

    /** The ball, {@link World#NO_OBJECT} without. */
    private long ball = World.NO_OBJECT;
    /** Position of the ball, 16.16 pixels, y downwards. */
    private int ballX;
    /** Position of the ball, 16.16 pixels, y downwards. */
    private int ballY;
    /** Speed of the ball to the left, 16.16 pixels. */
    private int ballSpeedX;
    /** Speed of the ball upwards, 16.16 pixels. */
    private int ballSpeedY;
    /** {@code true} when the ball bursts. */
    private boolean burst;

    /**
     * Create the ball.
     */
    SpiderBall()
    {
        super();
    }

    /**
     * Create the ball at the mouth.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    void create(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, HuntingClimber.BALL_ENEMY);
        final Transformable transformable = actors.getTransformable(id);
        ballX = ActorUnits.x(transformable.getX()) * PIXEL;
        ballY = (ActorUnits.y(transformable.getY()) + BALL_Y) * PIXEL;
        ballSpeedX = BALL_SPEED_X;
        ballSpeedY = BALL_SPEED_Y;
        burst = false;
        if (kind != null)
        {
            ball = ActorUnits.create(actors,
                                kind,
                                transformable.getX(),
                                transformable.getY() - Scale.toMeters(BALL_Y),
                                Placed.FORE_ENEMY | Placed.LARGE_WINDOW);
            final Actor part = actors.get(ball);
            part.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            part.getAnimation().start(Chunks.MOVE);
        }
    }

    /**
     * Move the ball and burst it.
     * 
     * @param actors The actors of the play.
     * @param id The spider.
     * @return {@code true} when the ball is gone, which ends the attack.
     */
    boolean move(Actors actors, long id)
    {
        boolean gone = !actors.exists(ball);
        if (!gone)
        {
            final Actor part = actors.get(ball);
            if (part.getContacts().isGotHit())
            {
                ballSpeedX -= BALL_SLOW;
            }
            if (!burst)
            {
                flyBall(actors, id, part);
            }
            else if (part.getAnimation().advance() == ActorAnimation.END)
            {
                remove(actors);
                gone = true;
            }
        }
        return gone;
    }

    /**
     * Fly the ball by its stored speeds, burst it on a wall, the ground or too low.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param part The trait of the ball.
     */
    private void flyBall(Actors actors, long id, Actor part)
    {
        part.getAnimation().advance();
        ballX -= ballSpeedX;
        ballY -= ballSpeedY;
        ballSpeedY -= BALL_GRAVITY;
        actors.getTransformable(ball)
              .setPosition(Scale.toMeters(ballX / (double) PIXEL), -Scale.toMeters(ballY / (double) PIXEL));
        if (ballSpeedY < 0)
        {
            final int x = Math.floorDiv(ballX, PIXEL);
            final int y = Math.floorDiv(ballY, PIXEL);
            final int spiderY = ActorUnits.y(actors.getTransformable(id).getY());
            if (y > spiderY + BALL_DEPTH || x < BALL_LEFT || isBallOnGround(actors, x, y))
            {
                burst = true;
                part.clear(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
                actors.sound(ball, HuntingClimber.SOUND_BURST);
                part.getAnimation().start(DIE_CHUNK);
            }
        }
    }

    /**
     * Tell if the ball touches the ground: a scan of 2 cells finds it at or above its line.
     * 
     * @param actors The actors of the play.
     * @param x The x of the ball, pixels.
     * @param y The y of the ball, pixels, downwards.
     * @return {@code true} on the ground.
     */
    private static boolean isBallOnGround(Actors actors, int x, int y)
    {
        final ActorGround ground = actors.getGround();
        final double line = -Scale.toMeters((double) y + BALL_SCAN_Y);
        return ground.find(Scale.toMeters((double) x + BALL_SCAN_X), line + Scale.toMeters(BALL_START), BALL_CELLS)
               && ground.getHeight() >= line;
    }

    /**
     * Remove the poison ball.
     * 
     * @param actors The actors of the play.
     */
    void remove(Actors actors)
    {
        if (actors.exists(ball))
        {
            actors.erase(ball);
        }
        ball = World.NO_OBJECT;
    }

    /**
     * Get the ball.
     * 
     * @return The ball, {@link World#NO_OBJECT} without.
     */
    long getId()
    {
        return ball;
    }
}
