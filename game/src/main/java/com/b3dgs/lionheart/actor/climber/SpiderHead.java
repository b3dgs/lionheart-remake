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
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * The head of the big spider (docs/reference/specs/objects-swamp-tower.md, "Type 28: big spider"): the only part of it
 * that hurts and can be hit, when it is open or biting. It follows the body under the values of its head table.
 */
final class SpiderHead
{
    /** Head table of the walk, pixels under the top of the body. */
    static final int[] WALK_TABLE =
    {
        12
    };
    /** Head table of the poison. */
    static final int[] POISON_TABLE =
    {
        22
    };
    /** Head table of the jump. */
    static final int[] JUMP_TABLE = makeTable(12, 10, 43, 5, 12, 5, 22, 50, 17, 1);
    /** Head table of the landing. */
    static final int[] LANDING_TABLE =
    {
        43
    };

    /** No hit taken in this step. */
    static final int NO_HIT = -1;
    /** Name of the animation of the bite. */
    private static final String ATTACK_CHUNK = "atck";
    /** Left of the head from the body, pixels. */
    private static final int HEAD_X = 20;

    /** The head, {@link World#NO_OBJECT} until its creation. */
    private long headId = World.NO_OBJECT;
    /** {@code true} once the head is made, or cannot be. */
    private boolean headMade;
    /** State of the head. */
    private int state = -1;
    /** The head table running. */
    private int[] table = WALK_TABLE;
    /** Index in the head table. */
    private int tableIndex;

    /**
     * Make a head table from pairs of a value and its number of steps.
     * 
     * @param pairs The value and the count, again and again.
     * @return The table.
     */
    private static int[] makeTable(int... pairs)
    {
        int length = 0;
        for (int i = 1; i < pairs.length; i += 2)
        {
            length += pairs[i];
        }
        final int[] values = new int[length];
        int index = 0;
        for (int i = 0; i < pairs.length; i += 2)
        {
            for (int count = 0; count < pairs[i + 1]; count++)
            {
                values[index] = pairs[i];
                index++;
            }
        }
        return values;
    }

    /**
     * Create the head.
     */
    SpiderHead()
    {
        super();
    }

    /**
     * Create the head, in the first step of the body, closed. Nothing once it is made.
     * 
     * @param actors The actors of the play.
     * @param id The body.
     * @param actor Its trait.
     */
    void create(Actors actors, long id, Actor actor)
    {
        if (!headMade)
        {
            headMade = true;
            make(actors, id, actor);
        }
    }

    /**
     * Make the head.
     * 
     * @param actors The actors of the play.
     * @param id The body.
     * @param actor Its trait.
     */
    private void make(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, HuntingClimber.HEAD_ENEMY);
        if (kind == null)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        headId = ActorUnits.create(actors,
                              kind,
                              transformable.getX() - Scale.toMeters(HEAD_X),
                              transformable.getY(),
                              Placed.FORE_ENEMY);
        actors.get(headId).setBits(Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        actor.setChainNext(headId);
        set(actors, HuntingClimber.CLOSED);
    }

    /**
     * Set the state of the head: its animation and its bits.
     * 
     * @param actors The actors of the play.
     * @param next {@link HuntingClimber#CLOSED}, {@link HuntingClimber#OPEN} or {@link HuntingClimber#BITING}.
     */
    void set(Actors actors, int next)
    {
        if (state == next)
        {
            return;
        }
        state = next;
        if (actors.exists(headId))
        {
            final Actor part = actors.get(headId);
            if (next == HuntingClimber.BITING)
            {
                part.getAnimation().start(ATTACK_CHUNK);
            }
            else
            {
                part.getAnimation().start(Chunks.MOVE, next);
            }
            if (next == HuntingClimber.CLOSED)
            {
                part.clear(Actor.DAMAGING | Actor.HITABLE);
            }
            else
            {
                part.set(Actor.DAMAGING | Actor.HITABLE);
            }
        }
    }

    /**
     * Take a hit on the head, when it is not closed nor flashing: it flashes.
     * 
     * @param actors The actors of the play.
     * @return The strength of the hit, {@link #NO_HIT} without.
     */
    int takeHit(Actors actors)
    {
        if (actors.exists(headId))
        {
            final Actor part = actors.get(headId);
            if (state != HuntingClimber.CLOSED && part.getFlashSteps() == 0 && part.getContacts().isGotHit())
            {
                part.setFlashSteps(HuntingClimber.FLASH);
                return part.getContacts().getStrength();
            }
        }
        return NO_HIT;
    }

    /**
     * Explode the head at the death of the body, its table back to the walk.
     * 
     * @param actors The actors of the play.
     */
    void explode(Actors actors)
    {
        actors.explode(headId);
        setTable(WALK_TABLE);
    }

    /**
     * Put the head at the new place of the body, under the next value of its table (step 4): x = the whole pixel of
     * the new x of the body + its offset x - 20, y = the new y + its offset y + the value of the table. The head takes
     * the whole place of the body and, as its offset, the offset of the body and the value of the table: the drawing,
     * which goes from the place of the last step to the new one between two steps but shows an offset at once, then
     * moves the head with the body (owner's playtest of 2026-12-21: the head was late by one step in a jump).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param transformable The position of the body.
     */
    void follow(Actors actors, Actor actor, Transformable transformable)
    {
        if (actors.exists(headId))
        {
            final double bodyX = transformable.getX() + actor.getMotionX() + actor.getOffsetX();
            final double bodyTop = transformable.getY() + actor.getMotionY() + actor.getOffsetY();
            final int x = ActorUnits.x(bodyX) - HEAD_X;
            final int down = ActorUnits.y(bodyTop) + table[tableIndex];
            final int shiftX = (int) Math.round(Scale.toPixels(actor.getOffsetX()));
            final int shiftUp = (int) Math.round(Scale.toPixels(actor.getOffsetY())) - table[tableIndex];
            final Transformable place = actors.getTransformable(headId);
            place.setPosition(Scale.toMeters(x - (double) shiftX), -Scale.toMeters(down + (double) shiftUp));
            final Actor part = actors.get(headId);
            if (part.getBehaviour() instanceof final PassivePart passive)
            {
                passive.setPartOffset(Scale.toMeters(shiftX), Scale.toMeters(shiftUp));
            }
            final ActorAnimation animation = part.getAnimation();
            part.setOffset(animation.getFrameOffsetX() + Scale.toMeters(shiftX),
                           animation.getFrameOffsetY() + Scale.toMeters(shiftUp));
            if (tableIndex + 1 < table.length)
            {
                tableIndex++;
            }
        }
    }

    /**
     * Set a head table from its start.
     * 
     * @param values The table.
     */
    void setTable(int[] values)
    {
        table = values;
        tableIndex = 0;
    }

    /**
     * Get the state of the head.
     * 
     * @return {@link HuntingClimber#CLOSED}, {@link HuntingClimber#OPEN} or {@link HuntingClimber#BITING}.
     */
    int getState()
    {
        return state;
    }

    /**
     * Get the head.
     * 
     * @return The head, {@link World#NO_OBJECT} before the first step.
     */
    long getId()
    {
        return headId;
    }

    /**
     * Get the current value of the head table, pixels under the top of the body.
     * 
     * @return The value.
     */
    int getTableValue()
    {
        return table[tableIndex];
    }
}
