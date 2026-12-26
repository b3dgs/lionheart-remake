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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;

/**
 * Type 93, {@code FeuerKotzer2}: a spitter of 6_1 that flies to three places of the screen, turns to the hero and
 * shoots at him (docs/reference/specs/objects-castle-flight.md, "93 FeuerKotzer2"). No parameter; it looks to the
 * right at the start. Its animation advances, then hit rule C ({@link FlashHits}). Relative to the screen:
 * <ol>
 * <li>choose, in its first step and after each attack: the place {@code i} of {@link #PLACES} on the screen, aimed at 2
 * pixels by step, {@code n = dist >> 1}; a turn first when the place is behind it; with {@code i} = 3 it flees, after
 * a turn if it looks to the right;</li>
 * <li>move: {@code n} steps, then rest; at the {@value #REST}th step of rest it attacks, after a turn if the hero is
 * behind it;</li>
 * <li>attack: shots {@value #SHOT_1}, {@value #SHOT_2} and {@value #SHOT_3} steps after its start, aimed at
 * ({@code heroX}, {@code heroY - 22}) at 2 pixels by step, from (x, y + 24), effect of its value
 * {@value #SHOT_SOUND}; {@value #ATTACK} steps after its start it chooses;</li>
 * <li>turn: {@value #TURN} steps without movement, then the mode chosen before;</li>
 * <li>flee: {@value #FLEE} pixels to the left.</li>
 * </ol>
 * The animation of a turn is chosen by the direction it looks at, before the turn except for the turn before the
 * flight, where the direction changes first: that one plays the turn from left to right although it turns to the left.
 */
