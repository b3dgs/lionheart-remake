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
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 30: a ball that bounces on the ground and the slopes and turns at the walls (docs/reference/specs/
 * objects-swamp-tower.md, "Type 30: ball"). It does not stop while it flashes.
 *
 * <p>
 * Parameter 1: the x speed, 16 = 1 pixel per step; 2: the hit points, negative when it cannot be hit. Value of the type
 * file: {@code bounceSound} the effect of a strong bounce. Its speeds are positive to the right and down.
 */
public final class BouncingBall implements ActorBehaviour
{
    /** Name of the value of the type file: the effect of a strong bounce. */
    public static final String BOUNCE_SOUND = "bounceSound";
    /** Factor of the x speed: 16 gives one pixel per step. */
    static final int SPEED_FACTOR = 4096;
    /** Start speed y, 16.16, positive down: up 2 pixels per step. */
    static final int START_Y = -131_072;
    /** Gravity, 16.16 per step. */
    static final int GRAVITY = 8192;
    /** Highest speed downwards, 16.16. */
    static final int FALL_LIMIT = 262_144;
    /** Steps of flash after a hit. */
    static final int FLASH = 15;
    /** Bounce speed y above which the effect is played, 16.16. */
    static final int LOUD = 12_288;
    /** Highest height of the ground over the feet that is a landing, pixels. */
    static final int LANDING = 8;
    /** Factor {@code k1} by slope row (objects-swamp-tower.md, "Type 30: ball"). */
    static final int[] K1 =
    {
        256, 240, 224, 208
    };
    /** Factor {@code k2} by slope row. */
    static final int[] K2 =
    {
        -170, -160, -149, -138
    };
    /** Factor {@code k3} by slope row, the even slope; negated for the odd one. */
    static final int[] K3 =
    {
        0, 32, 64, 96
    };
    /** Factor {@code k4} by slope row, the even slope; negated for the odd one. */
    static final int[] K4 =
    {
        0, 100, 50, 25
    };
    /** Shift of the speeds before the bounce ({@code >> 8}). */
    private static final int SHIFT = 8;
    /** Width of the wall test for a ball going left, pixels ({@code x + 16}). */
    private static final int WALL_LEFT_X = 16;
    /** Middle of the ball, pixels ({@code x + 8}). */
    private static final int MIDDLE = 8;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 1;
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 2;

    /** Speed x, 16.16, positive to the right. */
    private int speedX;
    /** Speed y, 16.16, positive down. */
    private int speedY;
    /** {@code true} if it can be hit. */
    private boolean hitable;

    /**
     * Bounce on a ground (point 4).
     *
     * @param speedX The speed x, 16.16, positive to the right.
     * @param speedY The speed y, 16.16, positive down.
     * @param slope The slope code of the ground, 0 to 7.
     * @return The new speeds x and y.
     */
    static int[] bounce(int speedX, int speedY, int slope)
    {
        final int row = Math.min(K1.length - 1, slope >> 1);
        final boolean odd = (slope & 1) != 0;
        final int k3 = odd ? -K3[row] : K3[row];
        final int k4 = odd ? -K4[row] : K4[row];
        final int a = speedX >> SHIFT;
        final int c = speedY >> SHIFT;
        return new int[]
        {
            a * K1[row] + Math.abs(c) * k4, c * K2[row] + a * k3
        };
    }

    /**
     * Create the behaviour.
     */
    public BouncingBall()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final int points = actor.getRecord().getParam(PARAM_HITS);
        hitable = points >= 0;
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | (hitable ? Actor.HITABLE : 0));
        actor.setHitPoints(hitable ? points : Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        speedX = actor.getRecord().getParam(PARAM_SPEED) * SPEED_FACTOR;
        speedY = START_Y;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (hitable)
        {
            hit(actors, id, actor);
        }
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        final double baseLine = actor.getKind().getFile().baseLine();
        final double scan = transformable.getY() - baseLine + Scale.toMeters(ActorUnits.SCAN_START);
        final double wallX = transformable.getX() + (speedX < 0 ? Scale.toMeters(WALL_LEFT_X) : 0.0);
        ground.find(wallX, scan, ActorUnits.SCAN_CELLS);
        final int wall = speedX >= 0 ? ActorGround.WALL_RIGHT : ActorGround.WALL_LEFT;
        if ((ground.getValue() & wall) != 0)
        {
            speedX = -speedX;
        }
        final boolean found = ground.find(transformable.getX() + Scale.toMeters(MIDDLE), scan, ActorUnits.SCAN_CELLS);
        if (ground.isHurting())
        {
            actors.explode(id);
            speedX = 0;
            speedY = 0;
        }
        else
        {
            if (found)
            {
                land(actors, id, actor, transformable);
            }
            speedY = Math.min(FALL_LIMIT, speedY + GRAVITY);
            actor.setMotion(ActorUnits.right(speedX), ActorUnits.down(speedY));
        }
    }

    /**
     * Bounce on the ground found 0 to 8 pixels above the feet (point 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void land(Actors actors, long id, Actor actor, Transformable transformable)
    {
        final ActorGround ground = actors.getGround();
        final double baseLine = actor.getKind().getFile().baseLine();
        final int feetLine = ActorUnits.y(transformable.getY()) + (int) Math.round(Scale.toPixels(baseLine));
        final int groundLine = ActorUnits.y(ground.getHeight());
        if (groundLine <= feetLine && groundLine >= feetLine - LANDING)
        {
            transformable.setPosition(transformable.getX(), ground.getHeight() + baseLine);
            final int[] bounced = bounce(speedX, speedY, ground.getSlope());
            speedX = bounced[0];
            speedY = bounced[1];
            if (speedY > LOUD || speedY <= -LOUD)
            {
                ActorUnits.sound(actors, id, actor, BOUNCE_SOUND);
            }
        }
    }

    /**
     * Take the strokes: it flashes without stopping, and explodes without points (point 2).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void hit(Actors actors, long id, Actor actor)
    {
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setFlashSteps(FLASH);
            actor.hit(actor.getContacts().getStrength());
            if (actor.isDead())
            {
                actors.explode(id);
            }
        }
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
