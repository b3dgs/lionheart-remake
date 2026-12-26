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
package com.b3dgs.lionheart.actor.scroller;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotField;

/**
 * Type 86, {@code FireBall}: a fire ball of the dragon of the hero, outside a boss part
 * (docs/reference/specs/objects-castle-flight.md, "86 FireBall"; collisions.md, "Fire balls of the flight", requirement
 * B9). Parameters of its record: its number 0 to 2, its own vertical speed (16.16, down), its animation part (1
 * straight, 2 up, 3 down). Each step:
 * <ol>
 * <li>removed beyond {@value #RIGHT} pixels right of the screen and beyond the right of the window of the logic
 * ({@link com.b3dgs.lionheart.actor.ActorGround#getWindowRight()}, owner: it lives to the edge of the frame; the same
 * in every view, docs/remake/views.md, "Decisions", 3), or if it touched an enemy in the step before;</li>
 * <li>when its number is the fire ball tested ({@link FlightRider#getTested()}), each object that can be hit and is
 * shown, whose box meets its own, is struck with the strength {@value #STRENGTH} whatever the last stroke of the hero
 * was, several in the same step; it then disappears;</li>
 * <li>its picture advances;</li>
 * <li>it moves by {@value #SPEED} pixels plus the forced scrolling to the right, and vertically by its own speed plus
 * {@value Mount#SPEED} pixels up or down with the order of the joystick: it follows the dragon. No wall stops it.</li>
 * </ol>
 */
public final class MountFireBall implements ActorBehaviour
{
    /** Strength of a fire ball against an object (collisions.md, "Fire balls of the flight": 35). */
    public static final int STRENGTH = 35;
    /** Own speed to the right, pixels by step (objects-castle-flight.md, "86 FireBall"). */
    static final int SPEED = 6;
    /** Columns right of the screen from which it is removed. */
    static final int RIGHT = 280;
    /** Parameter of its number. */
    private static final int PARAM_NUMBER = 1;
    /** Parameter of its own vertical speed. */
    private static final int PARAM_SPEED = 2;
    /** Parameter of its animation part. */
    private static final int PARAM_PART = 3;
    /** Parameter of the player whose dragon spat it. */
    private static final int PARAM_PLAYER = 4;
    /**
     * Animation part of the straight fire ball, as the specs count them (objects-castle-flight.md, "86 FireBall": 1
     * straight, 2 up, 3 down); the parts of {@link com.b3dgs.lionheart.actor.ActorAnimation} count from 0.
     */
    private static final int PART_STRAIGHT = 1;

    /** Its number, 0 to 2. */
    private int number;
    /** Player whose dragon spat it. */
    private int player;
    /** Its own vertical speed, 16.16, down. */
    private int speedY;
    /** It touched an object in the last step. */
    private boolean touched;

    /**
     * Create the behaviour.
     */
    public MountFireBall()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        final Placed placed = actor.getRecord();
        number = placed.getParamCount() >= PARAM_NUMBER ? placed.getParam(PARAM_NUMBER) : 0;
        speedY = placed.getParamCount() >= PARAM_SPEED ? placed.getParam(PARAM_SPEED) : 0;
        final int part = placed.getParamCount() >= PARAM_PART ? placed.getParam(PARAM_PART) : PART_STRAIGHT;
        player = placed.getParamCount() >= PARAM_PLAYER ? placed.getParam(PARAM_PLAYER) : 0;
        actor.getAnimation().start(Chunks.MOVE, part - PART_STRAIGHT);
        touched = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final int screen = ActorUnits.x(actors.getGround().getScreenX());
        final int right = Math.max(screen + RIGHT, ActorUnits.x(actors.getGround().getWindowRight()));
        if (touched || ActorUnits.x(transformable.getX()) > right)
        {
            actors.erase(id);
            return;
        }
        final FlightRider flight = Flight.get(actors).getRider(player);
        if (number == flight.getTested())
        {
            touched = strike(actors, id);
        }
        actor.getAnimation().advance();
        final int follow = Mount.getMove(flight.isUp(), flight.isDown()) * ActorUnits.ONE;
        actor.setMotion(ActorUnits.right(SPEED * ActorUnits.ONE + ShotField.get(actors).getForceX()),
                        ActorUnits.down(speedY + follow));
    }

    /**
     * Strike each object that can be hit, shown, whose box meets the box of the fire ball
     * (collisions.md, "Fire balls of the flight").
     * 
     * @param actors The actors of the play.
     * @param id The fire ball.
     * @return {@code true} if it touched one.
     */
    private static boolean strike(Actors actors, long id)
    {
        final double left = actors.getLeft(id);
        final double right = actors.getRight(id);
        final double top = actors.getTop(id);
        final double bottom = actors.getBottom(id);
        boolean hit = false;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long other = actors.getOrdered(i);
            if (other != id && actors.exists(other))
            {
                final Actor enemy = actors.get(other);
                final boolean across = left < actors.getRight(other) && right > actors.getLeft(other);
                final boolean along = bottom < actors.getTop(other) && top > actors.getBottom(other);
                if (enemy.isShown() && across && along)
                {
                    hit |= enemy.strike(STRENGTH, Actor.RIGHT);
                }
            }
        }
        return hit;
    }
}
