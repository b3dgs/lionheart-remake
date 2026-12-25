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
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 83: a flyer of the ride that arrives, drops its balls on the hero and leaves (docs/reference/specs/
 * objects-castle-flight.md, "83 ReitFlugi1"), created by the generators of 5_1. Hit rule B; its speeds are relative to
 * the screen.
 *
 * <p>
 * Parameter 1: the number of balls; 2: the pause; 3 and 4: the distance to fly. Values of the type file:
 * {@code ballEnemy} the object of the set of a ball, {@code ballSound} its effect.
 */
public final class AimingFlyer implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Name of the value of the type file: the effect of a ball. */
    public static final String BALL_SOUND = "ballSound";
    /** Phase: it flies to its place. */
    public static final int ARRIVE = 0;
    /** Phase: it drops its balls. */
    public static final int ATTACK = 1;
    /** Phase: it leaves. */
    public static final int LEAVE = 2;
    /** Speed of the arrival, 1/16 pixel: 4 pixels by step. */
    static final int ARRIVE_SPEED = 64;
    /** Speed of the attack, 16.16, to the right: 1 to the left. */
    static final int ATTACK_X = -ActorUnits.ONE;
    /** Speed of the leave, 16.16, to the right and down: 2 to the left, 2 up. */
    static final int LEAVE_SPEED = -2 * ActorUnits.ONE;
    /** Margin out of the left of the screen that removes it, pixels ({@code x + 50 < screenX}). */
    static final int LEFT_MARGIN = 50;
    /**
     * Place of a ball from the position, pixels: (6, 12)
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int BALL_X = 6;
    /** Place of a ball from the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int BALL_Y = 12;
    /** Shift of the distance into the steps of the arrival ({@code dist >> 2}). */
    private static final int STEPS_SHIFT = 2;
    /** Parameter of the number of balls. */
    private static final int PARAM_SHOTS = 1;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 2;
    /** Parameter of the distance x. */
    private static final int PARAM_DX = 3;
    /** Parameter of the distance y. */
    private static final int PARAM_DY = 4;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The phase. */
    private int phase;
    /** The speeds of the arrival, 16.16, right and down; {@code null} before the first step. */
    private int[] speed;
    /** Steps of the phase left, or before the next ball. */
    private int counter;
    /** Balls dropped. */
    private int shots;

    /**
     * Create the behaviour.
     */
    public AimingFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        phase = ARRIVE;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        if (speed == null)
        {
            final int dx = placed.getParam(PARAM_DX);
            final int dy = placed.getParam(PARAM_DY);
            speed = ActorUnits.aim(dx, dy, ARRIVE_SPEED);
            counter = (ActorUnits.distance(dx, dy) >> STEPS_SHIFT) + 1;
        }
        if (ScreenUnits.isLeftOfScreen(actors, id, LEFT_MARGIN))
        {
            actors.erase(id);
        }
        else
        {
            actor.getAnimation().advance();
            if (!hits.check(actors, id, actor, HitCheck.NO_PUSH))
            {
                move(actors, id, actor, placed);
            }
        }
    }

    /**
     * Move by the phase.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void move(Actors actors, long id, Actor actor, Placed placed)
    {
        switch (phase)
        {
            case ARRIVE -> arrive(actors, actor);
            case ATTACK -> attack(actors, id, actor, placed);
            default -> actor.setMotion(ScreenUnits.screen(actors, LEAVE_SPEED), ActorUnits.down(LEAVE_SPEED));
        }
    }

    /**
     * Fly to the place with the aimed speed, for {@code n + 1} steps.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void arrive(Actors actors, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, speed[0]), ActorUnits.down(speed[1]));
        counter--;
        if (counter <= 0)
        {
            phase = ATTACK;
            counter = 0;
        }
    }

    /**
     * Drop the balls, one at once then one every pause + 1 steps, going 1 pixel to the left of the screen.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void attack(Actors actors, long id, Actor actor, Placed placed)
    {
        actor.setMotion(ScreenUnits.screen(actors, ATTACK_X), 0.0);
        counter--;
        if (counter < 0)
        {
            counter = placed.getParam(PARAM_PAUSE);
            drop(actors, id, actor);
            shots++;
            if (shots >= placed.getParam(PARAM_SHOTS))
            {
                phase = LEAVE;
            }
        }
    }

    /**
     * Drop a ball at (x + 6, y + 12).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void drop(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + BALL_X,
                         ActorUnits.y(transformable.getY()) + BALL_Y,
                         Placed.LARGE_WINDOW);
            ActorUnits.sound(actors, id, actor, BALL_SOUND);
        }
    }

    /**
     * Get the phase.
     *
     * @return {@link #ARRIVE}, {@link #ATTACK} or {@link #LEAVE}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Get the balls dropped.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }
}
