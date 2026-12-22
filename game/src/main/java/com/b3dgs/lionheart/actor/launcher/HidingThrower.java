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
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 43: a man in a window who rises, throws a stone and hides again (docs/reference/specs/objects-swamp-tower.md,
 * "Type 43: window man"). He never hurts by contact and can be hit only after his throw, while he waits up. He is
 * drawn only above the line 32 pixels under his position.
 *
 * <p>
 * Parameter 1: the pause when hidden, steps. Values of the type file: {@code stoneEnemy} the object of the set of a
 * stone, {@code riseSound} the effect when he rises. Parts of {@code move}: 0 hidden and rising, 1 throwing, 2 going
 * down. His animation does not advance by itself.
 */
public final class HidingThrower implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a stone. */
    public static final String STONE_ENEMY = "stoneEnemy";
    /** Name of the value of the type file: the effect when he rises. */
    public static final String RISE_SOUND = "riseSound";
    /** State: down, still. */
    public static final int DOWN = 0;
    /** State: going up. */
    public static final int RISING = 1;
    /** State: up, still, nothing thrown. */
    public static final int UP = 2;
    /** State: up, still, just thrown. */
    public static final int THROWN = 3;
    /** State: up, still, waiting with {@code HITABLE}. */
    public static final int WAITING = 4;
    /** State: going down. */
    public static final int LOWERING = 5;
    /** Depth of the hidden man, pixels ({@code low} = 32). */
    static final int HIDDEN = 32;
    /** Move of a step up or down, pixels. */
    static final int MOVE = 2;
    /** Wait once up, before the throw, steps. */
    static final int WAIT_UP = 20;
    /** Wait after the throw, hit-able, steps. */
    static final int WAIT_THROWN = 50;
    /** Place of a stone from the position, pixels ({@code x + 8}). */
    static final int STONE_X = 8;
    /** Place of a stone from the position, pixels ({@code y + 17}). */
    static final int STONE_Y = 17;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The state, {@link #DOWN} to {@link #LOWERING}. */
    private int state;
    /** Depth under the position, pixels. */
    private int low;
    /** Countdown of a still state. */
    private int timer;

    /**
     * Create the behaviour.
     */
    public HidingThrower()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE, 0);
        state = DOWN;
        low = HIDDEN;
        timer = 0;
        final Transformable transformable = actors.getTransformable(id);
        actor.setClip(transformable.getY() - Scale.toMeters(HIDDEN));
        actor.setOffset(0.0, -Scale.toMeters(low));
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            switch (state)
            {
                case RISING -> rise();
                case LOWERING -> lower(actor);
                default -> still(actors, id, actor);
            }
        }
        actor.setOffset(0.0, -Scale.toMeters(low));
    }

    /**
     * Wait still, then do the next thing of the state.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void still(Actors actors, long id, Actor actor)
    {
        timer--;
        if (timer >= 0)
        {
            return;
        }
        switch (state)
        {
            case DOWN ->
            {
                state = RISING;
                ActorUnits.sound(actors, id, actor, RISE_SOUND);
            }
            case UP ->
            {
                throwStone(actors, id, actor);
                state = THROWN;
            }
            case THROWN -> afterThrow(actor);
            default ->
            {
                actor.clear(Actor.HITABLE);
                actor.getAnimation().nextPart();
                state = LOWERING;
            }
        }
    }

    /**
     * Wait after the throw, hitable again.
     * 
     * @param actor Its trait.
     */
    private void afterThrow(Actor actor)
    {
        actor.getAnimation().nextPart();
        actor.set(Actor.HITABLE);
        timer = WAIT_THROWN;
        state = WAITING;
    }

    /**
     * Go up, still at the top.
     */
    private void rise()
    {
        low -= MOVE;
        if (low <= 0)
        {
            low = 0;
            state = UP;
            timer = WAIT_UP;
        }
    }

    /**
     * Go down, still and hidden at the bottom.
     *
     * @param actor Its trait.
     */
    private void lower(Actor actor)
    {
        low += MOVE;
        if (low >= HIDDEN)
        {
            low = HIDDEN;
            state = DOWN;
            timer = actor.getRecord().getParam(PARAM_PAUSE);
            actor.getAnimation().start(Chunks.MOVE, 0);
        }
    }

    /**
     * Throw a stone, in front.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void throwStone(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, STONE_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + STONE_X,
                         ActorUnits.y(transformable.getY()) + STONE_Y,
                         Placed.FORE_ENEMY | Placed.LARGE_WINDOW);
        }
    }

    /**
     * Get the state.
     *
     * @return The state, {@link #DOWN} to {@link #LOWERING}.
     */
    public int getState()
    {
        return state;
    }

    /**
     * Get the depth under the position.
     *
     * @return The depth, pixels, 32 hidden, 0 up.
     */
    public int getLow()
    {
        return low;
    }
}