public final class TurningFireSpitter implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Mode: it moves to its place, then rests. */
    public static final int MOVE = 0;
    /** Mode: it attacks. */
    public static final int ATTACK_MODE = 1;
    /** Mode: it turns. */
    public static final int TURN_MODE = 2;
    /** Mode: it flees. */
    public static final int FLEE_MODE = 3;
    /** Places on the screen, pixels: x, y. */
    static final int[][] PLACES =
    {
        {
            30, 20
        },
        {
            240, 160
        },
        {
            250, 30
        }
    };
    /** Step of rest when the attack starts. */
    static final int REST = 10;
    /** Step of the attack of the first shot. */
    static final int SHOT_1 = 10;
    /** Step of the attack of the second shot. */
    static final int SHOT_2 = 30;
    /** Step of the attack of the third shot. */
    static final int SHOT_3 = 50;
    /** Steps of an attack. */
    static final int ATTACK = 60;
    /** Steps of a turn. */
    static final int TURN = 20;
    /** Speed to the left when it flees, pixels by step. */
    static final int FLEE = 2;
    /** Speed of the flight and of the shots, 1/16 pixel by step: 2 pixels. */
    static final int AIM_SPEED = 32;
    /** Line of a shot under the position, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int SHOT_Y = 24;
    /** Height of the aim over the feet of the hero, pixels. */
    static final int AIM_HEIGHT = 22;

    /** The mode. */
    private int mode = MOVE;
    /** The mode after the turn. */
    private int next = MOVE;
    /** {@code true} while it looks to the right. */
    private boolean right = true;
    /** The next place, 0 to 3. */
    private int place;
    /** The aimed speed, 16.16, right and down, {@code null} before the first choice. */
    private int[] speed;
    /** Steps of movement left. */
    private int moves;
    /** Steps spent in the rest, the attack or the turn. */
    private int counter;

    /**
     * Create the behaviour.
     */
    public TurningFireSpitter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        right = true;
        actor.getAnimation().start(Chunks.MOVE, 0);
        speed = null;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (FlashHits.check(actors, id, actor, FlashHits.FLASH))
        {
            return;
        }
        if (speed == null)
        {
            choose(actors, id, actor);
        }
        switch (mode)
        {
            case MOVE -> move(actors, id, actor);
            case ATTACK_MODE -> attack(actors, id, actor);
            case TURN_MODE -> turn(actors, actor);
            default -> actor.setMotion(ScreenUnits.screen(actors, -FLEE * ActorUnits.ONE), 0.0);
        }
        actor.setFrameOffset(0.0);
    }

    /**
     * Choose the next place on the screen, or flee after three.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void choose(Actors actors, long id, Actor actor)
    {
        speed = new int[2];
        counter = 0;
        if (place >= PLACES.length)
        {
            if (right)
            {
                right = false;
                startTurn(actor, FLEE_MODE);
            }
            else
            {
                mode = FLEE_MODE;
            }
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int dx = ScreenUnits.screenX(actors) + PLACES[place][0] - ActorUnits.x(transformable.getX());
        final int dy = ActorUnits.y(Flight.get(actors).getScreenTop(actors, id)) + PLACES[place][1]
                       - ActorUnits.y(transformable.getY());
        speed = ActorUnits.aim(dx, dy, AIM_SPEED);
        moves = ActorUnits.distance(dx, dy) >> 1;
        place++;
        if (isBehind(dx))
        {
            startTurn(actor, MOVE);
            right = !right;
        }
        else
        {
            startMove(actor, MOVE);
        }
    }

    /**
     * Tell if a distance is behind it.
     *
     * @param dx The distance x, pixels, to the right.
     * @return {@code true} if behind.
     */
    private boolean isBehind(int dx)
    {
        return right ? dx < 0 : dx > 0;
    }

    /**
     * Start a turn: its animation by the direction it looks at now.
     *
     * @param actor Its trait.
     * @param after The mode after the turn.
     */
    private void startTurn(Actor actor, int after)
    {
        actor.getAnimation().start(Chunks.TURN, right ? 0 : 1);
        mode = TURN_MODE;
        next = after;
        counter = 0;
    }

    /**
     * Start a mode with the animation of the move by its direction.
     *
     * @param actor Its trait.
     * @param started The mode.
     */
    private void startMove(Actor actor, int started)
    {
        actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        mode = started;
        counter = 0;
    }

    /**
     * Move for {@code n} steps, then rest and attack, after a turn if the hero is behind it.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void move(Actors actors, long id, Actor actor)
    {
        if (moves > 0)
        {
            moves--;
            actor.setMotion(ScreenUnits.screen(actors, speed[0]), ActorUnits.down(speed[1]));
            return;
        }
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter++;
        if (counter >= REST)
        {
            final long hero = actors.findHero(id);
            final int dx = hero == World.NO_OBJECT
                    ? 0
                    : ActorUnits.heroX(actors, hero) - ActorUnits.x(actors.getTransformable(id).getX());
            if (isBehind(dx))
            {
                startTurn(actor, ATTACK_MODE);
                right = !right;
            }
            else
            {
                mode = ATTACK_MODE;
                counter = 0;
            }
        }
    }

    /**
     * Attack: three aimed shots, then the next choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void attack(Actors actors, long id, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter++;
        if (counter == SHOT_1 || counter == SHOT_2 || counter == SHOT_3)
        {
            shoot(actors, id, actor);
        }
        else if (counter >= ATTACK)
        {
            choose(actors, id, actor);
            if (mode == MOVE && moves > 0)
            {
                moves--;
                actor.setMotion(ScreenUnits.screen(actors, speed[0]), ActorUnits.down(speed[1]));
            }
        }
    }

    /**
     * Turn without movement, then go on with the mode chosen before.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void turn(Actors actors, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter++;
        if (counter >= TURN)
        {
            startMove(actor, next);
        }
    }

    /**
     * Shoot at ({@code heroX}, {@code heroY - 22}) from (x, y + 24), a shot of type 19 not breakable.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void shoot(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        final long hero = actors.findHero(id);
        if (kind != null && hero != World.NO_OBJECT)
        {
            final Transformable transformable = actors.getTransformable(id);
            final int x = ActorUnits.x(transformable.getX());
            final int y = ActorUnits.y(transformable.getY()) + SHOT_Y;
            final int[] aimed = ActorUnits.aim(ActorUnits.heroX(actors, hero) - x,
                                          ActorUnits.heroY(actors, hero) - AIM_HEIGHT - y,
                                          AIM_SPEED);
            ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW, ShotParams.of(-aimed[0], -aimed[1], 0, 0));
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
        }
    }

    /**
     * Get the mode.
     *
     * @return {@link #MOVE}, {@link #ATTACK_MODE}, {@link #TURN_MODE} or {@link #FLEE_MODE}.
     */
    int getMode()
    {
        return mode;
    }

    /**
     * Tell if it looks to the right.
     *
     * @return {@code true} if to the right.
     */
    boolean isRight()
    {
        return right;
    }

    /**
     * Get the next place.
     *
     * @return The place, 0 to 3.
     */
    int getPlace()
    {
        return place;
    }
}
