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
package com.b3dgs.lionheart.actor.drifter;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossPart;

/**
 * Type 55: a stone that burns once the hero stood on it, sinks and lets him fall (docs/reference/specs/
 * objects-swamp-tower.md, "Type 55: burning stone"). It hurts nobody and cannot be hit. Once touched, it burns even if
 * he leaves; burnt out, it keeps its last picture until it leaves the window, and then it is new again.
 *
 * <p>
 * Parameter 1: the delay, steps. Value of the type file: {@value #BURN_SOUND} the effect of the start of the burn,
 * played only before the boss part of the stage starts (the flag {@code moon} is cleared there).
 */
public final class BurningPlatform implements ActorBehaviour
{
    /** Name of the value of the type file: the effect of the start of the burn (40). */
    public static final String BURN_SOUND = "burnSound";
    /** Timer at which the hero falls through it. */
    static final int FALL_THROUGH = -20;
    /** Sink speed, 16.16 pixels per step downwards: a quarter of a pixel. */
    static final int SINK = ActorUnits.ONE / 4;
    /** Shift of a 16.16 value to whole pixels. */
    private static final int SHIFT = 16;
    /** Parameter of the delay. */
    private static final int PARAM_DELAY = 1;

    /** The counter of the delay, negative while it burns. */
    private int timer;
    /** {@code true} once a hero stood on it. */
    private boolean touched;
    /** {@code true} once burnt out. */
    private boolean burnt;
    /** Depth sunk since the start of the burn, 16.16 pixels downwards. */
    private int sunk;

    /**
     * Create the behaviour.
     */
    public BurningPlatform()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.WALKABLE);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        timer = actor.getRecord().getParam(PARAM_DELAY);
        touched = false;
        burnt = false;
        sunk = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.setMotion(0.0, 0.0);
        if (!burnt && !touched)
        {
            touched = actor.getContacts().isStoodOn();
        }
        else if (!burnt)
        {
            timer--;
            if (timer == 0)
            {
                ignite(actors, id, actor);
            }
            else if (timer < 0)
            {
                burn(actor);
            }
        }
    }

    /**
     * Start the burn: the next part, and its effect before the boss part of the stage.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void ignite(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.MOVE, 1);
        if (!BossPart.get(actors).isStarted())
        {
            ActorUnits.sound(actors, id, actor, BURN_SOUND);
        }
    }

    /**
     * Burn: the animation, the sink, the fall of the hero through it at -20, burnt out at the end of the animation.
     * The speed of the sink is a quarter of a pixel, but the box and the picture of the original are at the whole
     * pixel of the position ({@code geg_y1}, objects.md, "Objects on the ground"): the stone goes down by one whole
     * pixel every 4 steps, so the hero who runs over it steps onto the next stone at the same line
     * (collisions.md, "Objects": {@code oldHeroY <= geg_oldY}).
     *
     * @param actor Its trait.
     */
    private void burn(Actor actor)
    {
        final int code = actor.getAnimation().advance();
        final int before = sunk >> SHIFT;
        sunk += SINK;
        actor.setMotion(0.0, ActorUnits.down(((sunk >> SHIFT) - before) * ActorUnits.ONE));
        if (timer == FALL_THROUGH)
        {
            actor.clear(Actor.CHECKING | Actor.WALKABLE);
        }
        burnt = code == ActorAnimation.END;
    }

    /**
     * Tell if a hero touched it.
     *
     * @return {@code true} once touched.
     */
    public boolean isTouched()
    {
        return touched;
    }

    /**
     * Tell if it is burnt out.
     *
     * @return {@code true} at the end of its animation.
     */
    public boolean isBurnt()
    {
        return burnt;
    }

    /**
     * Get the counter of the delay.
     *
     * @return The counter, negative while it burns.
     */
    public int getTimer()
    {
        return timer;
    }
}
